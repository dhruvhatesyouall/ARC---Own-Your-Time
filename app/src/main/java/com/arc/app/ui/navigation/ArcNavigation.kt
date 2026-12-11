package com.arc.app.ui.navigation

import androidx.lifecycle.viewmodel.compose.viewModel
import com.arc.app.data.usage.UsageRepository
import com.arc.app.data.usage.UsageResult
import com.arc.app.ui.theme.AdaptiveUsageTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.arc.app.ArcApplication
import com.arc.app.ui.focus.FinishedFocusDetailsDialog
import com.arc.app.ui.focus.DailyLimitsScreen
import com.arc.app.ui.focus.FocusModeScreen
import com.arc.app.ui.focus.FocusScreen
import com.arc.app.update.LaunchUpdateCheck
import com.arc.app.ui.focus.FocusHistoryScreen
import com.arc.app.ui.usage.StatisticsScreen
import com.arc.app.ui.usage.UsageScreen
import com.arc.app.ui.usage.UsageViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import com.arc.app.ui.theme.ArcOutlinedHeading
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private data class Destination(val route: String, val title: String)

private val mainDestinations = listOf(
    Destination("dashboard", "Home"),
    Destination("focus", "Focus"),
    Destination("statistics", "Statistics"),
    Destination("settings", "Settings"),
)

/** Navigation and placeholder screens. Data and feature actions arrive in later milestones. */
@Composable
fun ArcNavigation(usageRepository: UsageRepository) {
    val app = LocalContext.current.applicationContext as ArcApplication
    val focusTimer = app.focusTimer
    val updateCheck: LaunchUpdateCheck = viewModel()
    LaunchedEffect(updateCheck) { updateCheck.start() }
    val usageViewModel: UsageViewModel = viewModel(factory = UsageViewModel.Factory(usageRepository))
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        topBar = {
            if (currentRoute != null && mainDestinations.none { it.route == currentRoute }) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant) {
                            Row(modifier = Modifier.clickable(onClickLabel = "Go back") { if (!navController.popBackStack()) navController.navigate("dashboard") }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(20.dp))
                                Text("Back", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar {
                mainDestinations.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            val icon = when (destination.route) {
                                "dashboard" -> Icons.Filled.Home
                                "focus" -> Icons.Filled.CenterFocusStrong
                                "statistics" -> Icons.Filled.BarChart
                                else -> Icons.Filled.Settings
                            }
                            Icon(icon, contentDescription = null)
                        },
                        label = { Text(destination.title) },
                        alwaysShowLabel = true,
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(padding),
        ) {
            composable("dashboard") {
                val selected by usageViewModel.state.collectAsState()
                val update by updateCheck.available.collectAsState()
                val selectedTotal = if (selected.loading || selected.error) null else when (val result = selected.result) {
                    is UsageResult.Current -> result.data.totalObservedMs
                    is UsageResult.Cached -> result.totalObservedMs
                    else -> null
                }
                AdaptiveUsageTheme(selectedTotal) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                      Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        UsageScreen(
                            viewModel = usageViewModel,
                            onFocus = { navController.navigate("focus") },
                            onRestrictions = { navController.navigate("restrictions") },
                            updatePrompt = update?.let { release ->
                                { HomeUpdatePrompt(release, onLater = updateCheck::dismiss) }
                            },
                        )
                      }
                    }
                }
            }
            composable("focus") {
                FocusScreen(onHistory = { navController.navigate("focus_history") })
            }
            composable("focus_history") {
                FocusHistoryScreen()
            }
            composable("statistics") {
                val statsViewModel: UsageViewModel = viewModel(factory = UsageViewModel.Factory(usageRepository))
                StatisticsScreen(statsViewModel, openHistory = { navController.navigate("focus_history") })
            }
            composable("settings") {
                ArcSettingsScreen(
                    onRestrictions = { navController.navigate("restrictions") },
                    onPermissions = { navController.navigate("permissions") }
                )
            }
            composable("restrictions") {
                ScreenShell("Restriction modes", "Choose how Arc supports your screen-time goals.") {
                    ScreenLink("Gentle Mode", { navController.navigate("gentle") })
                    ScreenLink("Focus Mode", { navController.navigate("focus_mode") })
                    ScreenLink("Extreme Mode", { navController.navigate("extreme") })
                }
            }
            composable("gentle") {
                com.arc.app.ui.gentle.GentleScreen()
            }
            composable("focus_mode") {
                ScreenShell("Focus Mode", "Choose how long ARC should restrict an app.") {
                    FocusModeLink("Block now", "Restrict selected apps until you stop.", "focus_manual", { navController.navigate(it) })
                    FocusModeLink("Scheduled blocking", "Restrict selected apps on the days and times you choose.", "focus_schedule", { navController.navigate(it) })
                    FocusModeLink("Daily app limits", "Restrict an app after it reaches its daily usage budget.", "focus_daily_limits", { navController.navigate(it) })
                }
            }
            composable("focus_manual") { FocusModeScreen(scheduled = false) }
            composable("focus_schedule") { FocusModeScreen(scheduled = true) }
            composable("focus_daily_limits") { DailyLimitsScreen(onPermissions = { navController.navigate("permissions") }) }
            composable("extreme") {
                ScreenShell("Extreme Mode", "Extreme Mode is planned for a future version.")
            }
            composable("permissions") {
                ArcPermissionScreen()
            }
        }
    }
    FinishedFocusDetailsDialog(focusTimer)
}

@Composable
private fun ScreenShell(
    title: String,
    description: String,
    content: @Composable () -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ArcOutlinedHeading(text = title)
        Text(text = description, style = MaterialTheme.typography.bodyLarge)
        content()
    }
}

@Composable
private fun ScreenLink(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label)
    }
}

@Composable
private fun FocusModeLink(title: String, description: String, route: String, navigate: (String) -> Unit) {
    OutlinedCard(onClick = { navigate(route) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}