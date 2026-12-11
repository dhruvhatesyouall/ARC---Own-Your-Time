package com.arc.app.domain.usage

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageCalculatorTest {
    private fun e(t: Long, p: String, a: String, type: UsageEvent.Type) = UsageEvent(t, p, a, type)
    @Test fun overlapsAreCountedOnceInTotal() {
        val result = UsageCalculator.calculate(0, 100, listOf(
            e(10, "a", "A", UsageEvent.Type.RESUME), e(20, "b", "B", UsageEvent.Type.RESUME),
            e(50, "a", "A", UsageEvent.Type.PAUSE), e(70, "b", "B", UsageEvent.Type.PAUSE)))
        assertEquals(60L, result.observedForegroundMs)
        assertEquals(40L, result.byPackageMs["a"])
        assertEquals(50L, result.byPackageMs["b"])
    }
    @Test fun carryInAndScreenOffClipIntervals() {
        val result = UsageCalculator.calculate(100, 200, listOf(
            e(50, "a", "A", UsageEvent.Type.RESUME), e(150, "", "", UsageEvent.Type.SCREEN_OFF)))
        assertEquals(50L, result.observedForegroundMs)
        assertEquals(50L, result.byPackageMs["a"])
    }
    @Test fun samePackageActivitiesAreNotDoubleCounted() {
        val result = UsageCalculator.calculate(0, 100, listOf(
            e(10, "a", "A", UsageEvent.Type.RESUME), e(20, "a", "B", UsageEvent.Type.RESUME),
            e(40, "a", "A", UsageEvent.Type.PAUSE), e(60, "a", "B", UsageEvent.Type.PAUSE)))
        assertEquals(50L, result.byPackageMs["a"])
    }
    @Test fun appLeftOpenPastMidnightOnlyAccruesTimeAfterMidnight() {
        val result = UsageCalculator.calculate(100, 140,
            listOf(e(10, "a", "A", UsageEvent.Type.RESUME)))
        assertEquals(40L, result.byPackageMs["a"])
    }
}
