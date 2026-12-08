package com.arc.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.arc.app.domain.data.ArcPreferences
import com.arc.app.domain.data.PreferencesRepository
import com.arc.app.domain.data.RestrictionMode
import kotlinx.coroutines.flow.map

val Context.arcPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "arc_preferences")

class LocalPreferencesRepository(private val store: DataStore<Preferences>) : PreferencesRepository {
    private object Keys {
        val mode = stringPreferencesKey("restriction_mode")
        val appBlock = booleanPreferencesKey("app_block_enabled")
        val timeBlock = booleanPreferencesKey("time_block_enabled")
    }

    override val preferences = store.data.map { values ->
        val mode = RestrictionMode.entries.firstOrNull { it.name == values[Keys.mode] } ?: RestrictionMode.GENTLE
        ArcPreferences(mode, values[Keys.appBlock] ?: false, values[Keys.timeBlock] ?: false)
    }
    override suspend fun setMode(mode: RestrictionMode) {
        require(mode != RestrictionMode.EXTREME_PLACEHOLDER) { "Extreme Mode is not available yet" }
        store.edit { it[Keys.mode] = mode.name }
    }
    override suspend fun setAppBlockEnabled(enabled: Boolean) { store.edit { it[Keys.appBlock] = enabled } }
    override suspend fun setTimeBlockEnabled(enabled: Boolean) { store.edit { it[Keys.timeBlock] = enabled } }
}
