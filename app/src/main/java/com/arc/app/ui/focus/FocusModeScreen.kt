package com.arc.app.ui.focus

import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.arc.app.ArcApplication
import com.arc.app.ui.theme.ArcOutlinedHeading
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun FocusModeScreen(scheduled: Boolean) {
    val context = LocalContext.current
    val plans = (context.applicationContext as ArcApplication).focusPlans
    val state by plans.state.collectAsState()
    val restrictions = remember(context) { FocusRestrictions(context.applicationContext) }
    var selected by remember(restrictions) { mutableStateOf(restrictions.selected) }
    var missing by remember(restrictions) { mutableStateOf(restrictions.missingPermissions()) }
    var showApps by remember { mutableStateOf(false) }
    var showSchedule by remember { mutableStateOf(false) }
    var settingsError by remember { mutableStateOf(false) }
    val owner = LocalLifecycleOwner.current

    DisposableEffect(owner, restrictions) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                selected = restrictions.selected
                missing = restrictions.missingPermissions()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ArcOutlinedHeading(if (scheduled) "Scheduled blocking" else "Block now")
        Button(onClick = { showApps = true }) {
            Text(if (selected.isEmpty()) "Choose restricted apps" else "Restricted apps (${selected.size})")
        }
        if (missing.isNotEmpty()) Text(
            "Setup needed: ${missing.joinToString()}",
            color = MaterialTheme.colorScheme.error
        )
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (settingsError) Text("Open ARC notification permissions in Android Settings.", color = MaterialTheme.colorScheme.error)

        if (!scheduled) {
            Text("Manual restrictions", style = MaterialTheme.typography.titleMedium)
            Text(if (state.manual) "Selected apps are restricted until you stop manual blocking."
                else "Start blocking selected apps without a timer.")
            OutlinedButton(onClick = { plans.setManual(!state.manual) }) {
                Text(if (state.manual) "Stop manual blocking" else "Start manual blocking")
            }
        } else {
            Text("Weekly schedule", style = MaterialTheme.typography.titleMedium)
            Text(state.schedule.label(DateFormat.is24HourFormat(context)))
            Text(when {
                state.inWindow -> "Blocking during the current schedule"
                state.armed -> "Waiting for the next scheduled window"
                else -> "Schedule is off"
            }, style = MaterialTheme.typography.bodyMedium)
            Text(
                "ARC keeps a notification visible while the schedule is on. If Android stops ARC or the phone restarts, turn the schedule on again.",
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { plans.setArmed(!state.armed) }) {
                    Text(if (state.armed) "Turn schedule off" else "Turn schedule on")
                }
                TextButton(onClick = { showSchedule = true }) { Text("Edit schedule") }
            }
        }
    }

    if (showApps) RestrictedAppsDialog(
        restrictions, selected, missing,
        requestNotifications = {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = manager.getNotificationChannel(FocusRestrictions.CHANNEL)
            val intent = if (manager.areNotificationsEnabled() && channel != null) {
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_CHANNEL_ID, FocusRestrictions.CHANNEL)
            } else Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            try {
                context.startActivity(intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                settingsError = false
            } catch (_: ActivityNotFoundException) {
                settingsError = true
                showApps = false
            }
        },
        onSave = {
            restrictions.selected = it
            selected = it
            showApps = false
        },
        onDismiss = { showApps = false }
    )
    if (showSchedule) ScheduleEditor(
        state.schedule,
        onSave = { plans.saveSchedule(it); showSchedule = false },
        onDismiss = { showSchedule = false }
    )
}

@Composable
private fun ScheduleEditor(schedule: WeeklyFocusSchedule, onSave: (WeeklyFocusSchedule) -> Unit, onDismiss: () -> Unit) {
    var draft by remember(schedule) { mutableStateOf(schedule) }
    val context = LocalContext.current
    val use24Hour = DateFormat.is24HourFormat(context)
    fun pickTime(value: Int, onTime: (Int) -> Unit) {
        TimePickerDialog(context, { _, hour, minute -> onTime(hour * 60 + minute) },
            value / 60, value % 60, use24Hour).show()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit weekly schedule") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = { pickTime(draft.startMinute) { draft = draft.copy(startMinute = it) } }) {
                    Text("Starts at ${formatTime(draft.startMinute, use24Hour)}")
                }
                TextButton(onClick = { pickTime(draft.endMinute) { draft = draft.copy(endMinute = it) } }) {
                    Text("Ends at ${formatTime(draft.endMinute, use24Hour)}")
                }
                Text("Repeat on")
                DayOfWeek.entries.chunked(3).forEach { days ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        days.forEach { day ->
                            val checked = day in draft.days
                            FilterChip(
                                selected = checked,
                                onClick = { draft = draft.copy(days = if (checked) draft.days - day else draft.days + day) },
                                label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) }
                            )
                        }
                    }
                }
                if (!draft.isValid) Text("Choose at least one day and different start and end times.",
                    color = MaterialTheme.colorScheme.error)
                else if (draft.startMinute > draft.endMinute) Text("Ends the next day.")
            }
        },
        confirmButton = { TextButton(onClick = { onSave(draft) }, enabled = draft.isValid) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun WeeklyFocusSchedule.label(use24Hour: Boolean): String {
    val dayNames = if (days.size == 7) "Every day" else days.sorted().joinToString {
        it.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    }
    val end = if (startMinute > endMinute) " (next day)" else ""
    return "$dayNames · ${formatTime(startMinute, use24Hour)}–${formatTime(endMinute, use24Hour)}$end"
}

private fun formatTime(minutes: Int, use24Hour: Boolean): String =
    LocalTime.of(minutes / 60, minutes % 60).format(
        DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
    )
