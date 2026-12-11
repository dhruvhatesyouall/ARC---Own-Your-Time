package com.arc.app.ui.focus

import android.app.Application
import android.content.Intent
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Local timer; monotonic time keeps it accurate while the app is backgrounded. */
class FocusViewModel(application: Application) : AndroidViewModel(application) {
    private val restrictionSettings = FocusRestrictions(application)
    private val _restrictionStatus = MutableStateFlow<String?>(null)
    val restrictionStatus = _restrictionStatus.asStateFlow()

    internal fun reportRestrictions(status: String?) {
        _restrictionStatus.value = status
    }

    private val notification = FocusNotification(application)
    private val historyStore = FocusHistoryStore(application)
    private val details = FocusDetails(application)
    private val prefs = application.getSharedPreferences("arc_focus_timer", 0)
    private val _pendingDetails = MutableStateFlow(prefs.getLong("pendingDetails", 0L))
    val pendingDetails = _pendingDetails.asStateFlow()

    fun finishDetails(start: Long, title: String? = null, notes: String = "") {
        if (start == 0L || start != _pendingDetails.value) return
        if (title != null) details.save(start, title, notes)
        prefs.edit().remove("pendingDetails").apply()
        _pendingDetails.value = 0L
    }

    private val _state = MutableStateFlow(FocusState())
    val state = _state.asStateFlow()

    init {
        restore()
        if (_state.value.status == "RUNNING" && restrictionSettings.selected.isNotEmpty()) {
            reportRestrictions("Restrictions are off after ARC restarted. Pause and resume to retry.")
        }
        viewModelScope.launch { historyStore.importLegacy() }
        viewModelScope.launch {
            state.map { it.status }.distinctUntilChanged().collectLatest { status ->
                if (status == "RUNNING") {
                    while (_state.value.status == "RUNNING") {
                        updateRemaining()
                        delay(500)
                    }
                }
            }
        }
    }

    private fun bootCount(): Int = try {
        android.provider.Settings.Global.getInt(getApplication<Application>().contentResolver, android.provider.Settings.Global.BOOT_COUNT)
    } catch (_: Exception) { -1 }

    private fun restore() {
        val status = prefs.getString("status", "IDLE") ?: "IDLE"
        val remaining = prefs.getLong("remaining", 25 * 60_000L)
        val target = prefs.getLong("target", 25 * 60_000L)
        val recordedBoot = prefs.getInt("boot", -1)
        val currentBoot = bootCount()
        if (status == "RUNNING" && (recordedBoot < 0 || currentBoot < 0 || recordedBoot != currentBoot)) {
            _state.value = FocusState(targetMs = target, remainingMs = remaining, status = "INTERRUPTED")
            recordHistory("Interrupted", (target - remaining).coerceAtLeast(0L))
            save()
            return
        }
        _state.value = FocusState(target, remaining, status, prefs.getLong("deadline", 0L))
        updateRemaining()
        notification.update(_state.value)
    }

    fun refreshNotification() { notification.update(_state.value) }

    fun choose(minutes: Int) {
        if (minutes !in 1..720) return
        if (_state.value.status == "RUNNING" || _state.value.status == "PAUSED") return
        _state.value = FocusState(targetMs = minutes * 60_000L, remainingMs = minutes * 60_000L)
        save()
    }
    fun start() {
        if (_state.value.status == "RUNNING") return
        val app = getApplication<Application>()
        val selected = restrictionSettings.selected
        if (selected.isNotEmpty()) {
            val missing = restrictionSettings.missingPermissions()
            if (missing.isNotEmpty()) {
                reportRestrictions("Enable ${missing.joinToString()} before starting.")
                return
            }
            if (selected.none(restrictionSettings::canCover)) {
                reportRestrictions("No selected app is available. Update your restricted apps.")
                return
            }
        }
        reportRestrictions(if (selected.isEmpty()) null else "Starting app restrictions…")
        val wasPaused = _state.value.status == "PAUSED"
        val remaining = if (wasPaused) _state.value.remainingMs else _state.value.targetMs
        if (!wasPaused) {
            val start = System.currentTimeMillis()
            prefs.edit().putLong("historyStart", start).putBoolean("historyRecorded", false).commit()
        }
        _state.value = _state.value.copy(status = "RUNNING", remainingMs = remaining, deadlineMs = SystemClock.elapsedRealtime() + remaining)
        save()
        if (selected.isNotEmpty()) {
            try {
                val intent = Intent(app, FocusRestrictionService::class.java)
                    .putExtra(FocusRestrictionService.DEADLINE, _state.value.deadlineMs)
                if (app.startForegroundService(intent) == null) {
                    reportRestrictions("Restrictions could not start. The timer is still running.")
                }
            } catch (_: RuntimeException) {
                reportRestrictions("Restrictions could not start. Pause and resume to retry.")
            }
        }
    }
    fun pause() {
        updateRemaining()
        if (_state.value.status != "RUNNING") return
        _state.value = _state.value.copy(status = "PAUSED", deadlineMs = 0L)
        save()
    }
    fun stop() {
        updateRemaining()
        if (_state.value.status == "RUNNING" || _state.value.status == "PAUSED") {
            recordHistory("Ended early", (_state.value.targetMs - _state.value.remainingMs).coerceAtLeast(0L))
        }
        _state.value = _state.value.copy(status = "IDLE", remainingMs = _state.value.targetMs, deadlineMs = 0L)
        save()
    }
    internal fun updateRemaining() {
        val current = _state.value
        if (current.status != "RUNNING") return
        val remaining = (current.deadlineMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        _state.value = current.copy(remainingMs = remaining, status = if (remaining == 0L) "COMPLETED" else "RUNNING")
        if (remaining == 0L) {
            recordHistory("Completed", current.targetMs)
            save()
        }
    }
    private fun recordHistory(status: String, elapsedMs: Long) {
        val start = prefs.getLong("historyStart", 0L)
        if (start == 0L || prefs.getBoolean("historyRecorded", false)) return
        val history = try { org.json.JSONArray(prefs.getString("history", "[]")) } catch (_: org.json.JSONException) { org.json.JSONArray() }
        val row = org.json.JSONObject().put("start", start).put("end", System.currentTimeMillis())
            .put("duration", elapsedMs).put("target", _state.value.targetMs).put("status", status)
        val updated = org.json.JSONArray().put(row)
        for (i in 0 until minOf(history.length(), 199)) updated.put(history.getJSONObject(i))
        val promptForDetails = status == "Completed" || status == "Ended early"
        val editor = prefs.edit().putString("history", updated.toString()).putBoolean("historyRecorded", true)
        if (promptForDetails) editor.putLong("pendingDetails", start)
        editor.commit()
        if (promptForDetails) _pendingDetails.value = start
        viewModelScope.launch { historyStore.importLegacy() }
    }

    private fun save() {
        val s = _state.value
        prefs.edit().putString("status", s.status).putLong("remaining", s.remainingMs)
            .putLong("target", s.targetMs).putLong("deadline", s.deadlineMs).putInt("boot", bootCount()).apply()
        if (s.status != "RUNNING") reportRestrictions(null)
        notification.update(s)
    }
}

data class FocusState(val targetMs: Long = 25 * 60_000L, val remainingMs: Long = targetMs, val status: String = "IDLE", val deadlineMs: Long = 0L)
