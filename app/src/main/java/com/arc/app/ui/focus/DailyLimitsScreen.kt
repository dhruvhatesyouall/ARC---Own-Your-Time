package com.arc.app.ui.focus

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.arc.app.ArcApplication
import com.arc.app.ui.theme.ArcOutlinedHeading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun DailyLimitsScreen(onPermissions: () -> Unit) {
    val context = LocalContext.current
    val plans = (context.applicationContext as ArcApplication).focusPlans
    val state by plans.state.collectAsState()
    val restrictions = remember(context) { FocusRestrictions(context.applicationContext) }
    val owner = LocalLifecycleOwner.current
    var missing by remember { mutableStateOf(restrictions.missingPermissions()) }
    var apps by remember { mutableStateOf<List<RestrictionApp>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(restrictions) {
        apps = withContext(Dispatchers.IO) { restrictions.apps() }
        loaded = true
    }
    DisposableEffect(owner, restrictions) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) missing = restrictions.missingPermissions()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ArcOutlinedHeading("Daily app limits")
            Text("Set a daily usage budget for each app. ARC restricts it when the budget is reached. Usage resets at local midnight.")
        }
        if (missing.isNotEmpty()) item {
            Text("Setup needed: ${missing.joinToString()}", color = MaterialTheme.colorScheme.error)
            missing.forEach { permission ->
                TextButton(onClick = {
                    val notifications = context.getSystemService(NotificationManager::class.java)
                    val intent = when (permission) {
                        "Usage access" -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        "Display over other apps" -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                        else -> if (notifications.areNotificationsEnabled() && notifications.getNotificationChannel(FocusRestrictions.CHANNEL) != null) {
                            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_CHANNEL_ID, FocusRestrictions.CHANNEL)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        } else Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                    try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { onPermissions() }
                }) { Text("Open $permission settings") }
            }
        }
        item {
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { plans.setLimitsEnabled(!state.limitsEnabled) }) {
                Text(if (state.limitsEnabled) "Turn limits off" else "Turn limits on")
            }
            Text(if (state.limitsEnabled) "Monitoring today’s app usage" else "Limits are off",
                style = MaterialTheme.typography.bodyMedium)
        }
        items(state.limits.entries.sortedBy { apps.firstOrNull { app -> app.packageName == it.key }?.name ?: it.key },
            key = { it.key }) { (pkg, duration) ->
            val app = apps.firstOrNull { it.packageName == pkg }
            OutlinedCard(onClick = { editing = pkg }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(app?.name ?: pkg, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text("${duration / 60_000L} min / day")
                }
            }
        }
        item {
            OutlinedButton(onClick = { picking = true }, enabled = loaded) { Text("Add an app limit") }
            Text("ARC shows a notification while limits are on. Turn limits back on after restarting your phone.",
                style = MaterialTheme.typography.bodySmall)
        }
    }

    if (picking) AlertDialog(
        onDismissRequest = { picking = false },
        title = { Text("Choose an app") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                val available = apps.filter { it.packageName !in state.limits }
                if (available.isEmpty()) item { Text("No additional eligible apps.") }
                items(available, key = { it.packageName }) { app ->
                    TextButton(onClick = { editing = app.packageName; picking = false }, modifier = Modifier.fillMaxWidth()) {
                        Text(app.name, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } }
    )

    editing?.let { pkg ->
        var minutes by remember(pkg) { mutableStateOf(state.limits[pkg]?.div(60_000L)?.toString().orEmpty()) }
        val value = minutes.toIntOrNull()
        val eligible = apps.any { it.packageName == pkg }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(apps.firstOrNull { it.packageName == pkg }?.name ?: "App limit") },
            text = {
                Column {
                    OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(4) },
                        label = { Text("Minutes per day") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    if (state.limits.containsKey(pkg)) TextButton(onClick = { plans.removeLimit(pkg); editing = null }) {
                        Text("Remove limit")
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = eligible && value != null && value in 1..1439,
                    onClick = { value?.let { plans.saveLimit(pkg, it) }; editing = null }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}
