package com.arc.app.domain.restriction

import org.junit.Assert.assertEquals
import org.junit.Test

class RestrictionEngineTest {
    private fun base() = RestrictionInput(mode = Mode.FOCUS, selected = true, essential = false, usageAccess = true, detectionServiceAvailable = true)
    @Test fun essentialAppsAlwaysAllowed() = assertEquals(Decision.ALLOW, RestrictionEngine.decide(base().copy(essential = true, appBlockEnabled = true, sessionActive = true)))
    @Test fun activeSessionRestrictsSelectedApp() = assertEquals(Decision.RESTRICT, RestrictionEngine.decide(base().copy(appBlockEnabled = true, sessionActive = true)))
    @Test fun noSessionMeansNoAppBlock() = assertEquals(Decision.ALLOW, RestrictionEngine.decide(base().copy(appBlockEnabled = true)))
    @Test fun missingDetectorDoesNotPretendToBlock() = assertEquals(Decision.SERVICE_UNAVAILABLE, RestrictionEngine.decide(base().copy(detectionServiceAvailable = false, appBlockEnabled = true, sessionActive = true)))
    @Test fun dailyLimitRequiresPermission() = assertEquals(Decision.PERMISSION_REQUIRED, RestrictionEngine.decide(base().copy(usageAccess = false, timeBlockEnabled = true, dailyLimitMs = 1000)))
    @Test fun reachedLimitRestricts() = assertEquals(Decision.RESTRICT, RestrictionEngine.decide(base().copy(timeBlockEnabled = true, observedUsageMs = 1000, dailyLimitMs = 1000)))
    @Test fun appIsUsableUntilItsDailyBudgetIsReached() {
        val limit = base().copy(timeBlockEnabled = true, dailyLimitMs = 60_000)
        assertEquals(Decision.ALLOW, RestrictionEngine.decide(limit.copy(observedUsageMs = 59_999)))
        assertEquals(Decision.RESTRICT, RestrictionEngine.decide(limit.copy(observedUsageMs = 60_000)))
        assertEquals(Decision.OVERRIDE_ALLOWED,
            RestrictionEngine.decide(limit.copy(observedUsageMs = 60_001, userRequestedOverride = true)))
    }
    @Test fun missingDailyUsageDoesNotPreventScheduledBlocking() {
        val input = base().copy(timeBlockEnabled = true, dailyLimitMs = 60_000)
        assertEquals(Decision.SERVICE_UNAVAILABLE, RestrictionEngine.decide(input))
        assertEquals(Decision.RESTRICT,
            RestrictionEngine.decide(input.copy(appBlockEnabled = true, scheduleActive = true)))
    }
    @Test fun gentleReminds() = assertEquals(Decision.SHOW_REMINDER, RestrictionEngine.decide(base().copy(mode = Mode.GENTLE, gentleEnabled = true)))
    @Test fun overrideAllowedForUser() = assertEquals(Decision.OVERRIDE_ALLOWED, RestrictionEngine.decide(base().copy(appBlockEnabled = true, sessionActive = true, userRequestedOverride = true)))
    @Test fun extremeIsScaffoldOnly() = assertEquals(Decision.ALLOW, RestrictionEngine.decide(base().copy(mode = Mode.EXTREME_PLACEHOLDER, appBlockEnabled = true, sessionActive = true)))
}
