package com.arc.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// All instants and durations use milliseconds. Local dates use ISO-8601 strings.
@Entity(tableName = "application_usage", indices = [Index(value = ["packageName", "localDate", "zoneId"], unique = true), Index("localDate")])
data class ApplicationUsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val applicationName: String,
    val usageDurationMs: Long,
    val localDate: String,
    val zoneId: String,
    val lastUpdatedUtcMs: Long,
    val isComplete: Boolean,
)

@Entity(tableName = "focus_sessions", indices = [Index("startTimeUtcMs"), Index("status")])
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(tableName = "daily_statistics", indices = [Index(value = ["localDate", "zoneId"], unique = true)])
data class DailyStatisticsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val localDate: String,
    val zoneId: String,
    val totalScreenTimeMs: Long,
    val totalFocusTimeMs: Long,
    val completedSessions: Int,
    val lastUpdatedUtcMs: Long,
    val isComplete: Boolean,
)

@Entity(tableName = "app_time_limits")
data class AppTimeLimitEntity(
    @PrimaryKey val packageName: String,
    val dailyLimitMs: Long,
    val enabled: Boolean,
    val updatedAtUtcMs: Long,
)

@Entity(tableName = "restricted_apps")
data class RestrictedAppEntity(
    @PrimaryKey val packageName: String,
    val applicationName: String,
    val selectedForRestriction: Boolean,
    val updatedAtUtcMs: Long,
)

@Entity(
    tableName = "intervention_logs",
    foreignKeys = [ForeignKey(entity = FocusSessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("timestampUtcMs"), Index("sessionId")],
)
data class InterventionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val timestampUtcMs: Long,
    val modeAtTime: String,
    val actionTaken: String,
    val sessionId: Long? = null,
)

@Entity(tableName = "scheduled_restrictions", indices = [Index("enabled")])
data class ScheduledRestrictionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val daysOfWeekMask: Int,
    val restrictionMode: String,
    val enabled: Boolean,
    val updatedAtUtcMs: Long,
)
