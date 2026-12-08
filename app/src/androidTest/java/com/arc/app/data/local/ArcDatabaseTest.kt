package com.arc.app.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArcDatabaseTest {
    private lateinit var db: ArcDatabase

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ArcDatabase::class.java).build()
    }
    @After fun close() = db.close()

    @Test fun selectedAppsAndLimitsPersistAndUpdate() = runBlocking {
        val apps = db.restrictedAppDao()
        val limits = db.appTimeLimitDao()
        apps.upsert(RestrictedAppEntity("example.app", "Example", true, 1))
        apps.upsert(RestrictedAppEntity("other.app", "Other", false, 1))
        limits.upsert(AppTimeLimitEntity("example.app", 1_800_000, true, 1))
        assertEquals(listOf("example.app"), apps.observeSelected().first().map { it.packageName })
        limits.upsert(AppTimeLimitEntity("example.app", 3_600_000, true, 2))
        assertEquals(3_600_000L, limits.get("example.app")!!.dailyLimitMs)
        limits.delete("example.app")
        assertNull(limits.get("example.app"))
    }

    @Test fun usageAndStatisticsFilterDatesAndZones() = runBlocking {
        val usage = db.applicationUsageDao()
        usage.upsert(ApplicationUsageEntity(packageName = "example.app", applicationName = "Example", usageDurationMs = 100, localDate = "2026-12-06", zoneId = "Asia/Kolkata", lastUpdatedUtcMs = 1, isComplete = true))
        usage.upsert(ApplicationUsageEntity(packageName = "other.app", applicationName = "Other", usageDurationMs = 200, localDate = "2026-12-07", zoneId = "Asia/Kolkata", lastUpdatedUtcMs = 2, isComplete = false))
        assertEquals(1, usage.observeDay("2026-12-06", "Asia/Kolkata").first().size)
        assertEquals(0, usage.observeDay("2026-12-06", "UTC").first().size)
        usage.deleteDay("2026-12-06", "Asia/Kolkata")
        assertEquals(0, usage.observeDay("2026-12-06", "Asia/Kolkata").first().size)
        val stats = db.dailyStatisticsDao()
        stats.upsert(DailyStatisticsEntity(localDate = "2026-12-06", zoneId = "Asia/Kolkata", totalScreenTimeMs = 100, totalFocusTimeMs = 50, completedSessions = 1, lastUpdatedUtcMs = 1, isComplete = true))
        assertEquals(1, stats.observeRange("2026-12-01", "2026-12-06", "Asia/Kolkata").first().size)
        assertEquals(0, stats.observeRange("2026-12-07", "2026-12-10", "Asia/Kolkata").first().size)
    }

    @Test fun deletingSessionPreservesInterventionLog() = runBlocking {
        val sessions = db.focusSessionDao()
        val sessionId = sessions.insert(FocusSessionEntity(startTimeUtcMs = 100, status = "RUNNING", restrictionModeActive = "FOCUS", createdAtUtcMs = 100, targetDurationMs = 1000))
        db.interventionLogDao().insert(InterventionLogEntity(packageName = "example.app", timestampUtcMs = 150, modeAtTime = "FOCUS", actionTaken = "BLOCKED", sessionId = sessionId))
        sessions.deleteById(sessionId)
        assertNull(db.interventionLogDao().observeBetween(100, 200).first().single().sessionId)
    }

    @Test fun schedulesAndSessionsUpdate() = runBlocking {
        val dao = db.scheduledRestrictionDao()
        val id = dao.insert(ScheduledRestrictionEntity(startMinuteOfDay = 60, endMinuteOfDay = 120, daysOfWeekMask = 1, restrictionMode = "FOCUS", enabled = true, updatedAtUtcMs = 1))
        assertEquals(1, dao.observeEnabled().first().size)
        dao.update(ScheduledRestrictionEntity(id, 60, 120, 1, "FOCUS", false, 2))
        assertEquals(0, dao.observeEnabled().first().size)
        val sessions = db.focusSessionDao()
        val session = FocusSessionEntity(startTimeUtcMs = 100, status = "RUNNING", restrictionModeActive = "FOCUS", createdAtUtcMs = 100, targetDurationMs = 1000)
        val sessionId = sessions.insert(session)
        sessions.update(session.copy(id = sessionId, status = "COMPLETED", endTimeUtcMs = 1100, totalDurationMs = 1000))
        assertEquals("COMPLETED", sessions.getById(sessionId)!!.status)
        assertEquals(1, sessions.observeBetween(100, 101).first().size)
    }
}
