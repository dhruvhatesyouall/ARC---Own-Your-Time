package com.arc.app.data.usage

import androidx.room.withTransaction
import com.arc.app.data.local.ApplicationUsageEntity
import com.arc.app.data.local.ArcDatabase
import com.arc.app.data.local.DailyStatisticsEntity
import com.arc.app.system.usage.AndroidUsageSource
import com.arc.app.system.usage.AppUsage
import com.arc.app.system.usage.UsageReadResult
import com.arc.app.system.usage.UsageSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

sealed interface UsageResult {
    data class Current(val data: UsageSnapshot) : UsageResult
    data class Cached(val date: LocalDate, val updatedAt: Long, val apps: List<AppUsage>, val totalObservedMs: Long?) : UsageResult
    data object PermissionRequired : UsageResult
    data object Unavailable : UsageResult
}

class UsageRepository @Inject constructor(
    private val source: AndroidUsageSource,
    private val db: ArcDatabase,
) {
    fun hasAccess(): Boolean = source.hasAccess()

    suspend fun read(date: LocalDate, zone: ZoneId, now: Instant = Instant.now()): UsageResult = withContext(Dispatchers.IO) {
        val cached = db.applicationUsageDao().observeDay(date.toString(), zone.id).first()
        // Preserve earlier snapshots when Android's short retention no longer covers the day.
        if (date < now.atZone(zone).toLocalDate() && cached.isNotEmpty()) {
            return@withContext cachedResult(date, zone, cached)
        }
        when (val result = source.read(date, zone, now)) {
            is UsageReadResult.Available -> {
                val snapshot = result.snapshot
                if (snapshot.apps.isNotEmpty()) {
                    db.withTransaction {
                        db.applicationUsageDao().deleteDay(date.toString(), zone.id)
                        val existing = db.dailyStatisticsDao().getDay(date.toString(), zone.id)
                        db.dailyStatisticsDao().upsert(DailyStatisticsEntity(
                            id = existing?.id ?: 0,
                            localDate = date.toString(),
                            zoneId = zone.id,
                            totalScreenTimeMs = snapshot.totalObservedMs,
                            totalFocusTimeMs = existing?.totalFocusTimeMs ?: 0,
                            completedSessions = existing?.completedSessions ?: 0,
                            lastUpdatedUtcMs = snapshot.endUtcMs,
                            isComplete = false,
                        ))
                        snapshot.apps.forEach { app ->
                            db.applicationUsageDao().upsert(ApplicationUsageEntity(
                                packageName = app.packageName,
                                applicationName = app.displayName,
                                usageDurationMs = app.durationMs,
                                localDate = date.toString(),
                                zoneId = zone.id,
                                lastUpdatedUtcMs = snapshot.endUtcMs,
                                isComplete = false,
                            ))
                        }
                    }
                }
                UsageResult.Current(snapshot)
            }
            UsageReadResult.PermissionRequired -> if (cached.isNotEmpty()) cachedResult(date, zone, cached) else UsageResult.PermissionRequired
            UsageReadResult.Unavailable -> if (cached.isNotEmpty()) cachedResult(date, zone, cached) else UsageResult.Unavailable
        }
    }

    private suspend fun cachedResult(date: LocalDate, zone: ZoneId, rows: List<ApplicationUsageEntity>): UsageResult.Cached {
        val updatedAt = rows.maxOf { it.lastUpdatedUtcMs }
        val daily = db.dailyStatisticsDao().getDay(date.toString(), zone.id)
        // Trust a total only when it belongs to the same snapshot as every app row.
        val total = daily?.takeIf { it.lastUpdatedUtcMs == updatedAt && rows.all { row -> row.lastUpdatedUtcMs == updatedAt } }?.totalScreenTimeMs
        return UsageResult.Cached(date, updatedAt,
            rows.map { AppUsage(it.packageName, source.displayName(it.packageName), it.usageDurationMs) }, total)
    }
}
