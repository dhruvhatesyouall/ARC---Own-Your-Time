package com.arc.app.ui.focus

import android.content.Context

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
    fun draftTitle() = prefs.getString("draft_title", "") ?: ""
    fun draftNotes() = prefs.getString("draft_notes", "") ?: ""
    fun saveDraft(title: String, notes: String) {
        prefs.edit().putString("draft_title", title.take(80)).putString("draft_notes", notes.take(1000)).apply()
    }
}
