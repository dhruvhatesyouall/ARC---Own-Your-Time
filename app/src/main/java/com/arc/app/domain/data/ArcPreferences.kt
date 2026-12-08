package com.arc.app.domain.data

import kotlinx.coroutines.flow.Flow

enum class RestrictionMode { GENTLE, FOCUS, EXTREME_PLACEHOLDER }

data class ArcPreferences(val mode: RestrictionMode, val appBlockEnabled: Boolean, val timeBlockEnabled: Boolean)

interface PreferencesRepository {
    val preferences: Flow<ArcPreferences>
    suspend fun setMode(mode: RestrictionMode)
    suspend fun setAppBlockEnabled(enabled: Boolean)
    suspend fun setTimeBlockEnabled(enabled: Boolean)
}
