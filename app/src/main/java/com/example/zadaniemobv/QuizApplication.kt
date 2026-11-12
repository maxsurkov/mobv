package com.example.zadaniemobv

import android.app.Application
import androidx.room.Room
import com.example.zadaniemobv.data.*
import com.example.zadaniemobv.notifications.QuizNotifications
import com.example.zadaniemobv.notifications.ReminderWorker
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class QuizApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
    override fun onCreate() {
        super.onCreate()
        QuizNotifications.createChannel(this)
        ReminderWorker.schedule(this)
    }
}
// Jedna instancia zdrojov dat pre celu aplikaciu, zavislosti sa odovzdavaju konstruktorom.
private val apiJson = Json { ignoreUnknownKeys = true }

class AppContainer(application: Application) {
    private val database = Room.databaseBuilder(application, QuizDatabase::class.java, "quiz.db").build()
    private val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS).callTimeout(30, TimeUnit.SECONDS).build()
    private val api = Retrofit.Builder().baseUrl("https://opentdb.com/").client(client)
        .addConverterFactory(apiJson.asConverterFactory("application/json".toMediaType()))
        .build().create(TriviaApi::class.java)
    val profile = ProfileRepository(application)
    val quiz: QuizRepository = DefaultQuizRepository(QuizLocalDataSource(database.quizDao()), TriviaRemoteDataSource(api))
}
