package sk.mpage.myapplication

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import sk.mpage.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Inicializácia DB, Data Source a Repozitára
        val db = MyDatabase.getDatabase(this)
        val localData = UserLocalDataSource(db.userDao())
        val repository = UserRepository(localData)
        // 2. Vytvorenie ViewModelu
        val viewModel = UserViewModel(repository)
        val viewModel2 = UserViewModel2()

        setContent {
            MyApplicationTheme {
                val context = LocalContext.current
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->

                    PersistentGreeting(
                        modifier = Modifier.padding(innerPadding),
                        context=context
                    )
//                    DatabaseGreeting(
//                        modifier = Modifier.padding(innerPadding),
//                        viewModel
//                    )

//                    BadColumnList(
//                        modifier = Modifier.padding(innerPadding),
//                        List(100000) { index -> "Item $index" }
//                    )

//                    GoodLazyList(
//                        modifier = Modifier.padding(innerPadding),
//                        List(100000) { index -> "Item $index" }
//                    )

//                    ContactList(
//                        modifier = Modifier.padding(innerPadding),
//                        contacts = mapOf(
//                            'A' to listOf("Adam", "Alena", "Alexander", "Andrej", "Anna"),
//                            'B' to listOf("Barbora", "Boris", "Branislav", "Brigita"),
//                            'D' to listOf("Daniel", "Dávid", "Dominika", "Dušan"),
//                            'E' to listOf("Elena", "Eliška", "Emil", "Eva"),
//                            'F' to listOf("Filip", "František", "Frederik"),
//                            'G' to listOf("Gabriel", "Gregor"),
//                            'I' to listOf("Igor", "Ivan", "Iveta"),
//                            'J' to listOf("Ján", "Jakub", "Jana", "Jaroslav", "Jozef", "Juraj"),
//                            'K' to listOf("Karol", "Katarína", "Kristína"),
//                            'L' to listOf("Ladislav", "Lenka", "Lukáš"),
//                            'M' to listOf("Marcel", "Marek", "Mária", "Martin", "Matúš", "Michal", "Monika"),
//                            'N' to listOf("Natália", "Nikola", "Norbert"),
//                            'O' to listOf("Oliver", "Ondrej"),
//                            'P' to listOf("Patrik", "Pavol", "Peter", "Petra"),
//                            'R' to listOf("Radoslav", "Rastislav", "Richard", "Róbert"),
//                            'S' to listOf("Samuel", "Simona", "Stanislav", "Sára"),
//                            'T' to listOf("Tadeáš", "Tamara", "Tomáš"),
//                            'V' to listOf("Václav", "Veronika", "Viktor", "Vladimír"),
//                            'Z' to listOf("Zdeno", "Zdenka", "Zoltán", "Zuzana")
//                        )
//                    )

//                    UserGrid(List(100000) { index -> User(index.toLong(),"Item $index","" )})

//                    UserScreen(modifier = Modifier.padding(innerPadding), viewModel2)

//                    FullscreenUserPager(List(1000) { index -> User(index.toLong(),"Item $index","" )})


//                    Greeting(
//                        name = "Android",
//                        modifier = Modifier.padding(innerPadding)
//                    )
//                    InteractiveGreeting(
//                        modifier = Modifier.padding(innerPadding)
//                    )
//                    InteractiveGreetingRemember(
//                        modifier = Modifier.padding(innerPadding)
//                    )
//                    RecompositionTracker()
//                    JankyAnimation()
//                    AutoCounter()
//                    LifecycleLogger()
                }
            }
        }

    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ){
        Text(
            text = "Hello $name!"
        )
    }

}


@Composable
fun InteractiveGreeting(modifier: Modifier = Modifier) {
    // Stav pre uchovanie zadaného mena
    var name by remember { mutableStateOf("") }
    // Stav pre určenie, či bolo tlačidlo stlačené
    var isSubmitted by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!isSubmitted) {
            // Zobrazujeme vstup, ak ešte nebolo odoslané
            TextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Zadajte vaše meno") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { if (name.isNotBlank()) isSubmitted = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Pozdraviť")
            }
        } else {
            // Po stlačení tlačidla zobrazíme len výsledok
            Text(
                text = "Vitaj, $name!",
//                style = MaterialTheme.typography.headlineMedium
                fontSize = 24.sp
            )
        }
    }
}

