package com.example.zadaniemobv

import com.example.zadaniemobv.domain.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {
    private val today = LocalDate.of(2026, 1, 3)
    private fun score(daysAgo: Long, correct: Int = 8, total: Int = 10) = DailyScore(today.minusDays(daysAgo), correct, total)
    @Test fun sevenConsecutiveDaysAcrossYearBoundaryUnlockAchievement() {
        val result = StreakCalculator.calculate((0L..6L).map { score(it) }, today)
        assertEquals(7, result.current); assertTrue(result.earned); assertTrue(result.qualifiedToday)
    }
    @Test fun todayMayStillBeCompletedAndDuplicateGamesCountOnce() {
        val result = StreakCalculator.calculate(listOf(score(1), score(1), score(2), score(0, 7)), today)
        assertEquals(2, result.current); assertFalse(result.qualifiedToday)
    }
    @Test fun missedDayResetsCurrentButKeepsAchievement() {
        val result = StreakCalculator.calculate((2L..8L).map { score(it) }, today)
        assertEquals(0, result.current); assertEquals(7, result.longest); assertTrue(result.earned)
    }
    @Test fun thresholdIsExactAndEmptyOrFutureGamesDoNotQualify() {
        val result = StreakCalculator.calculate(listOf(score(0, 4, 5), score(1, 79, 100), score(-1), score(2, 0, 0)), today)
        assertEquals(1, result.current); assertTrue(result.qualifiedToday)
    }
    @Test fun leapDayIsConsecutive() {
        val end = LocalDate.of(2024, 3, 1)
        val result = StreakCalculator.calculate((0L..6L).map { DailyScore(end.minusDays(it), 8, 10) }, end)
        assertEquals(7, result.current)
    }
}
