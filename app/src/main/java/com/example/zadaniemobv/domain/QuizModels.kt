package com.example.zadaniemobv.domain

import java.time.LocalDate
import java.util.UUID

enum class GameMode(val label: String) { CLASSIC("Klasický kvíz"), MARATHON("Maratón") }
enum class Difficulty(val label: String, val api: String?) {
    ANY("Ľubovoľná", null), EASY("Ľahká", "easy"), MEDIUM("Stredná", "medium"), HARD("Ťažká", "hard")
}
enum class QuestionType(val label: String, val api: String) {
    MULTIPLE("4 možnosti", "multiple"), BOOLEAN("Pravda / Nepravda", "boolean")
}
data class Category(val id: Int, val name: String)
data class QuizConfig(
    val category: Category? = null,
    val difficulty: Difficulty = Difficulty.ANY,
    val type: QuestionType = QuestionType.MULTIPLE,
    val mode: GameMode = GameMode.CLASSIC
)
data class Question(
    val text: String, val category: String, val difficulty: String,
    val options: List<String>, val correctIndex: Int
)
data class Answer(val question: Question, val selectedIndex: Int?, val elapsedMillis: Long) {
    val correct: Boolean get() = selectedIndex == question.correctIndex
}
data class CompletedGame(
    val id: String, val config: QuizConfig, val startedAt: Long, val finishedAt: Long,
    val completedDate: LocalDate, val durationMillis: Long, val answers: List<Answer>
) {
    val correctCount: Int get() = answers.count { it.correct }
}

// Cas pochadza z monotonneho zdroja, preto zmena hodin nepredlzi otazku.
class GameSession(val config: QuizConfig, val startedAt: Long, private val startTick: Long) {
    val id: String = UUID.randomUUID().toString()
    private val recorded = mutableListOf<Answer>()
    val answers: List<Answer> get() = recorded.toList()
    var question: Question? = null
        private set
    var shownAt: Long? = null
        private set
    var finished = false
        private set
    private var endTick: Long? = null
    val number: Int get() = recorded.size + 1

    fun offer(question: Question) {
        check(this.question == null && !finished)
        this.question = question
        shownAt = null
    }

    fun markShown(now: Long) {
        if (question != null && shownAt == null && !finished) shownAt = now
    }

    fun remainingMillis(now: Long): Long = shownAt?.let { (LIMIT - (now - it)).coerceIn(0, LIMIT) } ?: LIMIT

    fun answer(index: Int?, now: Long): Answer? {
        val current = question ?: return null
        val start = shownAt ?: return null
        if (finished || (index != null && index !in current.options.indices)) return null
        val elapsed = (now - start).coerceIn(0, LIMIT)
        if (index == null && elapsed < LIMIT) return null
        val answer = Answer(current, if (elapsed >= LIMIT) null else index, elapsed)
        recorded += answer
        question = null
        shownAt = null
        finished = (config.mode == GameMode.MARATHON && !answer.correct) ||
            (config.mode == GameMode.CLASSIC && recorded.size == 10)
        if (finished) endTick = now
        return answer
    }

    fun complete(finishedAt: Long, date: LocalDate): CompletedGame {
        check(finished)
        return CompletedGame(id, config, startedAt, finishedAt, date,
            (requireNotNull(endTick) - startTick).coerceAtLeast(0), answers)
    }

    companion object { const val LIMIT = 15_000L }
}

data class DailyScore(val date: LocalDate, val correct: Int, val total: Int)
data class Streak(val current: Int, val longest: Int, val qualifiedToday: Boolean) {
    val earned: Boolean get() = longest >= 7
}
object StreakCalculator {
    fun calculate(scores: List<DailyScore>, today: LocalDate): Streak {
        val dates = scores.filter { it.total > 0 && it.correct.toLong() * 100 >= it.total.toLong() * 80 }
            .map { it.date }.filter { !it.isAfter(today) }.toSortedSet()
        var longest = 0
        var run = 0
        var previous: LocalDate? = null
        for (date in dates) {
            run = if (previous?.plusDays(1) == date) run + 1 else 1
            longest = maxOf(longest, run)
            previous = date
        }
        var cursor = if (today in dates) today else today.minusDays(1)
        var current = 0
        while (cursor in dates) { current++; cursor = cursor.minusDays(1) }
        return Streak(current, longest, today in dates)
    }
}
