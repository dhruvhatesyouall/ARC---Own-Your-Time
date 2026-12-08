package com.arc.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ApplicationUsageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(row: ApplicationUsageEntity): Long
    @Query("SELECT * FROM application_usage WHERE localDate = :date AND zoneId = :zoneId ORDER BY usageDurationMs DESC") fun observeDay(date: String, zoneId: String): Flow<List<ApplicationUsageEntity>>
    @Query("DELETE FROM application_usage WHERE localDate = :date AND zoneId = :zoneId") suspend fun deleteDay(date: String, zoneId: String)
}

@Dao
interface FocusSessionDao {
    @Insert suspend fun insert(row: FocusSessionEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(row: FocusSessionEntity): Long
    @Query("SELECT * FROM focus_sessions WHERE endTimeUtcMs IS NOT NULL ORDER BY startTimeUtcMs DESC") fun observeFinished(): Flow<List<FocusSessionEntity>>
    @Update suspend fun update(row: FocusSessionEntity)
    @Query("SELECT * FROM focus_sessions WHERE id = :id") suspend fun getById(id: Long): FocusSessionEntity?
    @Query("SELECT * FROM focus_sessions WHERE startTimeUtcMs >= :start AND startTimeUtcMs < :end ORDER BY startTimeUtcMs DESC") fun observeBetween(start: Long, end: Long): Flow<List<FocusSessionEntity>>
    @Query("DELETE FROM focus_sessions WHERE id = :id") suspend fun deleteById(id: Long)
}

@Dao
interface DailyStatisticsDao {
    @Query("SELECT * FROM daily_statistics WHERE localDate = :date AND zoneId = :zoneId LIMIT 1") suspend fun getDay(date: String, zoneId: String): DailyStatisticsEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(row: DailyStatisticsEntity): Long
    @Query("SELECT * FROM daily_statistics WHERE zoneId = :zoneId AND localDate BETWEEN :start AND :end ORDER BY localDate") fun observeRange(start: String, end: String, zoneId: String): Flow<List<DailyStatisticsEntity>>
    @Query("DELETE FROM daily_statistics WHERE localDate = :date AND zoneId = :zoneId") suspend fun deleteDay(date: String, zoneId: String)
}

@Dao
interface AppTimeLimitDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(row: AppTimeLimitEntity)
    @Query("SELECT * FROM app_time_limits WHERE packageName = :packageName") suspend fun get(packageName: String): AppTimeLimitEntity?
    @Query("SELECT * FROM app_time_limits ORDER BY packageName") fun observeAll(): Flow<List<AppTimeLimitEntity>>
    @Query("DELETE FROM app_time_limits WHERE packageName = :packageName") suspend fun delete(packageName: String)
}

@Dao
interface RestrictedAppDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(row: RestrictedAppEntity)
    @Query("SELECT * FROM restricted_apps WHERE selectedForRestriction = 1 ORDER BY applicationName COLLATE NOCASE") fun observeSelected(): Flow<List<RestrictedAppEntity>>
    @Query("SELECT * FROM restricted_apps WHERE packageName = :packageName") suspend fun get(packageName: String): RestrictedAppEntity?
    @Query("DELETE FROM restricted_apps WHERE packageName = :packageName") suspend fun delete(packageName: String)
}

@Dao
interface InterventionLogDao {
    @Insert suspend fun insert(row: InterventionLogEntity): Long
    @Query("SELECT * FROM intervention_logs WHERE timestampUtcMs >= :start AND timestampUtcMs < :end ORDER BY timestampUtcMs DESC") fun observeBetween(start: Long, end: Long): Flow<List<InterventionLogEntity>>
    @Query("DELETE FROM intervention_logs WHERE id = :id") suspend fun deleteById(id: Long)
}

@Dao
interface ScheduledRestrictionDao {
    @Insert suspend fun insert(row: ScheduledRestrictionEntity): Long
    @Update suspend fun update(row: ScheduledRestrictionEntity)
    @Query("SELECT * FROM scheduled_restrictions WHERE enabled = 1 ORDER BY startMinuteOfDay") fun observeEnabled(): Flow<List<ScheduledRestrictionEntity>>
    @Query("DELETE FROM scheduled_restrictions WHERE id = :id") suspend fun deleteById(id: Long)
}
