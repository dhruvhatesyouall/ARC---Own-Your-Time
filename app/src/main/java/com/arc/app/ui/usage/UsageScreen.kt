package com.arc.app.ui.usage

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.ImageView
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.arc.app.data.usage.UsageResult
import com.arc.app.system.usage.AppUsage
import com.arc.app.ui.theme.ArcOutlinedHeading
import com.arc.app.ui.theme.ArcShapes
import com.arc.app.ui.theme.ArcTypography
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal fun duration(ms: Long): String {
    val minutes = (ms / 60_000).coerceAtLeast(0)
    return "${minutes / 60}h ${minutes % 60}m"
}

@Composable
fun UsageScreen(
    viewModel: UsageViewModel,
    onFocus: () -> Unit,
    onRestrictions: () -> Unit,
    updatePrompt: (@Composable () -> Unit)? = null
) {
    val state by viewModel.state.collectAsState()
    val history by viewModel.history.collectAsState()
    val trend by viewModel.trend.collectAsState()
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var settingsError by remember { mutableStateOf(false) }
    var showDateMenu by remember { mutableStateOf(false) }
    var showAllApps by remember(state.date) { mutableStateOf(false) }
    var showSummary by remember(state.date) { mutableStateOf(false) }
    DisposableEffect(owner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        owner.lifecycle.addObserver(observer)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) viewModel.refresh()
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val apps = when (val result = state.result) {
        is UsageResult.Current -> result.data.apps
        is UsageResult.Cached -> result.apps
        else -> emptyList()
    }
    val orderedApps = apps.sortedByDescending { it.durationMs }
    val visibleApps = if (showAllApps) orderedApps else orderedApps.take(5)
    val largestUsage = apps.maxOfOrNull { it.durationMs } ?: 0L
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 32.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("A R C  /  YOUR SPACE", modifier = Modifier.weight(1f).padding(top = 10.dp, end = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF453777), contentColor = Color.White) {
                        Row(Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "Open restriction modes", onClick = onRestrictions).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Restriction\nMode", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
                ArcOutlinedHeading("Your activity")
                Text("A little more clarity, every day.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (updatePrompt != null) item(key = "arc-update") { updatePrompt() }
        if (!state.hasAccess) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Usage Access", style = MaterialTheme.typography.titleMedium)
                        Text("Allow Arc to read app activity on this device to show your usage. Your usage data stays on this device.", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = {
                            try {
                                settingsError = false
                                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            } catch (_: ActivityNotFoundException) {
                                settingsError = true
                            }
                        }, shape = ArcShapes.button) { Text("Open Usage Access settings") }
                        if (settingsError) Text("Open device settings and find Usage Access for Arc.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Box {
                    OutlinedButton(onClick = { showDateMenu = true }, shape = ArcShapes.button) {
                        Text(dateLabel(state.date) + "  ▾")
                    }
                    DropdownMenu(expanded = showDateMenu, onDismissRequest = { showDateMenu = false }) {
                        val today = LocalDate.now()
                        (0L..6L).forEach { offset ->
                            val date = today.minusDays(offset)
                            DropdownMenuItem(text = { Text(dateLabel(date)) }, onClick = {
                                showDateMenu = false
                                viewModel.selectDate(date)
                            })
                        }
                    }
                }
                TextButton(onClick = viewModel::refresh, enabled = !state.loading) { Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp)); Text("  Refresh") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { viewModel.selectDate(state.date.minusDays(1)) }, enabled = !state.loading) { Text("Previous day") }
                TextButton(onClick = { viewModel.selectDate(state.date.plusDays(1)) }, enabled = !state.loading && state.date < LocalDate.now()) { Text("Next day") }
            }
        }
        item {
            UsageOverview(state)
        }
        item { UsageTrendChart(trend) }
        if (apps.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("App activity", style = MaterialTheme.typography.headlineSmall)
                    Text("Bar lengths compare apps for this day", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { showSummary = true }, shape = ArcShapes.button) { Text("View daily summary") }
                }
            }
            items(visibleApps, key = { it.packageName }) { app ->
                AppUsageRow(app = app, largestUsage = largestUsage, onClick = { viewModel.showAppHistory(app) })
            }
            if (orderedApps.size > 5) {
                item {
                    TextButton(onClick = { showAllApps = !showAllApps }) {
                        Text(if (showAllApps) "Show less" else "View more (${orderedApps.size - 5})")
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onFocus) { Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(20.dp)); Text("  Open focus") }
            }
        }
    }
    history?.let { AppHistoryDialog(it, onDismiss = viewModel::closeAppHistory) }
    if (showSummary) DailyUsageSummaryDialog(state.date, orderedApps, onDismiss = { showSummary = false })
}

