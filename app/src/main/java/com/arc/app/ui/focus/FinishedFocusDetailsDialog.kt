package com.arc.app.ui.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun FinishedFocusDetailsDialog(timer: FocusViewModel) {
    val start by timer.pendingDetails.collectAsState()
    if (start == 0L) return
    var title by rememberSaveable(start) { mutableStateOf("") }
    var notes by rememberSaveable(start) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { timer.finishDetails(start) },
        title = { Text("Session details") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add a title or notes to this session in Focus history.")
                OutlinedTextField(
                    value = title, onValueChange = { title = it.take(80) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Title or tag") }, singleLine = true
                )
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it.take(1000) },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Notes") }, minLines = 3
                )
            }
        },
        confirmButton = { TextButton(onClick = { timer.finishDetails(start, title, notes) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { timer.finishDetails(start) }) { Text("Skip") } }
    )
}
