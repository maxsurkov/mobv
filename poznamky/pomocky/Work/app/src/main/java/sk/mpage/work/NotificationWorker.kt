package sk.mpage.work

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class NotificationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        // 1. Vykonanie potrebnej práce na pozadí (napr. načítanie z databázy)
        val title = inputData.getString("title") ?: "Nová správa"
        val message = inputData.getString("message") ?: "Nezabudnite dnes na Vašu výzvu."
        val shouldFail = inputData.getBoolean("fail",false)

        // 2. Zobrazenie notifikácie
        sendNotification(title, message)

        if (shouldFail){
            return Result.failure()
        }
        return Result.success()

    }

    private fun sendNotification(title: String, message: String) {
        val channelId = "sync_channel_id"

        // Kliknutie otvorí hlavnú Compose aktivitu
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round) // Nahraďte vlastnou ikonou zo zložky res/drawable
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        // Kontrola povolenia pred zobrazením
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(context).notify(1001, builder.build())
        }
    }
}