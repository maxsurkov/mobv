package com.example.zadaniemobv

import com.example.zadaniemobv.domain.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class GameSessionTest {
    private val question = Question("Otazka", "Kategoria", "easy", listOf("Ano", "Nie"), 0)
    private fun session(mode: GameMode = GameMode.CLASSIC) = GameSession(QuizConfig(mode = mode), 1000, 100)

    @Test fun timerStartsOnlyWhenQuestionAndOptionsAreVisible() {
        val session = session()
        session.offer(question)
        assertEquals(15_000, session.remainingMillis(90_000))
        assertNull(session.answer(0, 90_000))
        session.markShown(100_000)
        assertEquals(1, session.remainingMillis(114_999))
        session.markShown(110_000)
        assertEquals(0, session.remainingMillis(115_000))
    }
    @Test fun answerExactlyAtDeadlineIsIncorrectAndTimedOut() {
        val session = session(GameMode.MARATHON)
        session.offer(question); session.markShown(100)
        val answer = session.answer(0, 15_100)!!
        assertFalse(answer.correct)
        assertNull(answer.selectedIndex)
        assertEquals(15_000, answer.elapsedMillis)
        assertTrue(session.finished)
    }
    @Test fun correctAnswerBeforeDeadlineCountsAndDuplicateIsIgnored() {
        val session = session(GameMode.MARATHON)
        session.offer(question); session.markShown(100)
        assertTrue(session.answer(0, 15_099)!!.correct)
        assertNull(session.answer(0, 15_099))
        assertFalse(session.finished)
        assertEquals(1, session.answers.size)
    }
    @Test fun marathonEndsAtFirstWrongAnswer() {
        val session = session(GameMode.MARATHON)
        repeat(70) { session.offer(question); session.markShown(100); session.answer(0, 200) }
        session.offer(question); session.markShown(100)
        session.answer(1, 201)
        assertTrue(session.finished)
        assertEquals(70, session.complete(2000, LocalDate.of(2026, 11, 5)).correctCount)
        assertEquals(71, session.answers.size)
    }
    @Test fun classicFinishesExactlyAfterTenIncludingTimeouts() {
        val session = session()
        repeat(10) { index ->
            session.offer(question); session.markShown(100)
            assertNull(session.answer(null, 14_000))
            session.answer(null, 20_000)
            assertEquals(index == 9, session.finished)
        }
        val result = session.complete(3000, LocalDate.of(2026, 11, 5))
        assertEquals(0, result.correctCount)
        assertEquals(10, result.answers.size)
        assertEquals(19_900, result.durationMillis)
    }
    @Test fun pendingQuestionDoesNotTimeOutWhileNotDisplayed() {
        val session = session()
        session.offer(question); session.markShown(100); session.answer(0, 101)
        session.offer(question)
        assertNull(session.answer(null, 500_000))
        assertEquals(15_000, session.remainingMillis(500_000))
    }
}
