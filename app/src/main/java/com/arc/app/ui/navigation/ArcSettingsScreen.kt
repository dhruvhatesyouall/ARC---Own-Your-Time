package com.arc.app.ui.navigation

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.arc.app.system.usage.AndroidUsageSource
import com.arc.app.ui.focus.FocusRestrictions
import com.arc.app.ui.gentle.GentleAccessibilityService
import com.arc.app.ui.theme.ArcOutlinedHeading
import com.arc.app.ui.theme.LocalArcAppearance
import com.arc.app.update.ArcReleases

private const val PROFILE_URL = "https://github.com/dhruvhatesyouall"

@Composable
internal fun ArcSettingsScreen(onRestrictions: () -> Unit, onPermissions: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val appearance = LocalArcAppearance.current
    val context = LocalContext.current
    val version = remember(context) {
        @Suppress("DEPRECATION")
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        val base = installed.substringBefore('-').substringBefore('+')
        val additions = (2 - base.count { it == '.' }).coerceAtLeast(0)
        if (base.isEmpty()) "" else "v" + base + ".0".repeat(additions) + installed.removePrefix(base)
    }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                ArcOutlinedHeading("Settings")
                if (version.isNotEmpty()) Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) { Text(version, Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium) }
            }
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().toggleable(
                    value = appearance.dark, role = Role.Switch, onValueChange = appearance::setDarkMode
                )) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Dark mode", style = MaterialTheme.typography.titleMedium)
                        Text(if (appearance.dark) "Fixed dark background" else "Background follows screen time",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = appearance.dark, onCheckedChange = null)
                }
            }
            Text("Focus and permissions", style = MaterialTheme.typography.titleMedium)
            SettingsCard("Restriction modes", "Manage app blocking and daily limits", onRestrictions)
            OutlinedCard(onClick = onPermissions, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Permission information", style = MaterialTheme.typography.titleMedium)
                    PermissionRows(detailed = false)
                }
            }
            Text("About", style = MaterialTheme.typography.titleMedium)
            SettingsCard("Check for updates on GitHub", "Open the ARC repository") {
                uriHandler.openUri(ArcReleases.REPOSITORY_URL)
            }
        }
        Row(
            Modifier.align(Alignment.End).padding(end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Credits", style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = { uriHandler.openUri(PROFILE_URL) }) { Text("dhruvhatesyouall") }
        }
    }
}

@Composable
private fun SettingsCard(title: String, description: String, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ArcPermissionScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ArcOutlinedHeading("Permission information")
        PermissionRows(detailed = true)
    }
}

@Composable
private fun PermissionRows(detailed: Boolean) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var rows by remember(context) { mutableStateOf(readPermissions(context)) }
    DisposableEffect(owner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) rows = readPermissions(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    if (!detailed) {
        rows.take(3).forEach { row ->
            Text("${row.name} · ${row.status}", style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    rows.forEach { row ->
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(row.name, style = MaterialTheme.typography.titleSmall)
            Text(row.status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            Text(row.description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private data class PermissionRow(val name: String, val status: String, val description: String)

private fun readPermissions(context: Context): List<PermissionRow> {
    val notifications = context.getSystemService(NotificationManager::class.java)
    fun onOff(enabled: Boolean) = if (enabled) "On" else "Off"
    fun channelEnabled(id: String) = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannel(id)?.importance != NotificationManager.IMPORTANCE_NONE
    fun granted(permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    val gentle = context.getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any {
            val info = it.resolveInfo.serviceInfo
            info.packageName == context.packageName && info.name == GentleAccessibilityService::class.java.name
        }
    val foreground = granted("android.permission.FOREGROUND_SERVICE") &&
        (Build.VERSION.SDK_INT < 34 || granted("android.permission.FOREGROUND_SERVICE_SPECIAL_USE"))
    val promoted = if (Build.VERSION.SDK_INT < 36) "Unavailable on this Android version"
        else onOff(notifications.areNotificationsEnabled() && granted("android.permission.POST_PROMOTED_NOTIFICATIONS"))
    return listOf(
        PermissionRow("Usage Access", onOff(AndroidUsageSource(context).hasAccess()),
            "Reads app usage for the dashboard and identifies the foreground app during Focus."),
        PermissionRow("Display over other apps", onOff(Settings.canDrawOverlays(context)),
            "Lets ARC show its restriction popup during Focus."),
        PermissionRow("Focus notifications",
            "Timer: ${onOff(channelEnabled("focus_timer_silent_v1"))} · Restrictions: ${onOff(channelEnabled(FocusRestrictions.CHANNEL))}",
            "Shows the timer and lets you end a restricted session from the notification shade."),
        PermissionRow("Accessibility for Gentle reminders", onOff(gentle),
            "Optional access for Gentle reminders. Focus uses Usage Access instead."),
        PermissionRow("Installed app visibility", if (Build.VERSION.SDK_INT < 30) "Available" else onOff(granted("android.permission.QUERY_ALL_PACKAGES")),
            "Lets ARC display app names and icons in usage history and the app picker."),
        PermissionRow("Foreground service", if (foreground) "Available" else "Unavailable",
            "Allows Android to keep the user-started Focus restriction service running in the background."),
        PermissionRow("Promoted timer notifications", promoted,
            "Eligible Android versions may show the timer as a status-bar chip."),
        PermissionRow("Internet access", if (granted("android.permission.INTERNET")) "Available" else "Unavailable",
            "Checks the ARC GitHub repository for a newer public release.")
    )
}
