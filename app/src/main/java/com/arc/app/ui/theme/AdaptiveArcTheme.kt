package com.arc.app.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.arc.app.data.usage.UsageRepository
import com.arc.app.data.usage.UsageResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.ZoneId

internal class ArcAppearance(initialDark: Boolean, private val save: (Boolean) -> Unit) {
    var dark by mutableStateOf(initialDark)
        private set

    fun setDarkMode(value: Boolean) {
        dark = value
        save(value)
    }
}

internal val LocalArcAppearance = staticCompositionLocalOf { ArcAppearance(false) {} }

/** Present-day observation only; it never depends on the selected history date. */
@Composable
fun AdaptiveArcTheme(repository: UsageRepository, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val appearance = remember(context) {
        val prefs = context.getSharedPreferences("arc_appearance", 0)
        ArcAppearance(prefs.getBoolean("dark", false)) { prefs.edit().putBoolean("dark", it).apply() }
    }
    var usageMs by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(repository, appearance.dark) {
        if (appearance.dark) return@LaunchedEffect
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
    CompositionLocalProvider(LocalArcAppearance provides appearance) {
        AdaptiveUsageTheme(usageMs, content)
    }
}

/** A selected day's observation. Null means the total is unavailable, not zero. */
@Composable
fun AdaptiveUsageTheme(usageMs: Long?, content: @Composable () -> Unit) {
    if (LocalArcAppearance.current.dark) {
        ArcTheme(colorScheme = ArcDarkScheme.copy(
            background = Color(0xFF0D1018),
            surface = Color(0xFF191E2A),
            surfaceVariant = Color(0xFF282E3D),
            surfaceContainer = Color(0xFF1B202D),
            onBackground = Color(0xFFF5F6FB),
            onSurface = Color(0xFFF0F1F8),
            onSurfaceVariant = Color(0xFFC5CADE),
            primary = Color(0xFFC1B8FF),
            onPrimary = Color(0xFF25194C)
        ), content = content)
        return
    }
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
