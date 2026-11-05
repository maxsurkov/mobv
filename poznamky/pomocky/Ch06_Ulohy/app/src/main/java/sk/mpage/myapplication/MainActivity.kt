package sk.mpage.myapplication

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.random.Random
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import sk.mpage.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val viewModel2 = UserViewModel2()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        Chapter6App(viewModel2 = viewModel2)
                    }
                }
            }
        }
    }
}

@Composable
fun Chapter6App(viewModel2: UserViewModel2) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Zoznam (Keys)", "Mriežka (Grid)", "Nekonečný scroll", "Test Pamäte")
    
    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }
        
        Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            when (selectedTab) {
                0 -> GoodLazyList()
                1 -> UserGrid(List(100) { index -> User(index.toLong(), "Používateľ $index") })
                2 -> UserScreen(viewModel = viewModel2)
                3 -> MemoryTest()
            }
        }
    }
}

@Composable
fun MemoryTest() {
    var showBadColumn by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (!showBadColumn) {
            Text(
                text = "Varovanie: Nasledujúci zoznam vykreslí 100 000 položiek naraz bez recyklácie (použije bežný Column miesto LazyColumn). Toto s vysokou pravdepodobnosťou spôsobí OutOfMemoryError a aplikácia spadne.",
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            androidx.compose.material3.Button(onClick = { showBadColumn = true }) {
                Text("Spustiť Test Pamäte (Môže padnúť UI)")
            }
        } else {
            // Úmyselne zlý prístup spôsobujúci pád pamäte
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for (i in 1..100000) {
                    Text("Položka č. $i", modifier = Modifier.padding(8.dp))
                }
            }
        }
    }
}

@Composable
fun GoodLazyList() {
    var itemsList by remember { mutableStateOf((1..10).map { "Položka č. $it" }) }
    var useKeys by remember { mutableStateOf(false) }
    
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            androidx.compose.material3.Button(onClick = { itemsList = itemsList.shuffled() }) {
                Text("Zamiešať zoznam")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Kľúče (Keys):")
                androidx.compose.material3.Switch(
                    checked = useKeys,
                    onCheckedChange = { useKeys = it },
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
        
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Text(
                    text = if (useKeys) "Zoznam S kľúčmi (Farby zostanú)" else "Zoznam BEZ kľúčov (Farby skáču)",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            
            if (useKeys) {
                items(itemsList, key = { it }) { item ->
                    ColoredItem(item)
                }
            } else {
                items(itemsList) { item ->
                    ColoredItem(item)
                }
            }
        }
    }
}

@Composable
fun ColoredItem(text: String) {
    val color = remember { Color(Random.nextFloat(), Random.nextFloat(), Random.nextFloat(), 1f) }
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(
            text = text, 
            modifier = Modifier
                .fillMaxWidth()
                .background(color)
                .padding(16.dp),
            color = Color.White
        )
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
    val shouldLoadMore by remember {
        derivedStateOf {
            listState.layoutInfo.run {
                visibleItemsInfo.lastOrNull()?.let {
                    it.index >= totalItemsCount - 15 } ?: false
            }
        }
    }

    LaunchedEffect(shouldLoadMore, users.size) {
        if (shouldLoadMore) onLoadMore()
    }

    LazyColumn(state = listState,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        items(users, key = { it.userId }) { user ->
            UserItem(user)
        }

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
        loadMoreUsers()
    }

    fun loadMoreUsers() {
        if (isLoading) return

        viewModelScope.launch {
            isLoading = true
            delay(2000)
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