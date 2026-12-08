package com.arc.app.domain.restriction

/** Pure policy decisions only. Android detection and enforcement are separate and are not implemented here. */
enum class Decision { ALLOW, SHOW_REMINDER, RESTRICT, OVERRIDE_ALLOWED, PERMISSION_REQUIRED, SERVICE_UNAVAILABLE }
enum class Mode { GENTLE, FOCUS, EXTREME_PLACEHOLDER }
data class RestrictionInput(
    val mode: Mode,
    val selected: Boolean,
    val essential: Boolean,
    val usageAccess: Boolean,
    val detectionServiceAvailable: Boolean,
    val gentleEnabled: Boolean = false,
    val sessionActive: Boolean = false,
    val scheduleActive: Boolean = false,
    val appBlockEnabled: Boolean = false,
    val timeBlockEnabled: Boolean = false,
    val observedUsageMs: Long? = null,
    val dailyLimitMs: Long? = null,
    val userRequestedOverride: Boolean = false,
)

object RestrictionEngine {
    fun decide(input: RestrictionInput): Decision {
        if (!input.selected || input.essential || input.mode == Mode.EXTREME_PLACEHOLDER) return Decision.ALLOW
        val appBlock = input.mode == Mode.FOCUS && input.appBlockEnabled && (input.sessionActive || input.scheduleActive)
        val limitEnabled = input.mode == Mode.FOCUS && input.timeBlockEnabled && input.dailyLimitMs != null && input.dailyLimitMs > 0
        val reminder = input.mode == Mode.GENTLE && input.gentleEnabled
        if (!appBlock && !limitEnabled && !reminder) return Decision.ALLOW
        if (!input.detectionServiceAvailable) return Decision.SERVICE_UNAVAILABLE
        if (limitEnabled && !input.usageAccess) return Decision.PERMISSION_REQUIRED
        if (limitEnabled && input.observedUsageMs == null && !appBlock) return Decision.SERVICE_UNAVAILABLE
        val limitReached = limitEnabled && input.observedUsageMs != null && input.observedUsageMs >= input.dailyLimitMs!!
        if (appBlock || limitReached) return if (input.userRequestedOverride) Decision.OVERRIDE_ALLOWED else Decision.RESTRICT
        if (reminder) return Decision.SHOW_REMINDER
        return Decision.ALLOW
    }
}