@Composable
fun InteractiveGreetingRemember(modifier: Modifier = Modifier) {
    // POZOR: remember by pri otoceni displeja data stratilo
    // RIESENIE: rememberSaveable data zachova v systeme
    var name by rememberSaveable { mutableStateOf("") }
    var isSubmitted by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!isSubmitted) {
            // Zobrazujeme vstup, ak ešte nebolo odoslané
            TextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Zadajte vaše meno") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { if (name.isNotBlank()) isSubmitted = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Pozdraviť")
            }
        } else {
            // Po stlačení tlačidla zobrazíme len výsledok
            Text(
                text = "Vitaj, $name!",
//                style = MaterialTheme.typography.headlineMedium
                fontSize = 24.sp
            )
        }
    }
}

@Composable
fun ANRDialog(modifier: Modifier = Modifier){
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ){
        Button(
            onClick = { Thread.sleep(100000) }
        ){Text("Spusti ANR")}
    }
}


@Composable
fun JankyAnimation() {
    val transition = rememberInfiniteTransition()
    val offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 500f,
        animationSpec = infiniteRepeatable(animation = tween(3000))
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Keďže 30 ms > 16 ms, animácia bude trhať.
        Thread.sleep(6)
        drawLine(
            start = Offset(offset, 0f),
            end = Offset(offset, size.height),
            color = Color.Red
        )
    }
}

@Composable
fun RecompositionTracker() {
    val counter = remember { object { var value = 0 } }
    var trigger by remember { mutableStateOf(0) }

    counter.value++ // Inkrementacia pri kazdom spusteni funkcie

    Column {
        // DOLEZITE: Musime precitat 'trigger', aby Compose vedel,
        // ze toto UI na nom zavisi a musi ho rekomponovat.
        Text("Prekreslil sa: ${counter.value}. krat (Stav: $trigger)")
        Button(onClick = { trigger++ }) {
            Text("Vyvolaj rekompoziciu")
        }
    }
}


@Composable
fun AutoCounter() {
    // Spusti sa pri vstupe do kompozicie (Enter)
    LaunchedEffect(Unit) {
        delay(3000) // Pockaj 3 sekundy na pozadi
        Log.d("AutoCounter", "Čas vypršal!")
    }
    Text("Čakám 3 sekundy...")
}


@Composable
fun LifecycleLogger(lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current) {
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            Log.d("Lifecycle", "Udalost: $event")
        }

        // Registracia pri vstupe do kompozicie (Enter)
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            // Kriticky dolezite: Odhlasenie pri opusteni (Leave)
            lifecycleOwner.lifecycle.removeObserver(observer)
            Log.d("Lifecycle", "Pozorovatel bol odstraneny")
        }
    }
    Text("Sledujem zmeny zivotneho cyklu v Logcate...")
}


@Composable
fun PersistentGreeting(modifier: Modifier = Modifier, context: Context) {
    // Citame perzistentne ulozene meno
    val savedName by context.nameFlow.collectAsState("")
    // Docasny stav pre textove pole
    var nameInput by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (savedName.isNotEmpty()) {
            Text("Vitaj spat, $savedName!")
        }

        TextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text("Zadajte vase meno") }
        )
        Button(onClick = {
            scope.launch { context.saveName(nameInput) }
        }) {
            Text("Ulozit navzdy")
        }
    }
}

