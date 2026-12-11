package com.arc.app.ui.focus

import java.time.DayOfWeek
import java.time.LocalDateTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyFocusScheduleTest {
    @Test
    fun daytimeWindowIncludesStartAndExcludesEnd() {
        val schedule = WeeklyFocusSchedule(9 * 60, 10 * 60, setOf(DayOfWeek.MONDAY))
        assertFalse(schedule.isActive(LocalDateTime.parse("2026-12-14T08:59")))
        assertTrue(schedule.isActive(LocalDateTime.parse("2026-12-14T09:00")))
        assertTrue(schedule.isActive(LocalDateTime.parse("2026-12-14T09:59")))
        assertFalse(schedule.isActive(LocalDateTime.parse("2026-12-14T10:00")))
        assertFalse(schedule.isActive(LocalDateTime.parse("2026-12-15T09:00")))
    }

    @Test
    fun overnightWindowBelongsToTheDayItStartsAndCrossesWeekBoundary() {
        val schedule = WeeklyFocusSchedule(23 * 60, 2 * 60, setOf(DayOfWeek.SUNDAY))
        assertTrue(schedule.isActive(LocalDateTime.parse("2026-12-13T23:00")))
        assertTrue(schedule.isActive(LocalDateTime.parse("2026-12-14T01:59")))
        assertFalse(schedule.isActive(LocalDateTime.parse("2026-12-14T02:00")))
        assertFalse(schedule.isActive(LocalDateTime.parse("2026-12-14T23:00")))
    }

    @Test
    fun equalTimesAndMissingDaysDoNotBlock() {
        val now = LocalDateTime.parse("2026-12-14T09:00")
        assertFalse(WeeklyFocusSchedule(540, 540).isActive(now))
        assertFalse(WeeklyFocusSchedule(540, 600, emptySet()).isActive(now))
    }
}
