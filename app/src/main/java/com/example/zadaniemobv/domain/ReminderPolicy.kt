package com.example.zadaniemobv.domain

import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

object ReminderPolicy {
    fun message(hasProfile: Boolean, alreadyReminded: Boolean, qualifiedToday: Boolean,
                lastOpened: Long, now: ZonedDateTime): String? {
        if (!hasProfile || alreadyReminded) return null
        val inactive = lastOpened > 0 && Duration.between(Instant.ofEpochMilli(lastOpened), now.toInstant()).toDays() >= 3
        return when {
            inactive -> "Čakajú vás ďalšie otázky. Vráťte sa a vyskúšajte nový kvíz!"
            !qualifiedToday && now.hour >= 18 -> "Dnešná výzva čaká: dokončite kvíz s úspešnosťou aspoň 80 %."
            else -> null
        }
    }
}
