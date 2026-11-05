package sk.mpage.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import sk.mpage.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Chapter4App()
            }
        }
    }
}

@Composable
fun Chapter4App() {
    val navController = rememberNavController()
    
    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Domov") },
                    selected = false,
                    onClick = { navController.navigate("home") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profil") },
                    selected = false,
                    onClick = { navController.navigate("form") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Loop") },
                    label = { Text("Slučka") },
                    selected = false,
                    onClick = { navController.navigate("screenA") }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController, 
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Vyberte sekciu zo spodného menu", style = MaterialTheme.typography.headlineSmall)
                }
            }
            
            composable("form") {
                var ageText by remember { mutableStateOf("") }
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("Zadajte svoj vek:", style = MaterialTheme.typography.headlineSmall)
                    TextField(value = ageText, onValueChange = { ageText = it })
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { 
                        if (ageText.isNotBlank()) navController.navigate("profile/$ageText")
                    }) {
                        Text("Zobraziť profil")
                    }
                }
            }
            
            composable(
                route = "profile/{age}",
                arguments = listOf(navArgument("age") { type = NavType.IntType })
            ) { backStackEntry ->
                val age = backStackEntry.arguments?.getInt("age") ?: 0
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (age >= 18) {
                        Text("Vitaj, dospelý používateľ!", style = MaterialTheme.typography.headlineMedium, color = Color.Green)
                    } else {
                        Text("Prístup odopretý. Máš len $age.", style = MaterialTheme.typography.headlineMedium, color = Color.Red)
                    }
                }
            }
            
            composable("screenA") {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("Obrazovka A", style = MaterialTheme.typography.headlineLarge)
                    Button(onClick = { 
                        navController.navigate("screenB") {
                            launchSingleTop = true
                        }
                    }) {
                        Text("Prejsť na B")
                    }
                }
            }
            
            composable("screenB") {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("Obrazovka B", style = MaterialTheme.typography.headlineLarge)
                    Button(onClick = { 
                        navController.navigate("screenA") {
                            launchSingleTop = true
                        }
                    }) {
                        Text("Prejsť na A")
                    }
                }
            }
        }
    }
}