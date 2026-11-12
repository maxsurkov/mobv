package com.example.zadaniemobv

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModel
import com.example.zadaniemobv.data.*
import com.example.zadaniemobv.domain.*
import com.example.zadaniemobv.ui.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelTest {
    private class Profiles : ProfileStore {
        override val profile = MutableStateFlow(Profile("Tester", 0))
        override suspend fun save(name: String, avatar: Int) { profile.value = Profile(name, avatar) }
        override suspend fun markOpened(now: Long) = Unit
    }
    private class Repository : QuizRepository {
        override val games = MutableStateFlow<List<GameEntity>>(emptyList())
        var batches = 0
        var failBatch = false
        var failSave = false
        val saves = mutableListOf<CompletedGame>()
        override suspend fun categories() = Result.success(emptyList<Category>())
        override suspend fun questions(config: QuizConfig): Result<List<Question>> {
            batches++
            delay(10)
            return if (failBatch) Result.failure(Exception("Offline")) else Result.success(
                List(if (config.mode == GameMode.MARATHON) 50 else 10) {
                    Question("Question $batches/$it", "General", "easy", listOf("Correct", "Wrong"), 0)
                })
        }
        override suspend fun save(game: CompletedGame): Result<GameEntity> {
            saves += game
            return if (failSave) Result.failure(Exception("Disk")) else Result.success(GameEntity(
                game.id, game.startedAt, game.finishedAt, game.completedDate, "General", game.config.difficulty,
                game.config.type, game.config.mode, game.durationMillis, game.answers.size, game.correctCount,
                game.answers.size - game.correctCount))
        }
        override suspend fun detail(id: String) = Result.failure<GameDetail>(Exception("Missing"))
        override suspend fun allGames() = games.value
    }
    private fun test(block: suspend TestScope.(QuizViewModel, Repository) -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = Repository()
            val factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = QuizViewModel(repository, Profiles(),
                    tick = { testScheduler.currentTime }, wall = { 1_700_000_000_000 + testScheduler.currentTime }) as T
            }
            val model = ViewModelProvider(store, factory)[QuizViewModel::class.java]
            runCurrent()
            block(model, repository)
        } finally { store.clear(); Dispatchers.resetMain() }
    }
    @Test fun timeoutEndsMarathonAndPersistsExactlyOnce() = test { model, repo ->
        model.configure(QuizConfig(mode = GameMode.MARATHON))
        model.start(); advanceTimeBy(20); runCurrent()
        model.questionShown(1)
        advanceTimeBy(15_100); runCurrent()
        assertEquals(Screen.RESULT, model.state.value.screen)
        assertEquals(1, repo.saves.size)
        assertEquals(0, repo.saves.single().correctCount)
        model.answer(1, 0); runCurrent()
        assertEquals(1, repo.saves.size)
    }
    @Test fun prefetchContinuesPastFiftyWithoutChangingQuestionDeadline() = test { model, repo ->
        model.configure(QuizConfig(mode = GameMode.MARATHON))
        model.start(); advanceTimeBy(20); runCurrent()
        repeat(55) { index ->
            model.questionShown(index + 1)
            advanceTimeBy(20); runCurrent()
            model.answer(index + 1, 0)
        }
        assertEquals(2, repo.batches)
        assertEquals(56, model.state.value.game.number)
        model.questionShown(56); model.answer(56, 1); runCurrent()
        assertEquals(55, repo.saves.single().correctCount)
    }
    @Test fun failedPrefetchKeepsCurrentQuestionAndRetryResumesAtBatchBoundary() = test { model, repo ->
        model.configure(QuizConfig(mode = GameMode.MARATHON))
        model.start(); advanceTimeBy(20); runCurrent()
        repo.failBatch = true
        repeat(50) { index ->
            model.questionShown(index + 1)
            advanceTimeBy(20); runCurrent()
            model.answer(index + 1, 0)
        }
        assertNull(model.state.value.game.question)
        assertNotNull(model.state.value.game.error)
        assertEquals(0, repo.saves.size)
        repo.failBatch = false
        model.retryGame(); advanceTimeBy(20); runCurrent()
        assertNotNull(model.state.value.game.question)
        assertEquals(51, model.state.value.game.number)
        assertEquals(15_000, model.state.value.game.remainingMillis)
    }
    @Test fun saveFailureRetainsSameResultForRetry() = test { model, repo ->
        model.configure(QuizConfig(mode = GameMode.MARATHON)); model.start()
        advanceTimeBy(20); runCurrent()
        repo.failSave = true
        model.questionShown(1); model.answer(1, 1); runCurrent()
        assertEquals(Screen.GAME, model.state.value.screen)
        assertFalse(model.state.value.game.canAbandon)
        model.abandon()
        assertEquals(Screen.GAME, model.state.value.screen)
        repo.failSave = false
        model.retryGame(); runCurrent()
        assertEquals(Screen.RESULT, model.state.value.screen)
        assertEquals(repo.saves[0], repo.saves[1])
    }
    @Test fun staleClickCannotAnswerNextQuestion() = test { model, _ ->
        model.start(); advanceTimeBy(20); runCurrent()
        model.questionShown(1); model.answer(1, 0)
        model.questionShown(2); model.answer(1, 1)
        assertEquals(2, model.state.value.game.number)
        assertNotNull(model.state.value.game.question)
    }
}
