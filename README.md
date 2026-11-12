# Kvíz každý deň

Android aplikácia podľa [zadania](poznamky/zadanie.md): klasický kvíz s 10 otázkami, maratón do prvej chyby, lokálna história, profil a denné výzvy. Rozhranie používa Kotlin a Jetpack Compose / Material 3. Otázky z Open Trivia DB sú v angličtine.

## Spustenie a zostavenie

Projekt otvorte v Android Studiu. Potrebujete Android SDK 37, JDK 25 a internet na prvé stiahnutie závislostí. Gradle Wrapper používa verziu 9.6.0; AGP 9.4.1 má vstavanú podporu Kotlinu. KSP 2 spracúva Room anotácie. Minimálna verzia Androidu je 8.0 (API 26).

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

Posledný príkaz potrebuje pripojený telefón alebo emulátor. APK vzniká v `app/build/outputs/apk/debug/app-debug.apk` a inštaluje sa príkazom:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Pri overovaní v tomto pracovnom prostredí sa používa projektová cache: `GRADLE_USER_HOME="$PWD/.gradle-user" ./gradlew …`. Cache ani pracovné logy `.tools/` nepatria do Gitu.

## Funkcie

- Profil: meno a výber zo šiestich avatarov, trvalo uložené v Preferences DataStore; úprava v časti Profil. Predpripravené avatary sú jednou z možností povolených zadaním.
- Lobby: kategórie načítané z API, ľubovoľná/ľahká/stredná/ťažká náročnosť, štyri možnosti alebo pravda/nepravda, klasický režim alebo maratón.
- Hra: jedna otázka, náhodné poradie možností, HTML decoding, čas otázky a celej hry. Limit začína po vykreslení otázky s možnosťami. Odpoveď presne na hranici 15 sekúnd je už nesprávna; timeout ukladá nezvolenú odpoveď.
- Maratón: prvá nesprávna odpoveď alebo timeout okamžite ukončí hru. Dávky majú vždy 50 otázok; ďalšia sa prednačítava pri posledných 10 otázkach zásobníka. Pri výpadku sa zostávajúce otázky dajú dohrať a na hranici dávky je dostupné opakovanie požiadavky.
- História: reaktívny zoznam dokončených hier, kategórie aj offline, radenie podľa dátumu, počtu správnych odpovedí alebo celkového času. Detail zobrazuje všetky možnosti, správnu aj zvolenú odpoveď a čas; timeout má samostatný popis.
- Výzvy: jeden kvalifikujúci výsledok s aspoň 80 % denne, séria po sebe nasledujúcich kalendárnych dní, najdlhšia séria a odznak za sedem dní. Viac hier v deň nezvyšuje počet dní. Dnešná nesplnená výzva ponechá včerajšiu sériu až do konca dnešného dňa; celý vynechaný deň ju resetuje. Dosiahnutý odznak zostáva.
- Maratónsky rekord: porovnávanie s predchádzajúcim maximom v transakcii. Remíza nie je nový rekord. Nový rekord sa zobrazí na výsledku aj notifikáciou, ak sú oznámenia povolené.
- Zdieľanie: systémový Android Share Sheet cez `Intent.ACTION_SEND`, so skóre, kategóriou a časom.

## Architektúra

Tok dát je jednosmerný: udalosti Compose → `QuizViewModel` → repository → data source; späť do UI prúdi nemenný stav cez `StateFlow` a `collectAsStateWithLifecycle`.

```mermaid
flowchart LR
    UI[Compose obrazovky] --> VM[QuizViewModel]
    VM --> QR[QuizRepository]
    VM --> PR[ProfileStore / ProfileRepository]
    QR --> LOCAL[QuizLocalDataSource]
    QR --> REMOTE[TriviaRemoteDataSource]
    LOCAL --> ROOM[Room / QuizDao]
    REMOTE --> API[Retrofit / Open Trivia DB]
    PR --> DS[Preferences DataStore]
    WORK[ReminderWorker] --> QR
    WORK --> PR
```

