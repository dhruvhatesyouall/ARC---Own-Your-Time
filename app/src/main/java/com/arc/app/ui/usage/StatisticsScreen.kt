package com.arc.app.ui.usage

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.arc.app.data.usage.UsageResult
import com.arc.app.ui.focus.FocusHistoryStore
import com.arc.app.ui.theme.ArcOutlinedHeading
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun StatisticsScreen(viewModel: UsageViewModel, openHistory: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val state by viewModel.state.collectAsState()
    val trend by viewModel.trend.collectAsState()
    val store = remember(context) { FocusHistoryStore(context) }
    val sessions by remember(store) { store.observe() }.collectAsState(initial = emptyList())
    var accessError by remember { mutableStateOf(false) }
    DisposableEffect(viewModel, owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.selectDate(LocalDate.now())
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(store) { store.importLegacy() }

    val zone = ZoneId.systemDefault()
    val today = state.date
    val weekStart = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
    val weekEnd = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val recent = sessions.filter { it.startTimeUtcMs in weekStart until weekEnd && it.status != "Interrupted" }
    val recorded = trend.mapNotNull { it.observedMs }
    val stats = state.result
    val total = when (stats) {
        is UsageResult.Current -> stats.data.totalObservedMs
        is UsageResult.Cached -> stats.totalObservedMs
        else -> null
    }
    val apps = when (stats) {
        is UsageResult.Current -> stats.data.apps
        is UsageResult.Cached -> stats.apps
        else -> emptyList()
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            ArcOutlinedHeading("Statistics")
            Text("Today and the last seven days", color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyMedium)
        }
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Screen time today", style = MaterialTheme.typography.titleMedium)
                    Text(total?.let(::duration) ?: "—", style = MaterialTheme.typography.headlineLarge)
                    val summary = when {
                        state.loading -> "Loading activity…"
                        state.error -> "Activity couldn’t be loaded."
                        recorded.isNotEmpty() -> "${duration(recorded.sum() / recorded.size)} daily average · ${recorded.size} of 7 days recorded"
                        else -> "No recent activity records."
                    }
                    Text(summary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!state.loading && !state.hasAccess) {
                        TextButton(onClick = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            } catch (_: ActivityNotFoundException) { accessError = true }
                        }) { Text("Enable Usage Access") }
                        if (accessError) Text("Find Usage Access in Android Settings.")
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Focus in the last 7 days", style = MaterialTheme.typography.titleMedium)
                    Text(duration(recent.sumOf { it.totalDurationMs.coerceAtLeast(0) }),
                        style = MaterialTheme.typography.headlineSmall)
                    Text("${recent.count { it.status.equals("Completed", ignoreCase = true) }} completed · ${recent.count { it.status.equals("Ended early", ignoreCase = true) }} ended early")
                    TextButton(onClick = openHistory) { Text("View Focus history") }
                }
            }
        }
        item { UsageTrendChart(trend) }
        if (apps.isNotEmpty()) item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Most used today", style = MaterialTheme.typography.titleMedium)
                    apps.sortedByDescending { it.durationMs }.take(3).forEach { app ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(app.displayName, Modifier.weight(1f))
                            Text(duration(app.durationMs), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