private data class PieSlice(val name: String, val ms: Long, val color: Color)

@Composable
private fun DailyUsageSummaryDialog(date: LocalDate, apps: List<AppUsage>, onDismiss: () -> Unit) {
    val colours = listOf(Color(0xFF6848C8), Color(0xFFCB4D5B), Color(0xFFD67A20), Color(0xFF247E9A), Color(0xFF33865F), Color(0xFF9463A4), Color(0xFF8D6C3F), Color(0xFF6E778A))
    val positiveApps = apps.filter { it.durationMs > 0L }.sortedByDescending { it.durationMs }
    val slices = positiveApps.take(7).mapIndexed { index, app -> PieSlice(app.displayName, app.durationMs, colours[index]) }.toMutableList()
    val otherMs = positiveApps.drop(7).sumOf { it.durationMs }
    if (otherMs > 0L) slices.add(PieSlice("Other apps", otherMs, colours.last()))
    val sum = slices.sumOf { it.ms }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily app summary") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), style = MaterialTheme.typography.titleMedium)
                Text("Share of recorded app time · partial", style = MaterialTheme.typography.bodyMedium)
                if (sum > 0L) {
                    Canvas(Modifier.size(190.dp).align(Alignment.CenterHorizontally)) {
                        var start = -90f
                        slices.forEach { slice ->
                            val sweep = (slice.ms.toDouble() / sum.toDouble() * 360.0).toFloat()
                            drawArc(color = slice.color, startAngle = start, sweepAngle = sweep, useCenter = true)
                            start += sweep
                        }
                    }
                    slices.forEach { slice ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(12.dp).clip(RoundedCornerShape(50)).background(slice.color))
                            Text(slice.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(duration(slice.ms), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Text("Slices use the sum of recorded app times. Apps can overlap, so this may differ from the daily total.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else Text("No recorded app activity is available for this day.", style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun AppHistoryDialog(history: AppHistoryState, onDismiss: () -> Unit) {
    val maxDuration = history.days.mapNotNull { it.durationMs }.maxOrNull() ?: 0L
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(history.app.displayName, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Usage over 7 days", style = MaterialTheme.typography.titleMedium)
                Text("Observed activity may be incomplete. Bars compare these days.", style = MaterialTheme.typography.bodyMedium)
                if (history.loading) Text("Loading history…")
                if (!history.loading) {
                    val days = history.days.reversed()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                        days.forEach { day ->
                            val value = day.durationMs
                            val fraction = if (value != null && maxDuration > 0L) (value.toFloat() / maxDuration).coerceIn(0f, 1f) else 0f
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.height(120.dp), contentAlignment = Alignment.BottomCenter) {
                                    if (value != null) Box(Modifier.fillMaxWidth(0.62f).height((fraction * 120).dp).clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)).background(MaterialTheme.colorScheme.primary))
                                    else Text("—", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(day.date.format(DateTimeFormatter.ofPattern("EEE")), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                Text(if (value == null) "—" else duration(value), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                    }
                    Text("— means no matching record. All figures are partial.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
internal fun UsageTrendChart(days: List<TrendDay>) {
    val context = LocalContext.current
    val store = remember(context) { com.arc.app.ui.focus.FocusHistoryStore(context) }
    val sessions by remember(store) { store.observe() }.collectAsState(initial = emptyList())
    LaunchedEffect(store) { store.importLegacy() }
    // Attribute the recorded session duration to its start date.
    val focusByDay = remember(sessions) {
        sessions.groupBy { Instant.ofEpochMilli(it.startTimeUtcMs).atZone(ZoneId.systemDefault()).toLocalDate() }
            .mapValues { (_, rows) -> rows.sumOf { it.totalDurationMs.coerceAtLeast(0L) } }
    }
    val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.179f
    val screenColour = if (darkSurface) Color(0xFFFF9194) else Color(0xFFAE2738)
    val focusColour = if (darkSurface) Color(0xFF8FDCAC) else Color(0xFF116337)
    val activityMax = days.mapNotNull { it.observedMs }.maxOrNull()?.coerceAtLeast(60_000L) ?: 60_000L
    val focusMax = days.mapNotNull { focusByDay[it.date] }.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Activity & focus", style = MaterialTheme.typography.titleMedium)
            Text("Last 7 days · observed activity vs recorded sessions", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("● Activity", color = screenColour, style = MaterialTheme.typography.bodyMedium)
                Text("● Focus", color = focusColour, style = MaterialTheme.typography.bodyMedium)
            }
            if (days.isEmpty()) Text("Loading…", style = MaterialTheme.typography.bodyMedium)
            else {
                val grid = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Max ${duration(activityMax)}", color = screenColour, style = MaterialTheme.typography.bodySmall)
                    Text(if (days.any { focusByDay[it.date] != null }) "Max ${duration(focusMax)}" else "No focus records", color = focusColour, style = MaterialTheme.typography.bodySmall)
                }
                Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                    val top = 8.dp.toPx()
                    val bottom = size.height - 8.dp.toPx()
                    for (line in 0..3) {
                        val y = top + (bottom - top) * line / 3f
                        drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    fun drawSeries(values: List<Long?>, color: Color, scaleMax: Long) {
                        var previous: Offset? = null
                        values.forEachIndexed { index, value ->
                            if (value == null) { previous = null; return@forEachIndexed }
                            val x = if (values.size == 1) size.width / 2f else size.width * index / (values.size - 1)
                            val y = bottom - (value.toFloat() / scaleMax).coerceIn(0f, 1f) * (bottom - top)
                            val point = Offset(x, y)
                            previous?.let { drawLine(color, it, point, strokeWidth = 2.5.dp.toPx()) }
                            drawCircle(color, radius = 3.dp.toPx(), center = point)
                            previous = point
                        }
                    }
                    drawSeries(days.map { it.observedMs }, screenColour, activityMax)
                    drawSeries(days.map { focusByDay[it.date] }, focusColour, focusMax)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    days.forEach { Text(it.date.format(DateTimeFormatter.ofPattern("EEE")), style = MaterialTheme.typography.bodySmall) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("0h 0m", color = screenColour, style = MaterialTheme.typography.bodySmall)
                    Text("0h 0m", color = focusColour, style = MaterialTheme.typography.bodySmall)
                }
                Text("Each line has its own scale. Heights show trends, not a direct comparison of durations. Gaps mean no record.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Day", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Text("Activity", color = screenColour, style = MaterialTheme.typography.labelSmall)
                    Text("Focus", color = focusColour, style = MaterialTheme.typography.labelSmall)
                }
                days.forEach { day ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(day.date.format(DateTimeFormatter.ofPattern("EEE d")), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Text(day.observedMs?.let(::duration) ?: "—", color = screenColour, style = MaterialTheme.typography.bodySmall)
                        Text(focusByDay[day.date]?.let(::duration) ?: "—", color = focusColour, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Focus values are ended sessions grouped by start date.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun UsageOverview(state: UsageUiState) {
    Surface(shape = RoundedCornerShape(26.dp), color = Color(0xFF28245D), contentColor = Color.White) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF302B70), Color(0xFF1C2751), Color(0xFF17374A)))).padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Insights, contentDescription = null, tint = Color(0xFFC5BCFF), modifier = Modifier.size(20.dp))
                Text("OBSERVED ACTIVITY", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD9D4FF))
            }
            when {
                state.loading -> Text("Loading…", style = MaterialTheme.typography.headlineSmall)
                state.error -> Text("Couldn’t read usage. Try again.", style = MaterialTheme.typography.bodyLarge)
                state.result is UsageResult.Current -> {
                    val snapshot = state.result.data
                    Text(duration(snapshot.totalObservedMs), style = ArcTypography.metric, color = Color.White)
                    Text("Partial observation · updated ${time(snapshot.endUtcMs)}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD7DDF5))
                    Text("Android may omit activity events.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD7DDF5))
                }
                state.result is UsageResult.Cached -> {
                    val snapshot = state.result
                    if (snapshot.totalObservedMs != null) {
                        Text(duration(snapshot.totalObservedMs), style = ArcTypography.metric, color = Color.White)
                        Text("Saved observed activity · partial", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD7DDF5))
                        Text("Snapshot ends ${snapshotTime(snapshot.updatedAt)}; later activity may be missing.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD7DDF5))
                    } else {
                        Text("Saved app activity", style = MaterialTheme.typography.headlineSmall)
                        Text("A matching combined total is unavailable for this saved day.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD7DDF5))
                    }
                }
                state.result is UsageResult.PermissionRequired -> Text("Grant Usage Access to view available activity.", style = MaterialTheme.typography.bodyLarge)
                state.result is UsageResult.Unavailable -> Text("No usable activity records are available for this day.", style = MaterialTheme.typography.bodyLarge)
                else -> Text("Preparing activity…", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun AppUsageRow(app: AppUsage, largestUsage: Long, onClick: () -> Unit) {
    val fraction = if (largestUsage > 0L) (app.durationMs.toFloat() / largestUsage).coerceIn(0f, 1f) else 0f
    // Twelve equal one-hour bands: yellow through orange to red.
    val shades = listOf(
        Color(0xFFFFF0AC), Color(0xFFFFE89A), Color(0xFFFFDF8A), Color(0xFFFFD57F),
        Color(0xFFFFC975), Color(0xFFFFBC70), Color(0xFFFFAE6E), Color(0xFFFFA06E),
        Color(0xFFFF9270), Color(0xFFFF8572), Color(0xFFFF7975), Color(0xFFF97076),
    )
    val index = (app.durationMs.coerceAtLeast(0L) / 3_600_000L).coerceAtMost(11L).toInt()
    val ink = Color(0xFF301B19)
    val outline = if (MaterialTheme.colorScheme.background.luminance() > 0.4f) Color(0xFF785044) else Color(0xFFFFE2C8)
    Surface(shape = RoundedCornerShape(22.dp), color = shades[index], contentColor = ink, border = BorderStroke(1.dp, outline), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClickLabel = "View app usage history", onClick = onClick)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppIcon(packageName = app.packageName)
                Text(app.displayName, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, color = ink)
                Text(duration(app.durationMs), style = MaterialTheme.typography.bodyMedium, color = ink)
            }
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.17f))) {
                Box(Modifier.fillMaxWidth(fraction).height(6.dp).background(ink.copy(alpha = 0.75f)))
            }
        }
    }
}

@Composable
private fun AppIcon(packageName: String) {
    val context = LocalContext.current
    val icon = remember(context, packageName) {
        try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), modifier = Modifier.size(44.dp)) {
        if (icon != null) {
            AndroidView(
                factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                update = { it.setImageDrawable(icon) },
                modifier = Modifier.padding(4.dp),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

private fun dateLabel(date: LocalDate): String = when (date) {
    LocalDate.now() -> "Today"
    LocalDate.now().minusDays(1) -> "Yesterday"
    else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
}

private fun time(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))

private fun snapshotTime(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd MMM, HH:mm"))
