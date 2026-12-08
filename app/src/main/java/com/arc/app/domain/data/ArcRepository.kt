package com.arc.app.domain.data

import kotlinx.coroutines.flow.Flow

interface ArcRepository {
    fun observeUsage(date: String, zoneId: String): Flow<List<ApplicationUsage>>
    suspend fun saveUsage(value: ApplicationUsage): Long
    suspend fun deleteUsage(date: String, zoneId: String)
    suspend fun saveSession(value: FocusSession): Long
    suspend fun updateSession(value: FocusSession)
    suspend fun session(id: Long): FocusSession?
    fun observeSessions(start: Long, end: Long): Flow<List<FocusSession>>
    suspend fun deleteSession(id: Long)
    fun observeStatistics(start: String, end: String, zoneId: String): Flow<List<DailyStatistics>>
    suspend fun saveStatistics(value: DailyStatistics): Long
    suspend fun deleteStatistics(date: String, zoneId: String)
    suspend fun saveTimeLimit(value: AppTimeLimit)
    suspend fun timeLimit(packageName: String): AppTimeLimit?
    fun observeTimeLimits(): Flow<List<AppTimeLimit>>
    suspend fun deleteTimeLimit(packageName: String)
    suspend fun saveRestrictedApp(value: RestrictedApp)
    suspend fun restrictedApp(packageName: String): RestrictedApp?
    fun observeRestrictedApps(): Flow<List<RestrictedApp>>
    suspend fun deleteRestrictedApp(packageName: String)
    suspend fun addIntervention(value: InterventionLog): Long
    fun observeInterventions(start: Long, end: Long): Flow<List<InterventionLog>>
    suspend fun deleteIntervention(id: Long)
    suspend fun addSchedule(value: ScheduledRestriction): Long
    suspend fun updateSchedule(value: ScheduledRestriction)
    fun observeSchedules(): Flow<List<ScheduledRestriction>>
    suspend fun deleteSchedule(id: Long)
}
