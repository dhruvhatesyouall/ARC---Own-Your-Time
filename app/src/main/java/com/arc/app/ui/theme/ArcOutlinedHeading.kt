package com.arc.app.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics

/** Draw a subtle outline behind the regular, accessible filled heading. */
@Composable
fun ArcOutlinedHeading(text: String) {
    val fill = LocalContentColor.current
    val outline = if (fill.luminance() > 0.5f) Color.Black else Color.White
    Box {
        Text(text, color = outline.copy(alpha = 0.45f), style = MaterialTheme.typography.headlineLarge.copy(drawStyle = Stroke(width = 2f)), modifier = Modifier.clearAndSetSemantics { })
        Text(text, color = fill, style = MaterialTheme.typography.headlineLarge)
    }
}
