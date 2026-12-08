package com.arc.app.ui.focus

import android.content.Context
import com.arc.app.data.local.ArcDatabase
import com.arc.app.data.local.FocusSessionEntity
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

@EntryPoint
@InstallIn(SingletonComponent::class)
interface FocusDatabaseEntryPoint { fun database(): ArcDatabase }

/** Imports the existing preference history without deleting it. Safe to run repeatedly. */
class FocusHistoryStore(context: Context) {
    private val app = context.applicationContext
    private val db = EntryPointAccessors.fromApplication(app, FocusDatabaseEntryPoint::class.java).database()
    fun observe() = db.focusSessionDao().observeFinished()
    suspend fun importLegacy() = withContext(Dispatchers.IO) {
        val prefs = app.getSharedPreferences("arc_focus_timer", 0)
        val rows = try { JSONArray(prefs.getString("history", "[]")) } catch (_: Exception) { JSONArray() }
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val start = row.optLong("start")
            if (start <= 0) continue
            val end = row.optLong("end", start).coerceAtLeast(start)
            // Negative IDs reserve a stable namespace for the old preference records.
            val id = -start
            if (db.focusSessionDao().getById(id) != null) continue
            db.focusSessionDao().upsert(FocusSessionEntity(
                id = id, startTimeUtcMs = start, endTimeUtcMs = end,
                totalDurationMs = row.optLong("duration").coerceAtLeast(0L),
                status = row.optString("status", "Ended early"), restrictionModeActive = "NONE",
                createdAtUtcMs = start, targetDurationMs = row.optLong("target").coerceAtLeast(0L)
            ))
        }
    }
}
