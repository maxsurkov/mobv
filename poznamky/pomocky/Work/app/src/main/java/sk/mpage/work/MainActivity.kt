package sk.mpage.work

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import sk.mpage.work.ui.theme.WorkTheme
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.work.*
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        createNotificationChannel(this)

        setContent {
//            GalleryScreen()
            NotificationScreen()
        }
    }
}

fun check_permission(context: Context, permission: String): Boolean{
    return ActivityCompat.checkSelfPermission(
        context,
        permission
    ) == PackageManager.PERMISSION_GRANTED
}

fun createNotificationChannel(context: Context) {
    val channelId = "sync_channel_id"
    val name = "Kontrola úloh"
    val descriptionText = "Oznámenia o dokončení úloh na pozadí"
    val importance = NotificationManager.IMPORTANCE_DEFAULT

    val channel = NotificationChannel(channelId, name, importance).apply {
        description = descriptionText
    }

    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    notificationManager.createNotificationChannel(channel)
}

fun start_worker(context: Context){
    val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()


    val inputData = workDataOf(
        "title" to "Zadanie dokončené",
        "message" to "Práca z WorkManagera bola úspešne vykonaná."
    )

    val workRequest = OneTimeWorkRequestBuilder<NotificationWorker>()
        .setConstraints(constraints)
        .setInputData(inputData)
//        .setInitialDelay(10, TimeUnit.MINUTES)
        .addTag("mywork")
        .build()

    WorkManager.getInstance(context).enqueue(workRequest)
}

fun start_joint_workers(context: Context){
    val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()


    val inputData1 = workDataOf(
        "title" to "Zadanie 1",
        "message" to "Práca z WorkManagera 1 bola vykonaná."
    )
    val inputData2 = workDataOf(
        "title" to "Zadanie 2",
        "message" to "Práca z WorkManagera 2 bola vykonaná.",
        "fail" to true
    )
    val inputData3 = workDataOf(
        "title" to "Zadanie 3",
        "message" to "Práca z WorkManagera 3 bola vykonaná."
    )

    val workRequest = OneTimeWorkRequestBuilder<NotificationWorker>()
        .setInputData(inputData1)
        .build()
    val workRequest2 = OneTimeWorkRequestBuilder<NotificationWorker>()
        .setInputData(inputData2)
        .build()
    val workRequest3 = OneTimeWorkRequestBuilder<NotificationWorker>()
        .setInputData(inputData3)
        .build()

    // Spustenie cez WorkManager pomocou kontextu z LocalContext
    WorkManager.getInstance(context)
        .beginWith(workRequest)
        .then(workRequest2)
        .then(workRequest3)
        .enqueue()
}

fun start_repeat_worker(context: Context){
    // Nastavenie obmedzení (napr. iba pri pripojení na internet)
    val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    val inputData = workDataOf(
        "title" to "Zadanie 1",
        "message" to "Práca z WorkManagera 1 bola vykonaná."
    )

    val repeatingRequest = PeriodicWorkRequestBuilder<NotificationWorker>(
        10, TimeUnit.MINUTES,
        5, TimeUnit.MINUTES
    ).setInputData(inputData).build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "PeriodicSyncWork",
        ExistingPeriodicWorkPolicy.KEEP,
        repeatingRequest
    )
}

fun remove_worker(context: Context){
//    WorkManager.getInstance(context).cancelAllWork()
//    WorkManager.getInstance(context).cancelAllWorkByTag("mywork")
//    WorkManager.getInstance(context).cancelUniqueWork("PeriodicSyncWork")
}

@Composable
fun NotificationScreen() {
    val context = LocalContext.current

    // 2. Žiadosť o povolenie na zobrazenie notifikácií (Android 13+)
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            // Spracovanie výsledku povolenia
            Log.d("povolenie","notifikacia je povolena ? ${isGranted}")
            start_worker(context)
//            start_repeat_worker(context)
//            start_joint_workers(context)
        }
    )

    LaunchedEffect(Unit) {
        //permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // 3. UI s tlačidlom na spustenie WorkManagera
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column {
            Button(
                onClick = {
                    if (check_permission(context, Manifest.permission.POST_NOTIFICATIONS)) {
                        start_worker(context)
                        //start_repeat_worker(context)
//                        start_joint_workers(context)
                    } else {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            ) {
                Text("Spustiť úlohu a zobraziť notifikáciu")
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                   remove_worker(context)
                }
            ) {
                Text("Ukoncit úlohu ")
            }
        }
    }
}