@Composable
fun DatabaseGreeting(modifier: Modifier = Modifier, viewModel: UserViewModel) {
    val users by viewModel.users.collectAsState()

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        OutlinedTextField(
            value = viewModel.nameInput,
            onValueChange = { viewModel.nameInput = it },
            label = { Text("Zadajte meno") }
        )
        Button(onClick = { viewModel.onSaveClick() }) {
            Text("Uložiť do DB")
        }
        // Zobrazenie zoznamu mien oddelených čiarkou
        Text(
            text = users.joinToString { it.firstName },
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

// POZOR: Toto pri 10 000 polozkach sposobi pad aplikacie!
@Composable
fun BadColumnList(modifier: Modifier = Modifier, items: List<String>) {
    // vykresli vsetkych 10 000 poloziek do pamate naraz,
    // aj ked vidime len prvych desat.
    Column(modifier = modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        items.forEach { item ->
            Text("Polozka c. $item")
        }
    }
}


@Composable
fun GoodLazyList(modifier: Modifier = Modifier, items: List<String>) {
    // vykresli len tie polozky, ktore su prave na obrazovke
    // Zvladne plynule a bez nadmernej spotreby RAM.
    LazyColumn(modifier = modifier.fillMaxSize().padding(16.dp),) {
        item {
            Text("Členovia komunity",
                style = MaterialTheme.typography.headlineMedium)
        }
        items(items) { item ->
            Text("Polozka c. $item")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactList(modifier: Modifier = Modifier, contacts: Map<Char, List<String>>) {
    LazyColumn(modifier = modifier.fillMaxSize().padding(16.dp)) {
        contacts.forEach { (initial, names) ->
            stickyHeader {
                Text(
                    text = initial.toString(),
                    modifier = Modifier.fillMaxWidth()
                        .padding(8.dp)
                )
            }

            items(names) { name ->
                Text(
                    text = name,
                    modifier = Modifier.fillMaxWidth()
                        .padding(8.dp)
                )
            }
        }
    }
}


@Composable
fun UserGrid(users: List<User>) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 128.dp),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(users, key = { it.userId }) { user ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = user.firstName,
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}


@Composable
fun UserItem(user: User){
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = user.firstName,
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun UserListWithInfiniteScroll(
    users: List<User>,
    isLoading: Boolean,
    onLoadMore: () -> Unit
) {
    val listState = rememberLazyListState()
    // Sledujeme, ci sme 5 poloziek pred koncom
    val shouldLoadMore by remember {
        derivedStateOf {
            listState.layoutInfo.run {
                visibleItemsInfo.lastOrNull()?.let {
                    it.index >= totalItemsCount - 15 } ?: false
            }
        }
    }

    // Reakcia na dosiahnutie konca
    LaunchedEffect(shouldLoadMore, users.size) {
        Log.d("shouldLoadMore","je $shouldLoadMore  ${users.size}")
        if (shouldLoadMore) onLoadMore()
    }

    LazyColumn(state = listState,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        items(users, key = { it.userId }) { user ->
            UserItem(user)
        }

        // Indikator nacitavania na konci zoznamu
        if (isLoading) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}


class UserViewModel2 : ViewModel() {
    var users = mutableStateListOf<User>()
        private set

    var isLoading by mutableStateOf(false)
        private set

    init {
        // Automaticky nacitame prvu stranu dat pri starte
        loadMoreUsers()
    }

    fun loadMoreUsers() {
        if (isLoading) return

        viewModelScope.launch {
            isLoading = true
            delay(2000) // Simulacia oneskorenia (2 sekundy)

            // Vygenerujeme "nove" data (simulacia API)
            val n = users.size
            val newPage = List(20) { i ->
                User((n + i).toLong(), "Meno ${n + i}")
            }

            users.addAll(newPage)
            isLoading = false
        }
    }
}

@Composable
fun UserScreen(modifier: Modifier = Modifier, viewModel: UserViewModel2) {
    // Prepojime stav ViewModelu s nasim LazyColumn zoznamom
    Column( modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        UserListWithInfiniteScroll(
            users = viewModel.users,
            isLoading = viewModel.isLoading,
            onLoadMore = { viewModel.loadMoreUsers() }
        )
    }
}

@Composable
fun FullscreenUserPager(users: List<User>) {
    val pagerState = rememberPagerState(pageCount = { users.size })

    VerticalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize()
    ) { pageIndex ->
        val user = users[pageIndex]

        // Kazda stranka je velka na celu obrazovku
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = user.firstName,
                textAlign = TextAlign.Center
            )
        }
    }
}