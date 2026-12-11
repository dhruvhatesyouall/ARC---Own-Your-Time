package com.arc.app.ui.focus

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

/** Session details live on this device and are keyed by the timer's recorded start time. */
class FocusDetails(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("arc_focus_details", 0)
    fun title(start: Long): String = prefs.getString("title_$start", "") ?: ""
    fun notes(start: Long): String = prefs.getString("notes_$start", "") ?: ""
    fun save(start: Long, title: String, notes: String) {
        if (start <= 0L) return
        prefs.edit().putString("title_$start", title.trim().take(80))
            .putString("notes_$start", notes.trim().take(1000)).apply()
    }
    fun observeChanges() = callbackFlow {
        var revision = 0
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            trySend(++revision)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(revision)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
}
