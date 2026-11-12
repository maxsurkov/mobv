package com.example.zadaniemobv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.zadaniemobv.notifications.QuizNotifications
import com.example.zadaniemobv.ui.QuizApp
import com.example.zadaniemobv.ui.QuizViewModel
import com.example.zadaniemobv.ui.theme.ZadanieMOBVTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as QuizApplication).container
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                QuizViewModel(container.quiz, container.profile, notifyBest = { score ->
                    QuizNotifications.show(applicationContext, 1002, "Nový osobný rekord!",
                        "V maratóne ste správne zodpovedali $score otázok.")
                }) as T
        }
        setContent {
            ZadanieMOBVTheme {
                val model: QuizViewModel = viewModel(factory = factory)
                QuizApp(model)
            }
        }
    }
}
