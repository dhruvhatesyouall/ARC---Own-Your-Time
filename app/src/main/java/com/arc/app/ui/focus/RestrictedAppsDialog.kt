package com.arc.app.ui.focus

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun RestrictedAppsDialog(
    restrictions: FocusRestrictions,
    selected: Set<String>,
    missing: List<String>,
    requestNotifications: () -> Unit,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf(selected) }
    var apps by remember { mutableStateOf<List<RestrictionApp>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(restrictions) {
        try {
            apps = withContext(Dispatchers.IO) { restrictions.apps() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: RuntimeException) {
            error = "ARC could not load installed apps."
            apps = emptyList()
        }
    }
    fun openSettings(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            error = "Open this permission in your phone's Settings."
        } catch (_: SecurityException) {
            error = "Open this permission in your phone's Settings."
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restricted apps") },
        text = {
            LazyColumn(Modifier.heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Text("This list is shared by the Focus timer, manual restrictions, and the weekly schedule.")
                }
                item { Text(if ("Usage access" in missing) "Usage Access required" else "Usage Access is on") }
                if (missing.isNotEmpty()) {
                    item {
                        Text("Usage Access lets ARC detect the app on screen. Display over other apps lets ARC show the restriction popup. Notifications let you stop restrictions from the shade.")
                    }
                    if ("Usage access" in missing) item {
                        TextButton(onClick = { openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
                            Text("Open Usage Access settings")
                        }
                    }
                    if ("Display over other apps" in missing) item {
                        TextButton(onClick = {
                            openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                        }) { Text("Enable Display over other apps") }
                    }
                    if ("Restriction notifications" in missing) item {
                        TextButton(onClick = requestNotifications) { Text("Enable restriction notifications") }
                    }
                }
                error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
                if (selected.isNotEmpty()) item {
                    TextButton(onClick = { draft = emptySet() }) { Text("Clear selection") }
                }
                val loaded = apps
                if (loaded == null) item { Text("Loading installed apps…") }
                else if (loaded.isEmpty() && error == null) item { Text("No eligible apps found.") }
                items(loaded.orEmpty(), key = { it.packageName }) { app ->
                    val checked = app.packageName in draft
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp)
                            .toggleable(checked, role = Role.Checkbox, onValueChange = {
                                draft = if (it) draft + app.packageName else draft - app.packageName
                            }),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val size = (32 * context.resources.displayMetrics.density).toInt()
                        val bitmap = remember(app, size) { app.icon.toBitmap(size, size).asImageBitmap() }
                        Image(bitmap, null, Modifier.size(32.dp))
                        Text(app.name, Modifier.weight(1f))
                        Checkbox(checked, onCheckedChange = null)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = apps != null && (error == null || apps.orEmpty().isNotEmpty() || draft.isEmpty()), onClick = {
                val available = apps.orEmpty().map { it.packageName }.toSet()
                onSave(draft.intersect(available))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
