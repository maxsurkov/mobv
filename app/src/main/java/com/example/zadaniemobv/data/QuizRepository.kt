package com.example.zadaniemobv.data

import com.example.zadaniemobv.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import retrofit2.HttpException

interface QuizRepository {
    val games: Flow<List<GameEntity>>
    suspend fun categories(): Result<List<Category>>
    suspend fun questions(config: QuizConfig): Result<List<Question>>
    suspend fun save(game: CompletedGame): Result<GameEntity>
    suspend fun detail(id: String): Result<GameDetail>
    suspend fun allGames(): List<GameEntity>
}
class DefaultQuizRepository(
    private val local: QuizLocalDataSource,
    private val remote: TriviaRemoteDataSource
) : QuizRepository {
    override val games = local.games
    override suspend fun categories() = safely { remote.categories() }
    override suspend fun questions(config: QuizConfig) = safely { remote.questions(config) }
    override suspend fun save(game: CompletedGame) = safely { local.save(game) }
    override suspend fun detail(id: String) = safely { local.detail(id) ?: error("Výsledok sa nenašiel.") }
    override suspend fun allGames() = local.allGames()

    private suspend fun <T> safely(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val message = when (e) {
            is QuizDataException -> e.message!!
            is java.net.SocketTimeoutException -> "Server neodpovedá včas. Skúste znova."
            is IOException -> "Pripojenie zlyhalo. Skontrolujte internet a skúste znova."
            is HttpException -> "Chyba servera (${e.code()}). Skúste znova neskôr."
            else -> "Údaje sa nepodarilo spracovať alebo uložiť. Skúste znova."
        }
        Result.failure(QuizDataException(message))
    }
}
