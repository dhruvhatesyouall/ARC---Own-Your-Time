package com.arc.app.ui.focus

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.arc.app.ArcApplication
import com.arc.app.R
import java.util.Locale

@Composable
fun FocusScreen(onHistory: () -> Unit) {
    val context = LocalContext.current
    val timer = (context.applicationContext as ArcApplication).focusTimer
    val state by timer.state.collectAsState()
    val restrictionStatus by timer.restrictionStatus.collectAsState()
    val restrictions = remember(context) { FocusRestrictions(context.applicationContext) }
    var selectedApps by remember(restrictions) { mutableStateOf(restrictions.selected) }
    var missingPermissions by remember(restrictions) { mutableStateOf(restrictions.missingPermissions()) }
    var showRestrictions by remember { mutableStateOf(false) }
    val appearance = remember(context) { context.getSharedPreferences("arc_focus_appearance", 0) }
    var theme by remember { mutableStateOf(appearance.getString("theme", "Aurora") ?: "Aurora") }
    var showThemes by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    var customMinutes by remember { mutableStateOf("") }
    var notificationAllowed by remember { mutableStateOf(false) }
    val manager = remember(context) { context.getSystemService(NotificationManager::class.java) }
    val owner = LocalLifecycleOwner.current
    fun refreshNotificationStatus() {
        selectedApps = restrictions.selected
        val permission = Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        missingPermissions = restrictions.missingPermissions()
        val channel = manager.getNotificationChannel("focus_timer_silent_v1")
        notificationAllowed = permission && manager.areNotificationsEnabled() && (channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE)
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) { refreshNotificationStatus(); timer.refreshNotification() }
        }
        owner.lifecycle.addObserver(observer)
        refreshNotificationStatus()
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val notificationRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshNotificationStatus(); timer.refreshNotification()
    }
    fun openRestrictionNotifications() {
        val channel = manager.getNotificationChannel(FocusRestrictions.CHANNEL)
        val intent = if (channel == null || !manager.areNotificationsEnabled()) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        } else {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_CHANNEL_ID, FocusRestrictions.CHANNEL)
        }
        context.startActivity(intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }
    fun startFocus() {
        refreshNotificationStatus()
        if (selectedApps.isNotEmpty() && missingPermissions.isNotEmpty()) {
            showRestrictions = true
            return
        }
        timer.start()
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    val active = state.status == "RUNNING" || state.status == "PAUSED"
    val seconds = (state.remainingMs + 999L) / 1000L
    val clock = if (seconds >= 3600L) String.format(Locale.getDefault(), "%d:%02d:%02d", seconds / 3600, seconds % 3600 / 60, seconds % 60)
        else String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60)
    val muted = Color(0xFFD0DCD8)
    Box(Modifier.fillMaxSize().background(Color(0xFF071313))) {
        if (theme == "Aurora") Image(painterResource(R.drawable.arc_focus_aurora), contentDescription = null,
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(focusBackgrounds[theme] ?: focusBackgrounds.getValue("Midnight"))
        ))
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.36f)))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("FOCUS / YOUR TIME", color = muted, style = MaterialTheme.typography.labelMedium, letterSpacing = 1.2.sp)
                IconButton(onClick = { showThemes = true }) { Icon(Icons.Default.Palette, contentDescription = "Choose focus background", tint = Color.White) }
            }
            Text("Make space to focus", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Box(Modifier.size(268.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.72f))
                .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(when (state.status) { "RUNNING" -> "FOCUS IN PROGRESS"; "PAUSED" -> "PAUSED"; "COMPLETED" -> "SESSION COMPLETE"; "INTERRUPTED" -> "SESSION INTERRUPTED"; else -> "READY WHEN YOU ARE" },
                        style = MaterialTheme.typography.labelSmall, color = muted)
                    Text(clock, color = Color.White, fontSize = if (clock.length > 5) 42.sp else 54.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(if (state.status == "RUNNING") "Stay with this moment" else "Your time, your intention", style = MaterialTheme.typography.bodySmall, color = muted)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                listOf(15, 25, 45, 60).forEach { minutes ->
                    FilterChip(selected = state.targetMs == minutes * 60_000L, onClick = { timer.choose(minutes) }, enabled = !active,
                        label = { Text("$minutes", color = if (state.targetMs == minutes * 60_000L) Color(0xFF09251B) else Color.White) },
                        modifier = Modifier.padding(horizontal = 3.dp),
                        colors = FilterChipDefaults.filterChipColors(containerColor = Color.Black.copy(alpha = 0.55f), selectedContainerColor = Color(0xFFC6F5D9)))
                }
            }
            TextButton(onClick = { customMinutes = ""; showCustom = true }, enabled = !active) { Text("Set custom time", color = if (active) muted.copy(alpha = 0.5f) else Color.White) }
            Button(
                onClick = { showRestrictions = true },
                enabled = state.status != "RUNNING",
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF24664F),
                    contentColor = Color(0xFFE6F9ED),
                    disabledContainerColor = Color(0xFF243D35),
                    disabledContentColor = muted
                )
            ) {
                Text(if (selectedApps.isEmpty()) "Choose restricted apps" else "Restricted apps (${selectedApps.size})")
            }
            val restrictionMessage = restrictionStatus ?: when {
                selectedApps.isEmpty() -> null
                state.status == "PAUSED" -> "App restrictions paused"
                missingPermissions.isNotEmpty() -> "Needed for restrictions: ${missingPermissions.joinToString()}"
                else -> "App restrictions ready"
            }
            restrictionMessage?.let {
                Text(it, color = muted, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
            }
            if (state.status == "INTERRUPTED") Text("The device restarted or this session could not be restored.", color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { if (state.status == "RUNNING") timer.pause() else startFocus() }, modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(30.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE6F9ED), contentColor = Color(0xFF09251B))) {
                Text(when (state.status) { "RUNNING" -> "Pause"; "PAUSED" -> "Resume"; else -> "Start focus" }, fontWeight = FontWeight.SemiBold)
            }
            if (active) OutlinedButton(onClick = { timer.stop() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) { Text("End session", color = Color.White) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onHistory) { Icon(Icons.Default.History, null, tint = Color.White); Spacer(Modifier.width(6.dp)); Text("History", color = Color.White) }
            }
            Text(if (notificationAllowed) "Silent timer notification enabled" else "Timer notifications are off", color = muted, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                try { context.startActivity(intent) } catch (_: android.content.ActivityNotFoundException) {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + context.packageName)))
                }
            }) { Text("Notification settings", color = muted) }
        }
    }
    if (showRestrictions) {
        RestrictedAppsDialog(
            restrictions, selectedApps, missingPermissions, ::openRestrictionNotifications,
            onSave = {
                restrictions.selected = it
                selectedApps = it
                timer.reportRestrictions(null)
                showRestrictions = false
            },
            onDismiss = { showRestrictions = false }
        )
    }
    if (showThemes) AlertDialog(onDismissRequest = { showThemes = false }, title = { Text("Focus background") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(listOf("Aurora") + focusBackgrounds.keys) { option ->
                    TextButton(
                        onClick = { theme = option; appearance.edit().putString("theme", option).apply(); showThemes = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val palette = focusBackgrounds[option] ?: listOf(Color(0xFF087C71), Color(0xFF413461))
                        Box(Modifier.size(26.dp).clip(CircleShape).background(Brush.linearGradient(palette)))
                        Spacer(Modifier.width(10.dp))
                        Text(if (theme == option) "$option ✓" else option, Modifier.weight(1f))
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { showThemes = false }) { Text("Close") } })
    if (showCustom) {
        val value = customMinutes.toIntOrNull()
        AlertDialog(onDismissRequest = { showCustom = false }, title = { Text("Custom focus time") },
            text = { Column { Text("Enter a duration from 1 to 720 minutes.")
                OutlinedTextField(value = customMinutes, onValueChange = { customMinutes = it.filter(Char::isDigit).take(3) }, label = { Text("Minutes") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) } },
            confirmButton = { TextButton(enabled = value != null && value in 1..720, onClick = { value?.let(timer::choose); showCustom = false }) { Text("Set time") } },
            dismissButton = { TextButton(onClick = { showCustom = false }) { Text("Cancel") } })
    }
}

private val focusBackgrounds = linkedMapOf(
    "Midnight" to listOf(Color(0xFF102639), Color(0xFF080F1A), Color(0xFF1B3041)),
    "Violet" to listOf(Color(0xFF201638), Color(0xFF080912), Color(0xFF332146)),
    "Evergreen" to listOf(Color(0xFF1A473A), Color(0xFF081A17), Color(0xFF19382D)),
    "Ember" to listOf(Color(0xFF572B2C), Color(0xFF1F0F1B), Color(0xFF3B2325)),
    "Deep Ocean" to listOf(Color(0xFF164564), Color(0xFF071822), Color(0xFF124653)),
    "Dusk Rose" to listOf(Color(0xFF502E50), Color(0xFF201528), Color(0xFF462B3D)),
    "Monochrome" to listOf(Color(0xFF303845), Color(0xFF0B0E13), Color(0xFF252B34)),
    "Desert Night" to listOf(Color(0xFF594334), Color(0xFF211B20), Color(0xFF44343B))
)