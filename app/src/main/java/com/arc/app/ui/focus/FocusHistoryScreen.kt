package com.arc.app.ui.focus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.arc.app.ui.theme.ArcOutlinedHeading
import java.text.DateFormat
import java.util.Date

@Composable
fun FocusHistoryScreen() {
    val context = LocalContext.current
    val store = remember(context) { FocusHistoryStore(context) }
    val details = remember(context) { FocusDetails(context) }
    val entries by remember(store) { store.observe() }.collectAsState(initial = emptyList())
    var editing by remember { mutableStateOf<Long?>(null) }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val revision by remember(details) { details.observeChanges() }.collectAsState(initial = 0)
    LaunchedEffect(store) { store.importLegacy() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { ArcOutlinedHeading("Focus history") }
        item { Text("Your sessions and notes are saved on this device.", style = MaterialTheme.typography.bodyMedium) }
        if (entries.isEmpty()) item { Text("Your completed and ended sessions will appear here.") }
        items(entries, key = { it.id }) { entry ->
            val itemTitle = remember(entry.startTimeUtcMs, revision) { details.title(entry.startTimeUtcMs) }
            val itemNotes = remember(entry.startTimeUtcMs, revision) { details.notes(entry.startTimeUtcMs) }
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().clickable {
                    editing = entry.startTimeUtcMs; title = itemTitle; notes = itemNotes
                }) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(itemTitle.ifBlank { "Untitled session" }, style = MaterialTheme.typography.titleMedium)
                    Text(entry.status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(entry.startTimeUtcMs)), style = MaterialTheme.typography.bodyMedium)
                    Text("${entry.totalDurationMs / 60_000} min focused · ${entry.targetDurationMs / 60_000} min target", style = MaterialTheme.typography.bodyMedium)
                    if (itemNotes.isNotBlank()) Text(itemNotes, style = MaterialTheme.typography.bodyMedium)
                    Text("Tap to edit details", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (editing != null) AlertDialog(
        onDismissRequest = { editing = null },
        title = { Text("Session details") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Title") }, singleLine = true)
            OutlinedTextField(value = notes, onValueChange = { notes = it.take(1000) }, label = { Text("Notes") }, minLines = 3)
        } },
        confirmButton = { TextButton(onClick = { editing?.let { details.save(it, title, notes) }; editing = null }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
    )
}
