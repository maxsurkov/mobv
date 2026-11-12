package com.example.zadaniemobv

import com.example.zadaniemobv.data.*
import com.example.zadaniemobv.domain.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TriviaRemoteDataSourceTest {
    private class FakeApi(val codes: MutableList<Int> = mutableListOf(0)) : TriviaApi {
        val amounts = mutableListOf<Int>()
        var category: Int? = null
        var difficulty: String? = null
        var type = ""
        override suspend fun categories() = CategoriesDto(listOf(CategoryDto(9, "General")))
        override suspend fun questions(amount: Int, category: Int?, difficulty: String?, type: String): QuestionsDto {
            amounts += amount; this.category = category; this.difficulty = difficulty; this.type = type
            val code = if (codes.size > 1) codes.removeAt(0) else codes.first()
            return QuestionsDto(code, if (code == 0) List(amount) { QuestionDto("General", "easy", "Question", "Correct",
                if (type == "boolean") listOf("Wrong") else listOf("Wrong1", "Wrong2", "Wrong3")) } else emptyList())
        }
    }
    @Test fun marathonRequestsFiftyAndDoesNotRefetchSuccessfulResponse() = runTest {
        val api = FakeApi()
        val source = TriviaRemoteDataSource(api, { testScheduler.currentTime }, { it })
        val config = QuizConfig(Category(9, "General"), Difficulty.HARD, QuestionType.MULTIPLE, GameMode.MARATHON)
        val questions = source.questions(config)
        assertEquals(listOf(50), api.amounts)
        assertEquals(50, questions.size)
        assertTrue(questions.all { it.options[it.correctIndex] == "Correct" && it.options.size == 4 })
        assertEquals(9, api.category); assertEquals("hard", api.difficulty); assertEquals("multiple", api.type)
        source.questions(config)
        assertEquals(5100, testScheduler.currentTime)
    }
    @Test fun retriesRateLimitAndReturnsBooleanOptions() = runTest {
        val api = FakeApi(mutableListOf(5, 0))
        val source = TriviaRemoteDataSource(api, { testScheduler.currentTime }, { it })
        val questions = source.questions(QuizConfig(type = QuestionType.BOOLEAN))
        assertEquals(listOf(10, 10), api.amounts)
        assertEquals(5100, testScheduler.currentTime)
        assertTrue(questions.all { it.options.size == 2 })
    }
    @Test fun noResultsFailsWithoutSilentlyChangingConfiguration() = runTest {
        val api = FakeApi(mutableListOf(1))
        val source = TriviaRemoteDataSource(api, { testScheduler.currentTime }, { it })
        try { source.questions(QuizConfig()); fail("Ocakavana chyba") } catch (_: QuizDataException) { }
        assertEquals(1, api.amounts.size)
    }
}
