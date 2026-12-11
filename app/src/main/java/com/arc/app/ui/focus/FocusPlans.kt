package com.arc.app.ui.focus

import android.content.Context
import android.content.Intent
import com.arc.app.data.local.AppTimeLimitEntity
import dagger.hilt.android.EntryPointAccessors
import java.time.DayOfWeek
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class FocusPlanState(
    val schedule: WeeklyFocusSchedule,
    val manual: Boolean = false,
    val armed: Boolean = false,
    val inWindow: Boolean = false,
    val limitsEnabled: Boolean = false,
    val limits: Map<String, Long> = emptyMap(),
    val error: String? = null
) {
    val enabled get() = manual || armed || limitsEnabled
    val blocking get() = manual || (armed && inWindow)
}

internal class FocusPlans(private val context: Context) {
    private val prefs = context.getSharedPreferences("arc_focus_schedule", Context.MODE_PRIVATE)
    private val restrictions = FocusRestrictions(context)
    private val limitDao = EntryPointAccessors.fromApplication(context, FocusDatabaseEntryPoint::class.java)
        .database().appTimeLimitDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(FocusPlanState(loadSchedule()))
    val state = _state.asStateFlow()

    init {
        scope.launch {
            limitDao.observeAll().collect { rows ->
                val limits = rows.filter { it.enabled && it.dailyLimitMs > 0 }.associate { it.packageName to it.dailyLimitMs }
                val current = _state.value
                _state.value = current.copy(limits = limits, limitsEnabled = current.limitsEnabled && limits.isNotEmpty())
            }
        }
    }

    fun saveLimit(packageName: String, minutes: Int) {
        if (minutes !in 1..1439 || !restrictions.canCover(packageName)) return
        scope.launch {
            limitDao.upsert(AppTimeLimitEntity(packageName, minutes * 60_000L, true, System.currentTimeMillis()))
        }
    }

    fun removeLimit(packageName: String) {
        scope.launch { limitDao.delete(packageName) }
    }

    private fun loadSchedule(): WeeklyFocusSchedule {
        val mask = prefs.getInt("days", 127)
        return WeeklyFocusSchedule(
            prefs.getInt("start", 9 * 60),
            prefs.getInt("end", 17 * 60),
            DayOfWeek.entries.filter { mask and (1 shl it.ordinal) != 0 }.toSet()
        )
    }

    fun saveSchedule(schedule: WeeklyFocusSchedule) {
        if (!schedule.isValid) return
        val mask = schedule.days.fold(0) { value, day -> value or (1 shl day.ordinal) }
        prefs.edit().putInt("start", schedule.startMinute).putInt("end", schedule.endMinute)
            .putInt("days", mask).apply()
        _state.value = _state.value.copy(schedule = schedule, error = null)
    }

    fun setManual(enabled: Boolean) = change(_state.value.copy(manual = enabled))
    fun setArmed(enabled: Boolean) = change(_state.value.copy(armed = enabled, inWindow = false))
    fun setLimitsEnabled(enabled: Boolean) = change(_state.value.copy(limitsEnabled = enabled))

    private fun change(next: FocusPlanState) {
        val current = _state.value
        val turningOn = (!current.manual && next.manual) || (!current.armed && next.armed) ||
            (!current.limitsEnabled && next.limitsEnabled)
        if (!turningOn) {
            _state.value = next.copy(error = null)
            return
        }
        val missing = restrictions.missingPermissions()
        val error = when {
            ((!current.manual && next.manual) || (!current.armed && next.armed)) &&
                restrictions.selected.none(restrictions::canCover) -> "Choose at least one available restricted app."
            !current.limitsEnabled && next.limitsEnabled && next.limits.keys.none(restrictions::canCover) ->
                "Set a daily limit for at least one available app."
            missing.isNotEmpty() -> "Enable ${missing.joinToString()} in Restricted apps."
            next.armed && !next.schedule.isValid -> "Select days and choose different start and end times."
            else -> null
        }
        if (error != null) {
            _state.value = current.copy(error = error)
            return
        }
        _state.value = next.copy(error = null)
        if (current.enabled) return
        try {
            if (context.startForegroundService(
                    Intent(context, FocusRestrictionService::class.java).setAction(FocusRestrictionService.START_PLAN)
                ) != null) return
        } catch (_: RuntimeException) {
            // A foreground start can be rejected by Android.
        }
        _state.value = current.copy(error = "Focus restrictions could not start. Try again from Focus Mode.")
    }

    fun updateWindow(active: Boolean) {
        val current = _state.value
        _state.value = current.copy(inWindow = current.armed && active)
    }

    fun stopAll(error: String? = null) {
        _state.value = _state.value.copy(manual = false, armed = false, inWindow = false, limitsEnabled = false, error = error)
    }

    fun clearAppBlocking() {
        _state.value = _state.value.copy(manual = false, armed = false, inWindow = false)
    }
}
