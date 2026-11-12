package com.example.zadaniemobv.notifications

import android.content.Context
import androidx.work.*
import com.example.zadaniemobv.QuizApplication
import com.example.zadaniemobv.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.*
import java.util.concurrent.TimeUnit

class ReminderWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        return try {
            val container = (applicationContext as QuizApplication).container
            val profile = container.profile.profile.first()
            val now = ZonedDateTime.now()
            val today = now.toLocalDate()
            if (profile.name.isBlank() || container.profile.remindedOn(today)) return Result.success()
            val games = container.quiz.allGames()
            val qualified = StreakCalculator.calculate(games.map { DailyScore(it.completedDate, it.correct, it.total) }, today).qualifiedToday
            val message = ReminderPolicy.message(profile.name.isNotBlank(), false, qualified, profile.lastOpened, now)
            if (message != null && QuizNotifications.show(applicationContext, 1001, "Čas na kvíz", message)) {
                container.profile.markReminded(today)
            }
            Result.success()
        } catch (e: CancellationException) { throw e
        } catch (_: Exception) { Result.retry() }
    }

    companion object {
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("quiz_reminders",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.HOURS).build())
        }
    }
}
