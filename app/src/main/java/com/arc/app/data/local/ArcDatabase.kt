package com.arc.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ApplicationUsageEntity::class, FocusSessionEntity::class, DailyStatisticsEntity::class,
        AppTimeLimitEntity::class, RestrictedAppEntity::class, InterventionLogEntity::class,
        ScheduledRestrictionEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class ArcDatabase : RoomDatabase() {
    abstract fun applicationUsageDao(): ApplicationUsageDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun dailyStatisticsDao(): DailyStatisticsDao
    abstract fun appTimeLimitDao(): AppTimeLimitDao
    abstract fun restrictedAppDao(): RestrictedAppDao
    abstract fun interventionLogDao(): InterventionLogDao
    abstract fun scheduledRestrictionDao(): ScheduledRestrictionDao
}
