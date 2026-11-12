package com.example.zadaniemobv.data

import androidx.core.text.HtmlCompat
import com.example.zadaniemobv.domain.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

@Serializable data class CategoryDto(val id: Int, val name: String)
@Serializable data class CategoriesDto(@SerialName("trivia_categories") val categories: List<CategoryDto>)
@Serializable data class QuestionsDto(@SerialName("response_code") val code: Int, val results: List<QuestionDto> = emptyList())
@Serializable data class QuestionDto(
    val category: String, val difficulty: String, val question: String,
    @SerialName("correct_answer") val correct: String,
    @SerialName("incorrect_answers") val incorrect: List<String>
)
interface TriviaApi {
    @GET("api_category.php") suspend fun categories(): CategoriesDto
    @GET("api.php") suspend fun questions(
        @Query("amount") amount: Int, @Query("category") category: Int?,
        @Query("difficulty") difficulty: String?, @Query("type") type: String
    ): QuestionsDto
}
fun decodeHtml(text: String): String = HtmlCompat.fromHtml(text, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()

class TriviaRemoteDataSource(
    private val api: TriviaApi,
    private val now: () -> Long = { android.os.SystemClock.elapsedRealtime() },
    private val decode: (String) -> String = ::decodeHtml
) {
    private val requestLock = Mutex()
    private var lastRequest: Long? = null
    suspend fun categories(): List<Category> = api.categories().categories.map { Category(it.id, decode(it.name)) }

    suspend fun questions(config: QuizConfig): List<Question> = requestLock.withLock {
        // API dovoluje jednu poziadavku za 5 sekund pre jednu IP adresu.
        val count = if (config.mode == GameMode.MARATHON) 50 else 10
        var response: QuestionsDto? = null
        for (attemptNumber in 0..2) {
            lastRequest?.let { previous -> delay((5_100 - (now() - previous)).coerceAtLeast(0)) }
            lastRequest = now()
            val attempt = api.questions(count, config.category?.id, config.difficulty.api, config.type.api)
            response = attempt
            if (attempt.code != 5) break
        }
        val data = requireNotNull(response)
        when (data.code) {
            0 -> Unit
            1 -> throw QuizDataException("Pre túto kombináciu nie je dosť otázok ($count). Zvoľte širšiu kategóriu alebo náročnosť.")
            5 -> throw QuizDataException("Server je zaneprázdnený. Počkajte pár sekúnd a skúste znova.")
            else -> throw QuizDataException("Server odmietol požiadavku (kód ${data.code}). Skúste inú konfiguráciu.")
        }
        if (data.results.size != count) throw QuizDataException("Server vrátil neúplnú dávku otázok. Skúste znova.")
        data.results.map { dto ->
            val options = (listOf(dto.correct to true) + dto.incorrect.map { it to false }).shuffled()
            val expected = if (config.type == QuestionType.MULTIPLE) 4 else 2
            if (options.size != expected) throw QuizDataException("Server vrátil neplatné možnosti odpovede.")
            Question(decode(dto.question), decode(dto.category), dto.difficulty,
                options.map { decode(it.first) }, options.indexOfFirst { it.second })
        }
    }
}
class QuizDataException(message: String) : Exception(message)
