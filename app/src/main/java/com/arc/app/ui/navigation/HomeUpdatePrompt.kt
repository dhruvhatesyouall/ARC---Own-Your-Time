package com.arc.app.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.arc.app.update.ArcRelease

@Composable
internal fun HomeUpdatePrompt(release: ArcRelease, onLater: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    var linkFailed by remember(release.url) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ARC ${release.version} is available", style = MaterialTheme.typography.titleMedium)
            Text(release.summary, style = MaterialTheme.typography.bodyMedium)
            if (linkFailed) Text("Couldn’t open GitHub on this device.", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    try {
                        uriHandler.openUri(release.url)
                        onLater()
                    } catch (_: IllegalArgumentException) {
                        linkFailed = true
                    }
                }) { Text("View update") }
                TextButton(onClick = onLater) { Text("Later") }
            }
        }
    }
}
