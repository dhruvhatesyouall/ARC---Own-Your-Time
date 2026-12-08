package com.arc.app.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.arc.app.data.usage.UsageRepository
import com.arc.app.data.usage.UsageResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.ZoneId

/** Present-day observation only; it never depends on the selected history date. */
@Composable
fun AdaptiveArcTheme(repository: UsageRepository, content: @Composable () -> Unit) {
    var usageMs by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(repository) {
        while (isActive) {
            usageMs = try {
                if (!repository.hasAccess()) null else when (val result = repository.read(LocalDate.now(), ZoneId.systemDefault())) {
                    is UsageResult.Current -> result.data.totalObservedMs
                    is UsageResult.Cached -> result.totalObservedMs
                    else -> null
                }
            } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { null }
            delay(60_000)
        }
    }
    AdaptiveUsageTheme(usageMs, content)
}

/** A selected day's observation. Null means the total is unavailable, not zero. */
@Composable
fun AdaptiveUsageTheme(usageMs: Long?, content: @Composable () -> Unit) {
    // Temporary baseline: 0–12 hours. Missing data retains the existing dark theme.
    val target = usageMs?.let { (it.toFloat() / (12 * 60 * 60_000L)).coerceIn(0f, 1f) } ?: 1f
    val progress by animateFloatAsState(targetValue = target, animationSpec = tween(1000), label = "adaptive background")
    val background = lerp(Color(0xFFF3F4EE), Color(0xFF0B1020), progress)
    val dark = background.luminance() < 0.179f
    val surface = if (dark) Color(0xFF171E32) else Color.White
    val scheme = if (dark) ArcDarkScheme.copy(background = background, onBackground = Color.White, surface = surface)
                 else ArcLightScheme.copy(background = background, onBackground = Color.Black, surface = surface)
    ArcTheme(colorScheme = scheme, content = content)
}
