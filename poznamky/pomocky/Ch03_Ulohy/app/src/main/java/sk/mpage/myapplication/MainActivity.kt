package sk.mpage.myapplication

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import sk.mpage.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    var showGuardian by remember { mutableStateOf(true) }
                    Column(modifier = Modifier.padding(innerPadding).verticalScroll(rememberScrollState())) {
                        LifecycleDetective()
                        ProcessDeathTest()
                        RecompositionOptimizer()
                        CoroutineGuardian(showGuardian)
                        Button(onClick = { showGuardian = !showGuardian }, modifier = Modifier.padding(16.dp)) {
                            Text("Prepnúť Strážcu")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LifecycleLogger(lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current) {
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            Log.d("Lifecycle", "Udalost: $event")
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            Log.d("Lifecycle", "Pozorovatel bol odstraneny")
        }
    }
    Text("Sledujem zmeny zivotneho cyklu v Logcate...")
}

@Composable
fun RecompositionTracker() {
    val counter = remember { object { var value = 0 } }
    var trigger by remember { mutableStateOf(0) }
    counter.value++
    Column {
        Text("Prekreslil sa: ${counter.value}. krat (Stav: $trigger)")
        Button(onClick = { trigger++ }) {
            Text("Vyvolaj rekompoziciu")
        }
    }
}

@Composable
fun LifecycleDetective() {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Detektív životného cyklu", style = MaterialTheme.typography.headlineSmall)
        LifecycleLogger()
        Spacer(modifier = Modifier.height(16.dp))
        RecompositionTracker()
    }
}

@Composable
fun ProcessDeathTest() {
    var name by remember { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf("") }
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Test odolnosti (Process Death)", style = MaterialTheme.typography.headlineSmall)
        Text("Meno (iba remember - zmizne):")
        TextField(value = name, onValueChange = { name = it })
        Spacer(modifier = Modifier.height(8.dp))
        Text("Vek (rememberSaveable - prežije):")
        TextField(value = age, onValueChange = { age = it })
    }
}

@Composable
fun RecompositionOptimizer() {
    var colorTrigger by remember { mutableStateOf(false) }
    val randomNumberWithoutRemember = (0..100).random()
    val randomNumberWithRemember = remember { (0..100).random() }
    
    val bgColor = if (colorTrigger) Color.LightGray else Color.White

    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
        Text("Optimalizátor rekompozície", style = MaterialTheme.typography.headlineSmall)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Číslo bez remember: $randomNumberWithoutRemember")
                Text("Číslo s remember: $randomNumberWithRemember")
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = { colorTrigger = !colorTrigger }) {
            Text("Zmeň farbu: $colorTrigger")
        }
    }
}

@Composable
fun CoroutineGuardian(showGuardian: Boolean) {
    if (showGuardian) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Strážca korutín beží (pozri Logcat)", style = MaterialTheme.typography.headlineSmall)
            LaunchedEffect(Unit) {
                while(true) {
                    delay(1000)
                    Log.d("CoroutineGuardian", "LaunchedEffect beží...")
                }
            }
        }
    } else {
        Text("Strážca korutín vypnutý", modifier = Modifier.padding(16.dp))
    }
}