package com.example.zadaniemobv.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.zadaniemobv.data.*
import com.example.zadaniemobv.domain.*
import kotlinx.coroutines.awaitCancellation
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

private val avatars = listOf("🦊", "🐼", "🐸", "🦉", "🐱", "🐨")
private val good = Color(0xFF146C43)
private fun seconds(millis: Long) = String.format(Locale.getDefault(), "%.1f s", millis / 1000.0)
private fun dateTime(millis: Long) = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("d. M. yyyy • HH:mm"))

@Composable
fun QuizApp(model: QuizViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val profile by model.profile.collectAsStateWithLifecycle()
    val games by model.games.collectAsStateWithLifecycle()
    val today by model.today.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    var leaveDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { model.markOpened(); awaitCancellation() }
    }
    val onboard = profile?.name?.isBlank() == true
    BackHandler(enabled = state.screen != Screen.LOBBY && !onboard) {
        if (state.screen == Screen.GAME) {
            if (state.game.canAbandon) leaveDialog = true
        } else model.navigate(if (state.screen == Screen.DETAIL) Screen.HISTORY else Screen.LOBBY)
    }
    if (leaveDialog) AlertDialog(
        onDismissRequest = { leaveDialog = false }, title = { Text("Opustiť kvíz?") },
        text = { Text("Rozpracovaná hra sa neuloží do histórie ani do výziev.") },
        confirmButton = { TextButton(onClick = { leaveDialog = false; model.abandon() }) { Text("Opustiť") } },
        dismissButton = { TextButton(onClick = { leaveDialog = false }) { Text("Pokračovať") } })
    Scaffold(bottomBar = {
        if (profile != null && !onboard && state.screen != Screen.GAME) {
            NavigationBar {
                listOf(Triple(Screen.LOBBY, "Hra", "▶"), Triple(Screen.HISTORY, "História", "≡"),
                    Triple(Screen.CHALLENGES, "Výzvy", "★"), Triple(Screen.PROFILE, "Profil", "●")).forEach { (screen, label, icon) ->
                    NavigationBarItem(selected = state.screen == screen || (screen == Screen.HISTORY && state.screen == Screen.DETAIL),
                        onClick = { model.navigate(screen) }, icon = { Text(icon, fontSize = 24.sp) }, label = { Text(label) })
                }
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 760.dp).fillMaxSize().padding(horizontal = 20.dp)) {
                if (profile == null) {
                    Spacer(Modifier.height(40.dp)); CircularProgressIndicator()
                    state.error?.let { Text(it) }
                } else if (onboard || state.screen == Screen.PROFILE) {
                    ProfileScreen(profile!!, onboard, state.profileSaving, state.error, model::saveProfile)
                } else {
                    when (state.screen) {
                        Screen.LOBBY -> LobbyScreen(profile!!, state, model)
                        Screen.GAME -> GameScreen(state, model) { leaveDialog = true }
                        Screen.RESULT -> state.result?.let { ResultScreen(it, model) }
                        Screen.HISTORY -> HistoryScreen(games, state, model)
                        Screen.DETAIL -> DetailScreen(state, model)
                        Screen.CHALLENGES -> ChallengesScreen(games, StreakCalculator.calculate(
                            games.map { DailyScore(it.completedDate, it.correct, it.total) }, today))
                        Screen.PROFILE -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(eyebrow: String, title: String, subtitle: String? = null) {
    Spacer(Modifier.height(24.dp))
    Text(eyebrow.uppercase(), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(6.dp))
    Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
    subtitle?.let { Spacer(Modifier.height(8.dp)); Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun ProfileScreen(profile: Profile, onboard: Boolean, saving: Boolean, error: String?, save: (String, Int) -> Unit) {
    var name by rememberSaveable(profile.name) { mutableStateOf(profile.name) }
    var avatar by rememberSaveable(profile.avatar) { mutableIntStateOf(profile.avatar.coerceIn(0, 5)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Heading("Kvíz • každý deň o kúsok ďalej", if (onboard) "Vitajte v kvíze" else "Váš profil",
            "Vyberte si avatara a meno, pod ktorým budete hrať.")
        Box(Modifier.align(Alignment.CenterHorizontally).size(104.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center) { Text(avatars[avatar], fontSize = 54.sp) }
        Spacer(Modifier.height(24.dp))
        avatars.chunked(3).forEachIndexed { row, options ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                options.forEachIndexed { column, value ->
                    val index = row * 3 + column
                    FilterChip(selected = avatar == index, onClick = { avatar = index },
                        label = { Text(value, fontSize = 30.sp) }, enabled = !saving)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = name, onValueChange = { if (it.length <= 40) name = it },
            label = { Text("Meno") }, singleLine = true, enabled = !saving, modifier = Modifier.fillMaxWidth(),
            supportingText = { Text("${name.length}/40 znakov") })
        error?.let { ErrorCard(it) }
        Spacer(Modifier.height(16.dp))
        Button(onClick = { save(name, avatar) }, enabled = name.isNotBlank() && !saving, modifier = Modifier.fillMaxWidth()) {
            Text(if (saving) "Ukladám…" else if (onboard) "Začať objavovať" else "Uložiť profil")
        }
        Spacer(Modifier.height(24.dp))
        if (!onboard) NotificationPermission()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LobbyScreen(profile: Profile, state: QuizUiState, model: QuizViewModel) {
    val config = state.config
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Heading("${avatars[profile.avatar.coerceIn(0, 5)]}  Ahoj, ${profile.name}", "Čo dnes objavíte?", "Vyberte si výzvu. Na každú otázku máte 15 sekúnd.")
        Text("Herný režim", style = MaterialTheme.typography.titleMedium)
        GameMode.entries.forEach { mode ->
            Card(onClick = { model.configure(config.copy(mode = mode)) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = CardDefaults.cardColors(containerColor = if (config.mode == mode)
                    MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = config.mode == mode, onClick = null)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(mode.label, fontWeight = FontWeight.Bold)
                        Text(if (mode == GameMode.CLASSIC) "10 otázok • overte si vedomosti" else "Až do prvej chyby • prekonajte rekord",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        ChoiceMenu("Kategória", config.category?.name ?: "Všetky kategórie",
            listOf<Category?>(null) + state.categories, { it?.name ?: "Všetky kategórie" }) { model.configure(config.copy(category = it)) }
        if (state.categoriesLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.categoryError?.let { ErrorCard(it) { model.loadCategories() } }
        ChoiceMenu("Náročnosť", config.difficulty.label, Difficulty.entries.toList(), { it.label }) {
            model.configure(config.copy(difficulty = it)) }
        ChoiceMenu("Typ otázok", config.type.label, QuestionType.entries.toList(), { it.label }) {
            model.configure(config.copy(type = it)) }
        Spacer(Modifier.height(12.dp))
        Button(onClick = model::start, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(if (config.mode == GameMode.CLASSIC) "Spustiť kvíz" else "Spustiť maratón")
        }
        Spacer(Modifier.height(12.dp))
        Text("Otázky z Open Trivia DB sú v angličtine. Na hranie potrebujete internet; história je dostupná aj offline.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.error?.let { ErrorCard(it) }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun <T> ChoiceMenu(label: String, selected: String, options: List<T>, text: (T) -> String, select: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(selected, modifier = Modifier.weight(1f)); Text("▾")
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 360.dp)) {
                options.forEach { option -> DropdownMenuItem(text = { Text(text(option)) },
                    onClick = { expanded = false; select(option) }) }
            }
        }
    }
}

@Composable
private fun GameScreen(state: QuizUiState, model: QuizViewModel, leave: () -> Unit) {
    val game = state.game
    val owner = LocalLifecycleOwner.current
    if (game.question != null) {
        LaunchedEffect(game.number, owner) {
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                withFrameNanos { }
                model.questionShown(game.number)
                awaitCancellation()
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Heading(state.config.mode.label, "Otázka ${game.number}${if (state.config.mode == GameMode.CLASSIC) " / 10" else ""}")
        if (game.question != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${ceil(game.remainingMillis / 1000.0).toInt()} s", style = MaterialTheme.typography.headlineMedium,
                    color = if (game.remainingMillis <= 5000) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                Text("Správne: ${game.correct}", modifier = Modifier.align(Alignment.CenterVertically))
            }
            LinearProgressIndicator(progress = { game.remainingMillis / 15000f }, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
            Text(game.question.category, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Text(game.question.text, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(20.dp))
            game.question.options.forEachIndexed { index, option ->
                OutlinedButton(onClick = { model.answer(game.number, index) }, enabled = game.ready,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).heightIn(min = 56.dp),
                    shape = MaterialTheme.shapes.medium) {
                    Text("${('A'.code + index).toChar()}.", fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 12.dp))
                    Text(option, modifier = Modifier.weight(1f))
                }
            }
            Text("Celkový čas: ${seconds(game.elapsedMillis)}", style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 16.dp))
        } else if (game.loading || game.saving) {
            CircularProgressIndicator()
            Text(if (game.saving) "Ukladám výsledok…" else "Načítavam otázky…", modifier = Modifier.padding(vertical = 16.dp))
        }
        game.error?.let { ErrorCard(it, if (game.loading) null else model::retryGame) }
        if (game.canAbandon) TextButton(onClick = leave, modifier = Modifier.padding(top = 16.dp)) { Text("Opustiť hru") }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ResultScreen(game: GameEntity, model: QuizViewModel) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Heading("Kvíz dokončený", if (game.personalBest) "Nový osobný rekord!" else "Každá otázka sa počíta", game.mode.label)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp)) {
                Text("${game.correct} / ${game.total}", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
                Text("správnych odpovedí • ${game.correct * 100 / game.total.coerceAtLeast(1)} %")
                Spacer(Modifier.height(16.dp))
                Text("Nesprávne: ${game.incorrect}  •  Čas: ${seconds(game.durationMillis)}")
                Text(game.category)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(if (game.correct.toLong() * 100 >= game.total.toLong() * 80) "✓ Táto hra sa započítava do 7-dňovej výzvy." else
            "Do dennej výzvy sa počíta hra s úspešnosťou aspoň 80 %. Skúste ďalšiu!")
        Spacer(Modifier.height(20.dp))
        Button(onClick = { model.showDetail(game.id) }, modifier = Modifier.fillMaxWidth()) { Text("Pozrieť odpovede") }
        OutlinedButton(onClick = {
            val text = "${game.mode.label}: ${game.correct}/${game.total} správnych odpovedí " +
                "(${game.correct * 100 / game.total.coerceAtLeast(1)} %). Kategória: ${game.category}. " +
                "Čas: ${seconds(game.durationMillis)}. Prekonáte ma? #Kviz"
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
            }, "Zdieľať výsledok"))
        }, modifier = Modifier.fillMaxWidth()) { Text("Zdieľať výsledok") }
        TextButton(onClick = { model.navigate(Screen.LOBBY) }, modifier = Modifier.fillMaxWidth()) { Text("Ďalší kvíz") }
    }
}

@Composable
private fun HistoryScreen(games: List<GameEntity>, state: QuizUiState, model: QuizViewModel) {
    val filtered = games.filter { state.historyCategory == null || it.category == state.historyCategory }
    val sorted = when (state.historySort) {
        HistorySort.NEWEST -> filtered.sortedByDescending { it.finishedAt }
        HistorySort.SCORE -> filtered.sortedWith(compareByDescending<GameEntity> { it.correct }.thenBy { it.durationMillis })
        HistorySort.TIME -> filtered.sortedBy { it.durationMillis }
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Heading("Vaše vedomosti v čase", "História", "${games.size} dokončených hier") }
        item {
            ChoiceMenu("Radenie", state.historySort.label, HistorySort.entries.toList(), { it.label }, model::sort)
            ChoiceMenu("Kategória", state.historyCategory ?: "Bez filtra",
                listOf<String?>(null) + games.map { it.category }.distinct().sorted(), { it ?: "Bez filtra" }, model::filter)
        }
        state.error?.let { item { ErrorCard(it) } }
        if (sorted.isEmpty()) item { Text("Zatiaľ tu nie sú žiadne hry. Zahrajte si svoj prvý kvíz.") }
        items(sorted, key = { it.id }) { game ->
            Card(onClick = { model.showDetail(game.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(game.category, style = MaterialTheme.typography.titleMedium)
                    Text("${game.mode.label} • ${game.difficulty.label}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    Text("${game.correct}/${game.total} správne  •  ${seconds(game.durationMillis)}", fontWeight = FontWeight.Bold)
                    Text(dateTime(game.finishedAt), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun DetailScreen(state: QuizUiState, model: QuizViewModel) {
    val correctColor = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF81C995) else good
    val incorrectColor = MaterialTheme.colorScheme.error
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TextButton(onClick = { model.navigate(Screen.HISTORY) }) { Text("‹ História") }
            Heading("Rozbor kvízu", "Vaše odpovede", state.detail?.game?.let { "${it.category} • ${dateTime(it.finishedAt)}" })
        }
        if (state.detailLoading) item { CircularProgressIndicator() }
        state.error?.let { item { ErrorCard(it) } }
        state.detail?.let { detail ->
            item { Text("${detail.game.correct}/${detail.game.total} správne • ${seconds(detail.game.durationMillis)} • ${detail.game.difficulty.label}") }
            items(detail.answers.sortedBy { it.position }, key = { it.position }) { answer ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${answer.position}. ${answer.question}", style = MaterialTheme.typography.titleMedium)
                        Text("${answer.category} • ${seconds(answer.elapsedMillis)}", style = MaterialTheme.typography.bodySmall)
                        answer.options.forEachIndexed { index, option ->
                            val correct = index == answer.correctIndex
                            val selected = index == answer.selectedIndex
                            val color = when { correct -> correctColor; selected -> incorrectColor; else -> MaterialTheme.colorScheme.onSurfaceVariant }
                            Text("${if (correct) "✓" else if (selected) "✕" else "•"} $option${if (selected) " (vaša odpoveď)" else ""}", color = color)
                        }
                        if (answer.selectedIndex == null) Text("Čas vypršal – bez odpovede", color = incorrectColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengesScreen(games: List<GameEntity>, streak: Streak) {
    val best = games.filter { it.mode == GameMode.MARATHON }.maxOfOrNull { it.correct } ?: 0
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Heading("Malé kroky, veľké vedomosti", "Výzvy a úspechy")
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("7 in a row", style = MaterialTheme.typography.headlineSmall)
                Text("${streak.current.coerceAtMost(7)} / 7 dní", style = MaterialTheme.typography.displaySmall)
                LinearProgressIndicator(progress = { streak.current.coerceAtMost(7) / 7f }, modifier = Modifier.fillMaxWidth())
                Text("Každý deň dokončite aspoň jednu hru s úspešnosťou 80 % alebo viac. Vynechaný deň sériu resetuje.")
                Text(if (streak.qualifiedToday) "✓ Dnešná výzva splnená" else "Dnešná výzva ešte čaká", fontWeight = FontWeight.Bold)
                Text("Aktuálna séria: ${streak.current} dní • Najdlhšia: ${streak.longest} dní")
                if (streak.earned) Text("★ Úspech 7 in a row odomknutý", color = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(16.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Maratónsky rekord", style = MaterialTheme.typography.headlineSmall)
                Text("$best", style = MaterialTheme.typography.displayMedium)
                Text("správnych odpovedí za sebou")
            }
        }
        Spacer(Modifier.height(20.dp)); NotificationPermission(); Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun NotificationPermission() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var enabled by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            enabled = NotificationManagerCompat.from(context).areNotificationsEnabled(); awaitCancellation()
        }
    }
    Text("Pripomienky a rekordy", style = MaterialTheme.typography.titleMedium)
    Text(if (enabled) "Oznámenia sú povolené. Pripomenieme dennú výzvu aj návrat po dlhšej prestávke." else
        "Povoľte oznámenia, aby vám neunikla denná výzva alebo nový rekord.", style = MaterialTheme.typography.bodyMedium)
    if (!enabled) OutlinedButton(onClick = {
        if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }) { Text("Povoliť oznámenia") }
    TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) }) { Text("Nastavenia oznámení") }
}

@Composable
private fun ErrorCard(message: String, retry: (() -> Unit)? = null) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
            retry?.let { TextButton(onClick = it) { Text("Skúsiť znova") } }
        }
    }
}
