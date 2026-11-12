package com.example.zadaniemobv.data

import androidx.room.*
import com.example.zadaniemobv.domain.*
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import java.time.LocalDate

@Entity(tableName = "games", indices = [Index("finishedAt"), Index("category"), Index("completedDate")])
data class GameEntity(
    @PrimaryKey val id: String,
    val startedAt: Long, val finishedAt: Long, val completedDate: LocalDate,
    val category: String, val difficulty: Difficulty, val type: QuestionType, val mode: GameMode,
    val durationMillis: Long, val total: Int, val correct: Int, val incorrect: Int,
    val personalBest: Boolean = false
)
@Entity(tableName = "answers", primaryKeys = ["gameId", "position"],
    foreignKeys = [ForeignKey(entity = GameEntity::class, parentColumns = ["id"],
        childColumns = ["gameId"], onDelete = ForeignKey.CASCADE)], indices = [Index("gameId")])
data class AnswerEntity(
    val gameId: String, val position: Int, val question: String, val category: String,
    val difficulty: String, val options: List<String>, val correctIndex: Int,
    val selectedIndex: Int?, val elapsedMillis: Long
) {
    val isCorrect: Boolean get() = selectedIndex == correctIndex
}
data class GameDetail(
    @Embedded val game: GameEntity,
    @Relation(parentColumn = "id", entityColumn = "gameId") val answers: List<AnswerEntity>
)
class QuizConverters {
    @TypeConverter fun encodeOptions(value: List<String>): String = Json.encodeToString(value)
    @TypeConverter fun decodeOptions(value: String): List<String> = Json.decodeFromString(value)
    @TypeConverter fun encodeDate(value: LocalDate): String = value.toString()
    @TypeConverter fun decodeDate(value: String): LocalDate = LocalDate.parse(value)
    @TypeConverter fun encodeMode(value: GameMode): String = value.name
    @TypeConverter fun decodeMode(value: String): GameMode = GameMode.valueOf(value)
    @TypeConverter fun encodeDifficulty(value: Difficulty): String = value.name
    @TypeConverter fun decodeDifficulty(value: String): Difficulty = Difficulty.valueOf(value)
    @TypeConverter fun encodeType(value: QuestionType): String = value.name
    @TypeConverter fun decodeType(value: String): QuestionType = QuestionType.valueOf(value)
}
@Dao
abstract class QuizDao {
    @Query("SELECT * FROM games ORDER BY finishedAt DESC")
    abstract fun observeGames(): Flow<List<GameEntity>>
    @Query("SELECT * FROM games ORDER BY finishedAt DESC")
    abstract suspend fun allGames(): List<GameEntity>
    @Transaction
    @Query("SELECT * FROM games WHERE id = :id")
    abstract suspend fun detail(id: String): GameDetail?
    @Query("SELECT * FROM games WHERE id = :id")
    abstract suspend fun game(id: String): GameEntity?
    @Query("SELECT COALESCE(MAX(correct), 0) FROM games WHERE mode = 'MARATHON'")
    abstract suspend fun marathonBest(): Int
    @Insert abstract suspend fun insertGame(game: GameEntity)
    @Insert abstract suspend fun insertAnswers(answers: List<AnswerEntity>)

    @Transaction
    open suspend fun save(game: GameEntity, answers: List<AnswerEntity>): GameEntity {
        game(game.id)?.let { return it }
        require(answers.size == game.total && game.correct + game.incorrect == game.total)
        require(answers.all { it.gameId == game.id })
        val stored = game.copy(personalBest = game.mode == GameMode.MARATHON && game.correct > marathonBest())
        insertGame(stored)
        insertAnswers(answers)
        return stored
    }
}
@Database(entities = [GameEntity::class, AnswerEntity::class], version = 1, exportSchema = true)
@TypeConverters(QuizConverters::class)
abstract class QuizDatabase : RoomDatabase() { abstract fun quizDao(): QuizDao }

class QuizLocalDataSource(private val dao: QuizDao) {
    val games = dao.observeGames()
    suspend fun allGames() = dao.allGames()
    suspend fun detail(id: String) = dao.detail(id)
    suspend fun save(completed: CompletedGame): GameEntity {
        val game = GameEntity(completed.id, completed.startedAt, completed.finishedAt, completed.completedDate,
            completed.config.category?.name ?: "Všetky kategórie", completed.config.difficulty,
            completed.config.type, completed.config.mode, completed.durationMillis,
            completed.answers.size, completed.correctCount, completed.answers.size - completed.correctCount)
        val answers = completed.answers.mapIndexed { index, answer ->
            AnswerEntity(game.id, index + 1, answer.question.text, answer.question.category,
                answer.question.difficulty, answer.question.options, answer.question.correctIndex,
                answer.selectedIndex, answer.elapsedMillis)
        }
        return dao.save(game, answers)
    }
}