- `domain/QuizModels.kt`: konfigurácia, otázky, odpovede, čistá herná logika `GameSession` a kalendárna logika `StreakCalculator`.
- `data/`: Retrofit DTO a klient, Room entity/DAO/konvertory, lokálny a vzdialený zdroj, repository a profil. Sieťové chyby sa prekladajú na používateľské chybové stavy; rušenie korutín sa neprehĺta.
- `ui/`: ViewModel riadi načítanie, zásobník otázok, časovanie a opakovanie uloženia. Compose len zobrazuje stav a odovzdáva udalosti.
- `notifications/`: notifikačný kanál, kontrola oprávnení a periodický `CoroutineWorker`.
- `QuizApplication` / `AppContainer`: jedna databáza, klient a repozitáre pre celý proces. Manuálna konštruktorová DI bez ďalšieho frameworku.

### Room databáza

```mermaid
erDiagram
    GAMES ||--|{ ANSWERS : obsahuje
    GAMES {
        string id PK
        long startedAt
        long finishedAt
        string completedDate
        string category
        string difficulty
        string type
        string mode
        long durationMillis
        int total
        int correct
        int incorrect
        boolean personalBest
    }
    ANSWERS {
        string gameId PK,FK
        int position PK
        string question
        string category
        string difficulty
        string options
        int correctIndex
        int selectedIndex "nullable pri timeoute"
        long elapsedMillis
    }
```

`QuizDao.save()` zapisuje hru a všetky odpovede v jednej `@Transaction`. Chyba ľubovoľného vloženia vracia späť celú transakciu. Stabilné UUID chráni opakovanie uloženia pred duplikáciou. Relácia `@Relation` sa číta v transakcii; odpovede sú v detaile zoradené podľa poradového čísla. Cudzí kľúč používa `ON DELETE CASCADE`. Indexy sú na `gameId`, dátume ukončenia, lokálnom dni a kategórii. `TypeConverters` ukladajú možnosti ako JSON, `LocalDate` ako ISO dátum a enumy ako mená. Exportované schémy sú v `app/schemas/`.

Časové intervaly sa merajú monotónnymi hodinami `elapsedRealtime`, dátum/čas hry samostatne systémovými hodinami. Hodnoty trvania sú uložené v milisekundách kvôli presnosti a v UI/zdieľaní sa zobrazujú v sekundách. Deň pre výzvu sa určí v miestnom časovom pásme pri dokončení hry; neskoršia zmena pásma neposunie už uložený deň.

### Sieť a pripomienky

Retrofit používa kotlinx.serialization a OkHttp timeouty (15 s spojenie, 20 s čítanie, 30 s celé volanie). Kódy Open Trivia DB vrátane nedostatku otázok a rate limitu sa ošetrujú. Požiadavky na otázky sú serializované a rozostup je aspoň 5,1 sekundy; pri kóde 5 sa požiadavka zopakuje najviac trikrát. Príliš úzky filter vyžaduje zmenu konfigurácie, dávka sa svojvoľne nezmenšuje. V nekonečnom maratóne sa otázky z konečnej databázy môžu v ďalších dávkach zopakovať.

WorkManager má jednu unikátnu periodickú úlohu s hodinovým intervalom. Po 18:00 pripomína dnešnú nesplnenú výzvu, pri aspoň troch dňoch neaktivity návrat do aplikácie. Posiela najviac jednu pripomienku denne. Nepotrebuje internet. Systém môže čas spustenia posunúť kvôli úspore batérie; nejde o presný budík. Android 13+ žiada oprávnenie na notifikácie až po kliknutí používateľa. Zamietnutie neblokuje hranie.

## Overovanie

Unit testy pokrývajú hranice 15-sekundového limitu, oneskorené zobrazenie, dvojité kliknutie, klasických 10 otázok, koniec maratónu, prednačítanie cez hranicu 50 otázok, výpadok ďalšej dávky, opakovanie uloženia, streak cez hranicu roka/prestupný deň a parametre/chybové kódy API.

