package com.arc.app.ui.theme


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun ArcPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(onClick = onClick, modifier = modifier, enabled = enabled, shape = ArcShapes.button) {
        Text(text = label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun ArcSectionLabel(text: String, modifier: Modifier = Modifier) {

    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,

    )
}

@Composable
fun ArcMetricCard(
    label: String,
    value: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(ArcSpacing.large),
            verticalArrangement = Arrangement.spacedBy(ArcSpacing.small),
        ) {
            ArcSectionLabel(label)
            Text(text = value, style = ArcTypography.metric, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview(name = "Arc components — dark", showBackground = true)
@Composable
private fun ArcComponentsDarkPreview() {
    ArcTheme {
        ArcComponentsPreviewContent()
    }
}

@Preview(name = "Arc components — light", showBackground = true)
@Composable
private fun ArcComponentsLightPreview() {
    ArcTheme(darkTheme = false) {
        ArcComponentsPreviewContent()
    }
}

@Composable
private fun ArcComponentsPreviewContent() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.padding(ArcSpacing.large),
            verticalArrangement = Arrangement.spacedBy(ArcSpacing.medium),
        ) {
            ArcMetricCard(label = "TODAY", value = "2h 18m", description = "Sample screen time", modifier = Modifier.fillMaxWidth())
            ArcPrimaryButton(label = "Start focus", onClick = {}, modifier = Modifier.fillMaxWidth())
            ArcPrimaryButton(label = "Unavailable", onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth())
        }
    }
}
