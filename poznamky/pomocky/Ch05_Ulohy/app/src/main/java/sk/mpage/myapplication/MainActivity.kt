package sk.mpage.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import sk.mpage.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = MyDatabase.getDatabase(this)
        val localData = UserLocalDataSource(db.userDao())
        val repository = UserRepository(localData)
        val viewModel = UserViewModel(repository)

        setContent {
            val context = LocalContext.current
            val isDark by context.darkModeFlow.collectAsState(initial = isSystemInDarkTheme())
            
            MyApplicationTheme(darkTheme = isDark) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(modifier = Modifier.padding(innerPadding)) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Tmavý režim: ")
                            val scope = rememberCoroutineScope()
                            Switch(
                                checked = isDark,
                                onCheckedChange = { dark -> 
                                    scope.launch { context.setDarkMode(dark) }
                                }
                            )
                        }
                        DatabaseGreeting(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun DatabaseGreeting(modifier: Modifier = Modifier, viewModel: UserViewModel) {
    val users by viewModel.users.collectAsState()

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        OutlinedTextField(
            value = viewModel.nameInput,
            onValueChange = { viewModel.nameInput = it },
            label = { Text("Zadajte meno") }
        )
        Button(onClick = { viewModel.onSaveClick() }) {
            Text("Uložiť do DB")
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            Button(onClick = { viewModel.runTransactionTest() }) {
                Text("Úloha 4: Transakcie")
            }
            Button(onClick = { viewModel.triggerMainThreadCrash() }) {
                Text("Úloha 5: Pád UI")
            }
        }

        if (viewModel.transactionResult.isNotEmpty()) {
            Text(text = viewModel.transactionResult, color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = viewModel.searchInput,
            onValueChange = { viewModel.searchInput = it },
            label = { Text("Hľadať meno (LIKE)") }
        )
        
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(users, key = { it.userId }) { user ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = user.firstName)
                    IconButton(onClick = { viewModel.deleteUser(user) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Zmazať")
                    }
                }
            }
        }
    }
}