Instrumentované testy používajú izolovanú Room databázu v pamäti: round-trip konvertorov, reláciu 1:N, idempotentné uloženie, rollback pri chybe dieťaťa, remízu rekordu a HTML entity. Neprepisujú používateľskú históriu.

Overené 5. 11. 2026:

| Kontrola | Výsledok |
| --- | --- |
| Debug APK a testovacie APK | Zostavené úspešne |
| JVM unit testy | 23 úspešných, 0 zlyhaní |
| Android lint | Bez chýb; upozornenia na novšie závislosti a zdroje pôvodnej šablóny |
| Testy na emulátore AOSP Android 16 / API 36 | 6 úspešných, 0 zlyhaní |
| Reálne Open Trivia DB API | Načítanie otázok maratónu a ich zobrazenie overené |
| Timeout v maratóne | Po 15 s výsledok 0/1, uložený detail s nezvolenou odpoveďou a časom 15,0 s |
| Reštart aplikácie | Profil zostal uložený |

Android testy zahŕňajú aj prechod onboarding → 10 správnych odpovedí → výsledok → detail → história. Testy na emulátore sa spustili cez `adb shell am instrument -w -r com.example.zadaniemobv.test/androidx.test.runner.AndroidJUnitRunner` po inštalácii oboch APK. Pri spúšťaní na Xiaomi nástroj Gradle vypísal úspešné zostavenie aj napriek odmietnutej inštalácii testovacieho APK; tento pokus sa preto nepovažuje za úspešný test.

Na Xiaomi 23117RA68G sa podarila inštalácia aplikácie. Úplné UI testovanie na fyzickom telefóne blokovali jeho bezpečnostné nastavenia a neskôr odpojenie. Dlhodobé doručovanie periodických notifikácií pri úspore batérie nie je manuálne overené; rozhodovacia logika pripomienok má unit testy.

## Snímky obrazoviek

Snímky pochádzajú zo skutočne spustenej aplikácie na emulátore Android 16. Herná otázka je načítaná zo živého API.

| Profil | Konfigurácia | Hra |
| --- | --- | --- |
| ![Onboarding](docs/screenshots/onboarding.png) | ![Lobby](docs/screenshots/lobby.png) | ![Hra](docs/screenshots/game.png) |

| Výsledok | Detail odpovedí | Výzvy |
| --- | --- | --- |
| ![Výsledok](docs/screenshots/result.png) | ![Detail](docs/screenshots/detail.png) | ![Výzvy](docs/screenshots/challenges.png) |

[Snímka histórie](docs/screenshots/history.png)

## Hranice a odovzdanie

Rozpracovaná hra prežije rotáciu a bežný prechod na pozadie vďaka ViewModelu. Pri úplnom zabití procesu sa nedokončená hra neobnovuje; do histórie ani výziev sa nezapočíta. Dokončené uložené výsledky a profil zostávajú na disku. Pri chybe uloženia je výsledok podržaný v pamäti s možnosťou opakovania, opustenie výsledku je zablokované.

Požiadavku súkromného Git repozitára a priebežných týždenných commitov treba splniť pri skutočnom vývoji a odovzdaní. História commitov sa spätne nevytvára ani nedatuje; súkromie vzdialeného repozitára nie je automaticky overené.

## Podklady

Postupy vychádzajú z miestnych materiálov `poznamky/document.txt`, ukážok `Ch05_Ulohy`, `Ch07_5_Ulohy` a `Work`. Dokumentácia: [Open Trivia DB API](https://opentdb.com/api_config.php), [vstavaný Kotlin v AGP](https://developer.android.com/build/migrate-to-built-in-kotlin), [KSP](https://github.com/google/ksp/releases). Dáta Open Trivia DB sú poskytované pod licenciou [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
