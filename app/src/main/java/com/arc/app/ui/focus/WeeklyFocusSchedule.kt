package com.arc.app.ui.focus

import java.time.DayOfWeek
import java.time.LocalDateTime

internal data class WeeklyFocusSchedule(
    val startMinute: Int = 9 * 60,
    val endMinute: Int = 17 * 60,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet()
) {
    val isValid: Boolean
        get() = startMinute in 0..1439 && endMinute in 0..1439 && startMinute != endMinute && days.isNotEmpty()

    fun isActive(now: LocalDateTime): Boolean {
        if (!isValid) return false
        val minute = now.hour * 60 + now.minute
        if (startMinute < endMinute) {
            return now.dayOfWeek in days && minute in startMinute until endMinute
        }
        return (now.dayOfWeek in days && minute >= startMinute) ||
            (now.dayOfWeek.minus(1) in days && minute < endMinute)
    }
}
