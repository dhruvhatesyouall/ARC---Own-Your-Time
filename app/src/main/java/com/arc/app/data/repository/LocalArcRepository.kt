package com.arc.app.data.repository

import com.arc.app.data.local.ArcDatabase
import com.arc.app.domain.data.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class LocalArcRepository @Inject constructor(private val db: ArcDatabase) : ArcRepository {
    override fun observeUsage(date: String, zoneId: String): Flow<List<ApplicationUsage>> = db.applicationUsageDao().observeDay(date, zoneId).map { rows -> rows.map { it.toApplicationUsage() } }
    override suspend fun saveUsage(value: ApplicationUsage) = db.applicationUsageDao().upsert(value.toApplicationUsageEntity())
    override suspend fun deleteUsage(date: String, zoneId: String) = db.applicationUsageDao().deleteDay(date, zoneId)
    override suspend fun saveSession(value: FocusSession) = db.focusSessionDao().insert(value.toFocusSessionEntity())
    override suspend fun updateSession(value: FocusSession) = db.focusSessionDao().update(value.toFocusSessionEntity())
    override suspend fun session(id: Long) = db.focusSessionDao().getById(id)?.toFocusSession()
    override fun observeSessions(start: Long, end: Long) = db.focusSessionDao().observeBetween(start, end).map { rows -> rows.map { it.toFocusSession() } }
    override suspend fun deleteSession(id: Long) = db.focusSessionDao().deleteById(id)
    override fun observeStatistics(start: String, end: String, zoneId: String) = db.dailyStatisticsDao().observeRange(start, end, zoneId).map { rows -> rows.map { it.toDailyStatistics() } }
    override suspend fun saveStatistics(value: DailyStatistics) = db.dailyStatisticsDao().upsert(value.toDailyStatisticsEntity())
    override suspend fun deleteStatistics(date: String, zoneId: String) = db.dailyStatisticsDao().deleteDay(date, zoneId)
    override suspend fun saveTimeLimit(value: AppTimeLimit) = db.appTimeLimitDao().upsert(value.toAppTimeLimitEntity())
    override suspend fun timeLimit(packageName: String) = db.appTimeLimitDao().get(packageName)?.toAppTimeLimit()
    override fun observeTimeLimits() = db.appTimeLimitDao().observeAll().map { rows -> rows.map { it.toAppTimeLimit() } }
    override suspend fun deleteTimeLimit(packageName: String) = db.appTimeLimitDao().delete(packageName)
    override suspend fun saveRestrictedApp(value: RestrictedApp) = db.restrictedAppDao().upsert(value.toRestrictedAppEntity())
    override suspend fun restrictedApp(packageName: String) = db.restrictedAppDao().get(packageName)?.toRestrictedApp()
    override fun observeRestrictedApps() = db.restrictedAppDao().observeSelected().map { rows -> rows.map { it.toRestrictedApp() } }
    override suspend fun deleteRestrictedApp(packageName: String) = db.restrictedAppDao().delete(packageName)
    override suspend fun addIntervention(value: InterventionLog) = db.interventionLogDao().insert(value.toInterventionLogEntity())
    override fun observeInterventions(start: Long, end: Long) = db.interventionLogDao().observeBetween(start, end).map { rows -> rows.map { it.toInterventionLog() } }
    override suspend fun deleteIntervention(id: Long) = db.interventionLogDao().deleteById(id)
    override suspend fun addSchedule(value: ScheduledRestriction) = db.scheduledRestrictionDao().insert(value.toScheduledRestrictionEntity())
    override suspend fun updateSchedule(value: ScheduledRestriction) = db.scheduledRestrictionDao().update(value.toScheduledRestrictionEntity())
    override fun observeSchedules() = db.scheduledRestrictionDao().observeEnabled().map { rows -> rows.map { it.toScheduledRestriction() } }
    override suspend fun deleteSchedule(id: Long) = db.scheduledRestrictionDao().deleteById(id)
}
