package com.example.zadaniemobv

import com.example.zadaniemobv.domain.ReminderPolicy
import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime

class ReminderPolicyTest {
    private val now = ZonedDateTime.parse("2026-11-05T18:00:00+01:00[Europe/Bratislava]")
    private val opened = now.minusHours(1).toInstant().toEpochMilli()
    @Test fun eveningReminderRequiresUnfinishedChallenge() {
        assertNotNull(ReminderPolicy.message(true, false, false, opened, now))
        assertNull(ReminderPolicy.message(true, false, true, opened, now))
        assertNull(ReminderPolicy.message(true, false, false, opened, now.minusMinutes(1)))
    }
    @Test fun inactiveUserGetsReminderAfterThreeDays() {
        val old = now.minusDays(3).toInstant().toEpochMilli()
        assertNotNull(ReminderPolicy.message(true, false, true, old, now))
        assertNull(ReminderPolicy.message(true, false, true, old + 1, now))
    }
    @Test fun reminderIsSuppressedWithoutProfileOrAfterNotificationToday() {
        assertNull(ReminderPolicy.message(false, false, false, opened, now))
        assertNull(ReminderPolicy.message(true, true, false, opened, now))
    }
}
