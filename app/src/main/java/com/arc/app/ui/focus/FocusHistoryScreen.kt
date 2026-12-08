package com.arc.app.ui.focus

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
import org.json.JSONArray
import java.text.DateFormat
import java.util.Date

private data class HistoryEntry(val start: Long, val duration: Long, val target: Long, val status: String)

@Composable
fun FocusHistoryScreen() {
    val context = LocalContext.current
    val store = remember(context) { FocusHistoryStore(context) }
    val entries by remember(store) { store.observe() }.collectAsState(initial = emptyList())
    LaunchedEffect(store) { store.importLegacy() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { ArcOutlinedHeading("Focus history") }
        if (entries.isEmpty()) item { Text("Your completed and ended sessions will appear here.", style = MaterialTheme.typography.bodyMedium) }
        items(entries) { entry ->
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(entry.status, style = MaterialTheme.typography.titleMedium)
                    Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(entry.startTimeUtcMs)), style = MaterialTheme.typography.bodyMedium)
                    Text("${entry.totalDurationMs / 60_000} min focused · ${entry.targetDurationMs / 60_000} min target", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
