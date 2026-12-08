package com.arc.app.ui.focus

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arc.app.ui.theme.ArcTypography
import com.arc.app.ui.theme.ArcOutlinedHeading
import java.util.Locale

@Composable
fun FocusScreen(onHistory: () -> Unit, timer: FocusViewModel = viewModel()) {
    val state by timer.state.collectAsState()
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(NotificationManager::class.java) }
    var notificationStatus by remember { mutableStateOf("") }
    var showCustom by remember { mutableStateOf(false) }
    var customMinutes by remember { mutableStateOf("") }
    fun updateStatus() {
        val declared = try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions?.contains(Manifest.permission.POST_NOTIFICATIONS) == true
        } catch (_: PackageManager.NameNotFoundException) { false }
        val permissionGranted = Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val channel = manager.getNotificationChannel("focus_timer_silent_v1")
        notificationStatus = when {
            Build.VERSION.SDK_INT >= 33 && !declared -> "Notification permission missing from the installed app. Check the merged manifest and rebuild."
            !permissionGranted -> "Notifications are not allowed. Enable them in settings."
            !manager.areNotificationsEnabled() -> "ARC notifications are switched off in settings."
            channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE -> "The Focus timer notification channel is switched off."
            else -> "Focus notifications are allowed."
        }
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) { updateStatus(); timer.refreshNotification() }
        }
        owner.lifecycle.addObserver(observer)
        updateStatus()
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val requestNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { updateStatus(); timer.refreshNotification() }
    fun startFocus() {
        timer.start()
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val seconds = (state.remainingMs + 999L) / 1000L
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text("FOCUS / YOUR TIME", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        ArcOutlinedHeading("Make space to focus")
        Text("Choose a duration and settle into your next session.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(when (state.status) { "RUNNING" -> "FOCUS IN PROGRESS"; "PAUSED" -> "PAUSED"; "COMPLETED" -> "SESSION COMPLETE"; "INTERRUPTED" -> "SESSION INTERRUPTED"; else -> "READY WHEN YOU ARE" }, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60), style = ArcTypography.metric)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45, 60).forEach { minutes ->
                        FilterChip(selected = state.targetMs == minutes * 60_000L, onClick = { timer.choose(minutes) }, enabled = state.status != "RUNNING" && state.status != "PAUSED", label = { Text("$minutes") })
                    }
                }
                TextButton(onClick = { customMinutes = ""; showCustom = true }, enabled = state.status != "RUNNING" && state.status != "PAUSED") { Text("Set custom time") }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.status == "RUNNING") Button(onClick = timer::pause) { Text("Pause") }
                    else Button(onClick = { startFocus() }) { Text(if (state.status == "PAUSED") "Resume" else "Start focus") }
                    if (state.status == "RUNNING" || state.status == "PAUSED") OutlinedButton(onClick = timer::stop) { Text("End session") }
                }
            }
        }
        if (state.status == "INTERRUPTED") Text("The device restarted or timer state could not be restored. Start a new session when ready.", style = MaterialTheme.typography.bodyMedium)
        Text(notificationStatus, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            try { context.startActivity(intent) } catch (_: android.content.ActivityNotFoundException) {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + context.packageName)))
            }
        }) { Text("Notification settings") }
        TextButton(onClick = onHistory) { Text("Session history") }
    }
    if (showCustom) {
        val value = customMinutes.toIntOrNull()
        AlertDialog(
            onDismissRequest = { showCustom = false },
            title = { Text("Custom focus time") },
            text = {
                Column {
                    Text("Enter a duration from 1 to 720 minutes.")
                    OutlinedTextField(value = customMinutes, onValueChange = { input -> customMinutes = input.filter { it.isDigit() }.take(3) }, label = { Text("Minutes") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            },
            confirmButton = { TextButton(enabled = value != null && value in 1..720, onClick = { value?.let(timer::choose); showCustom = false }) { Text("Set time") } },
            dismissButton = { TextButton(onClick = { showCustom = false }) { Text("Cancel") } },
        )
    }
}
