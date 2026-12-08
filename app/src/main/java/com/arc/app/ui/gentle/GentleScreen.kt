package com.arc.app.ui.gentle

import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.arc.app.ui.theme.ArcOutlinedHeading

private data class GentleApp(val packageName: String, val label: String)

@Composable
fun GentleScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("arc_gentle", 0) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var selected by remember { mutableStateOf(prefs.getStringSet("packages", emptySet())?.toSet() ?: emptySet()) }
    var serviceEnabled by remember { mutableStateOf(false) }
    var disclosure by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    fun checkService() {
        val manager = context.getSystemService(AccessibilityManager::class.java)
        val component = ComponentName(context, GentleAccessibilityService::class.java)
        serviceEnabled = manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == component.packageName && it.resolveInfo.serviceInfo.name == component.className }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) checkService() }
        lifecycleOwner.lifecycle.addObserver(observer)
        checkService()
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val apps = remember {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0).mapNotNull { info ->
            val name = info.activityInfo?.packageName ?: return@mapNotNull null
            if (name == context.packageName) null else GentleApp(name, info.loadLabel(pm).toString())
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { ArcOutlinedHeading("Gentle Mode") }
        item { Text("A moment to pause when you open an app you choose. You can always continue.", style = MaterialTheme.typography.bodyMedium) }
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Gentle reminders", style = MaterialTheme.typography.titleMedium)
                        Text(if (serviceEnabled) "Accessibility service connected" else "Accessibility service needs to be enabled", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it; prefs.edit().putBoolean("enabled", it).apply() })
                }
            }
        }
        item { OutlinedButton(onClick = { disclosure = true }) { Text(if (serviceEnabled) "Accessibility settings" else "Set up accessibility") } }
        item { Text("Choose apps", style = MaterialTheme.typography.titleMedium) }
        if (apps.isEmpty()) item { Text("No launchable apps found.") }
        items(apps, key = { it.packageName }) { app ->
            val checked = app.packageName in selected
            Row(Modifier.fillMaxWidth().clickable {
                selected = if (checked) selected - app.packageName else selected + app.packageName
                prefs.edit().putStringSet("packages", selected.toSet()).apply()
            }.padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(app.label, modifier = Modifier.weight(1f).padding(top = 14.dp))
                Checkbox(checked = checked, onCheckedChange = { value ->
                    selected = if (value) selected + app.packageName else selected - app.packageName
                    prefs.edit().putStringSet("packages", selected.toSet()).apply()
                })
            }
        }
    }
    if (disclosure) AlertDialog(
        onDismissRequest = { disclosure = false },
        title = { Text("Allow optional reminders") },
        text = { Text("To show a reminder, Arc uses Android's accessibility service to detect which app opens. Arc checks app names only and does not read the screen or your typed content. This happens on your device. You can turn it off here or in Android accessibility settings at any time.") },
        confirmButton = { TextButton(onClick = { disclosure = false; context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Open settings") } },
        dismissButton = { TextButton(onClick = { disclosure = false }) { Text("Not now") } },
    )
}
