package com.arc.app.data.repository

import com.arc.app.data.local.*
import com.arc.app.domain.data.*

internal fun ApplicationUsage.toApplicationUsageEntity(): ApplicationUsageEntity = ApplicationUsageEntity(
    id = id,
    packageName = packageName,
    applicationName = applicationName,
    usageDurationMs = usageDurationMs,
    localDate = localDate,
    zoneId = zoneId,
    lastUpdatedUtcMs = lastUpdatedUtcMs,
    isComplete = isComplete,
)

internal fun ApplicationUsageEntity.toApplicationUsage(): ApplicationUsage = ApplicationUsage(
    id = id,
    packageName = packageName,
    applicationName = applicationName,
    usageDurationMs = usageDurationMs,
    localDate = localDate,
    zoneId = zoneId,
    lastUpdatedUtcMs = lastUpdatedUtcMs,
    isComplete = isComplete,
)

internal fun FocusSession.toFocusSessionEntity(): FocusSessionEntity = FocusSessionEntity(
    id = id,
    startTimeUtcMs = startTimeUtcMs,
    endTimeUtcMs = endTimeUtcMs,
    totalDurationMs = totalDurationMs,
    status = status,
    restrictionModeActive = restrictionModeActive,
    createdAtUtcMs = createdAtUtcMs,
    targetDurationMs = targetDurationMs,
    runningSinceUtcMs = runningSinceUtcMs,
    runningSinceElapsedRealtimeMs = runningSinceElapsedRealtimeMs,
    bootCount = bootCount,
)

internal fun FocusSessionEntity.toFocusSession(): FocusSession = FocusSession(
    id = id,
    startTimeUtcMs = startTimeUtcMs,
    endTimeUtcMs = endTimeUtcMs,
    totalDurationMs = totalDurationMs,
    status = status,
    restrictionModeActive = restrictionModeActive,
    createdAtUtcMs = createdAtUtcMs,
    targetDurationMs = targetDurationMs,
    runningSinceUtcMs = runningSinceUtcMs,
    runningSinceElapsedRealtimeMs = runningSinceElapsedRealtimeMs,
    bootCount = bootCount,
)

internal fun DailyStatistics.toDailyStatisticsEntity(): DailyStatisticsEntity = DailyStatisticsEntity(
    id = id,
    localDate = localDate,
    zoneId = zoneId,
    totalScreenTimeMs = totalScreenTimeMs,
    totalFocusTimeMs = totalFocusTimeMs,
    completedSessions = completedSessions,
    lastUpdatedUtcMs = lastUpdatedUtcMs,
    isComplete = isComplete,
)

internal fun DailyStatisticsEntity.toDailyStatistics(): DailyStatistics = DailyStatistics(
    id = id,
    localDate = localDate,
    zoneId = zoneId,
    totalScreenTimeMs = totalScreenTimeMs,
    totalFocusTimeMs = totalFocusTimeMs,
    completedSessions = completedSessions,
    lastUpdatedUtcMs = lastUpdatedUtcMs,
    isComplete = isComplete,
)

internal fun AppTimeLimit.toAppTimeLimitEntity(): AppTimeLimitEntity = AppTimeLimitEntity(
    packageName = packageName,
    dailyLimitMs = dailyLimitMs,
    enabled = enabled,
    updatedAtUtcMs = updatedAtUtcMs,
)

internal fun AppTimeLimitEntity.toAppTimeLimit(): AppTimeLimit = AppTimeLimit(
    packageName = packageName,
    dailyLimitMs = dailyLimitMs,
    enabled = enabled,
    updatedAtUtcMs = updatedAtUtcMs,
)

internal fun RestrictedApp.toRestrictedAppEntity(): RestrictedAppEntity = RestrictedAppEntity(
    packageName = packageName,
    applicationName = applicationName,
    selectedForRestriction = selectedForRestriction,
    updatedAtUtcMs = updatedAtUtcMs,
)

internal fun RestrictedAppEntity.toRestrictedApp(): RestrictedApp = RestrictedApp(
    packageName = packageName,
    applicationName = applicationName,
    selectedForRestriction = selectedForRestriction,
    updatedAtUtcMs = updatedAtUtcMs,
)

internal fun InterventionLog.toInterventionLogEntity(): InterventionLogEntity = InterventionLogEntity(
    id = id,
    packageName = packageName,
    timestampUtcMs = timestampUtcMs,
    modeAtTime = modeAtTime,
    actionTaken = actionTaken,
    sessionId = sessionId,
)

internal fun InterventionLogEntity.toInterventionLog(): InterventionLog = InterventionLog(
    id = id,
    packageName = packageName,
    timestampUtcMs = timestampUtcMs,
    modeAtTime = modeAtTime,
    actionTaken = actionTaken,
    sessionId = sessionId,
)

internal fun ScheduledRestriction.toScheduledRestrictionEntity(): ScheduledRestrictionEntity = ScheduledRestrictionEntity(
    id = id,
    startMinuteOfDay = startMinuteOfDay,
    endMinuteOfDay = endMinuteOfDay,
    daysOfWeekMask = daysOfWeekMask,
    restrictionMode = restrictionMode,
    enabled = enabled,
    updatedAtUtcMs = updatedAtUtcMs,
)

internal fun ScheduledRestrictionEntity.toScheduledRestriction(): ScheduledRestriction = ScheduledRestriction(
    id = id,
    startMinuteOfDay = startMinuteOfDay,
    endMinuteOfDay = endMinuteOfDay,
    daysOfWeekMask = daysOfWeekMask,
    restrictionMode = restrictionMode,
    enabled = enabled,
    updatedAtUtcMs = updatedAtUtcMs,
)
