package com.example.zadaniemobv

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.zadaniemobv.data.*
import com.example.zadaniemobv.domain.*
import com.example.zadaniemobv.ui.*
import com.example.zadaniemobv.ui.theme.ZadanieMOBVTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals

class QuizUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private class Profiles : ProfileStore {
        override val profile = MutableStateFlow(Profile())
        override suspend fun save(name: String, avatar: Int) { profile.value = Profile(name, avatar) }
        override suspend fun markOpened(now: Long) = Unit
    }
    private class Repository : QuizRepository {
        override val games = MutableStateFlow<List<GameEntity>>(emptyList())
        var saved: GameDetail? = null
        override suspend fun categories() = Result.success(listOf(Category(9, "General Knowledge")))
        override suspend fun questions(config: QuizConfig) = Result.success(List(10) {
            Question("Test question ${it + 1}", "General Knowledge", "easy", listOf("Correct answer", "Wrong answer"), 0)
        })
        override suspend fun save(game: CompletedGame): Result<GameEntity> {
            val entity = GameEntity(game.id, game.startedAt, game.finishedAt, game.completedDate,
                "Všetky kategórie", game.config.difficulty, game.config.type, game.config.mode,
                game.durationMillis, game.answers.size, game.correctCount, game.answers.size - game.correctCount)
            saved = GameDetail(entity, game.answers.mapIndexed { index, answer ->
                AnswerEntity(game.id, index + 1, answer.question.text, answer.question.category,
                    answer.question.difficulty, answer.question.options, answer.question.correctIndex,
                    answer.selectedIndex, answer.elapsedMillis)
            })
            games.value = listOf(entity)
            return Result.success(entity)
        }
        override suspend fun detail(id: String) = Result.success(requireNotNull(saved))
        override suspend fun allGames() = games.value
    }
    @Test fun onboardingClassicResultAndHistoryFlow() {
        val profiles = Profiles()
        val repository = Repository()
        lateinit var model: QuizViewModel
        compose.runOnUiThread {
            val factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = QuizViewModel(repository, profiles) as T
            }
            model = ViewModelProvider(compose.activity, factory)[QuizViewModel::class.java]
        }
        compose.setContent { ZadanieMOBVTheme { QuizApp(model) } }
        compose.onNodeWithText("Meno").performTextInput("Tester")
        compose.onNodeWithText("Začať objavovať").performScrollTo().performClick()
        compose.onNodeWithText("Spustiť kvíz").performScrollTo().performClick()
        repeat(10) { index ->
            compose.waitUntil(5_000) { model.state.value.game.number == index + 1 && model.state.value.game.ready }
            compose.onNodeWithText("Correct answer").performScrollTo().performClick()
        }
        compose.waitUntil(5_000) { model.state.value.screen == Screen.RESULT }
        compose.onNodeWithText("10 / 10").assertIsDisplayed()
        compose.onNodeWithText("Pozrieť odpovede").performScrollTo().performClick()
        compose.waitUntil(5_000) { model.state.value.detail != null }
        compose.onNodeWithText("1. Test question 1").assertExists()
        compose.onNodeWithText("História").performClick()
        compose.onNodeWithText("10/10 správne", substring = true).assertExists()
        assertEquals("Tester", profiles.profile.value.name)
        assertEquals(10, repository.saved!!.answers.size)
    }
}
