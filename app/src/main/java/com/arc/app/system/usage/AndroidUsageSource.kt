package com.arc.app.system.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.UserManager
import com.arc.app.domain.usage.UsageCalculator
import com.arc.app.domain.usage.UsageEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import dagger.hilt.android.qualifiers.ApplicationContext

/** An observed usage snapshot. Data may be incomplete when Android has discarded events. */
data class UsageSnapshot(
    val date: LocalDate,
    val zoneId: String,
    val endUtcMs: Long,
    val totalObservedMs: Long,
    val apps: List<AppUsage>,
)
data class AppUsage(val packageName: String, val displayName: String, val durationMs: Long)

sealed interface UsageReadResult {
    data class Available(val snapshot: UsageSnapshot) : UsageReadResult
    data object PermissionRequired : UsageReadResult
    data object Unavailable : UsageReadResult
}

class AndroidUsageSource @Inject constructor(@ApplicationContext private val context: Context) {
    /** Resolve the currently installed app's label; old cached text may be a guess. */
    fun displayName(packageName: String): String {
        val label = try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString().trim()
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: SecurityException) {
            null
        }
        return label?.takeIf { it.isNotBlank() && it != packageName }
            ?: "Name unavailable ($packageName)"
    }

    fun hasAccess(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun read(
        date: LocalDate,
        zone: ZoneId,
        now: Instant = Instant.now(),
        includeOngoingFromYesterday: Boolean = false
    ): UsageReadResult = withContext(Dispatchers.IO) {
        if (!hasAccess()) return@withContext UsageReadResult.PermissionRequired
        if (Build.VERSION.SDK_INT >= 24 && !context.getSystemService(UserManager::class.java).isUserUnlocked) {
            return@withContext UsageReadResult.Unavailable
        }
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = minOf(dayEnd, now.toEpochMilli())
        if (end <= start) return@withContext UsageReadResult.Unavailable
        // The earlier window can reveal an activity already resumed at midnight.
        // Android can retain fewer events, so the result is always marked as partial.
        val queryStart = start - 24L * 60 * 60 * 1000
        val manager = context.getSystemService(UsageStatsManager::class.java)
        val events = try { manager.queryEvents(queryStart, end) } catch (_: SecurityException) { null }
            ?: return@withContext UsageReadResult.Unavailable
        val input = mutableListOf<UsageEvent>()
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val type = when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> UsageEvent.Type.RESUME
                UsageEvents.Event.MOVE_TO_BACKGROUND -> UsageEvent.Type.PAUSE
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> UsageEvent.Type.SCREEN_OFF
                else -> continue
            }
            val pkg = event.packageName ?: ""
            if (type != UsageEvent.Type.SCREEN_OFF && pkg.isEmpty()) continue
            input.add(UsageEvent(event.timeStamp, pkg, event.className ?: "", type))
        }
        val hasActivityToday = input.any { it.timeMs >= start && it.type != UsageEvent.Type.SCREEN_OFF }
        if (!hasActivityToday && !includeOngoingFromYesterday) return@withContext UsageReadResult.Unavailable
        val summary = UsageCalculator.calculate(start, end, input)
        if (!hasActivityToday && summary.observedForegroundMs == 0L) return@withContext UsageReadResult.Unavailable
        val apps = summary.byPackageMs.map { (name, duration) ->
            AppUsage(name, displayName(name), duration)
        }.sortedByDescending { it.durationMs }
        UsageReadResult.Available(UsageSnapshot(date, zone.id, end, summary.observedForegroundMs, apps))
    }
}
