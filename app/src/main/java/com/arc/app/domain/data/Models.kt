package com.arc.app.domain.data

data class ApplicationUsage(
    val id: Long = 0,
    val packageName: String,
    val applicationName: String,
    val usageDurationMs: Long,
    val localDate: String,
    val zoneId: String,
    val lastUpdatedUtcMs: Long,
    val isComplete: Boolean,
)

data class FocusSession(
    val id: Long = 0,
    val startTimeUtcMs: Long,
    val endTimeUtcMs: Long? = null,
    val totalDurationMs: Long = 0,
    val status: String,
    val restrictionModeActive: String,
    val createdAtUtcMs: Long,
    val targetDurationMs: Long,
    val runningSinceUtcMs: Long? = null,
    val runningSinceElapsedRealtimeMs: Long? = null,
    val bootCount: Int? = null,
)

data class DailyStatistics(
    val id: Long = 0,
    val localDate: String,
    val zoneId: String,
    val totalScreenTimeMs: Long,
    val totalFocusTimeMs: Long,
    val completedSessions: Int,
    val lastUpdatedUtcMs: Long,
    val isComplete: Boolean,
)

data class AppTimeLimit(
    val packageName: String,
    val dailyLimitMs: Long,
    val enabled: Boolean,
    val updatedAtUtcMs: Long,
)

data class RestrictedApp(
    val packageName: String,
    val applicationName: String,
    val selectedForRestriction: Boolean,
    val updatedAtUtcMs: Long,
)

data class InterventionLog(
    val id: Long = 0,
    val packageName: String,
    val timestampUtcMs: Long,
    val modeAtTime: String,
    val actionTaken: String,
    val sessionId: Long? = null,
)

data class ScheduledRestriction(
    val id: Long = 0,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val daysOfWeekMask: Int,
    val restrictionMode: String,
    val enabled: Boolean,
    val updatedAtUtcMs: Long,
)
