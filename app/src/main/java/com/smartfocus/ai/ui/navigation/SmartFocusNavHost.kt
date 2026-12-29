package com.smartfocus.ai.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.smartfocus.ai.assistant.Place
import com.smartfocus.ai.ui.assistant.AssistantScreen
import com.smartfocus.ai.ui.dashboard.DashboardScreen
import com.smartfocus.ai.ui.focus.FocusScreen
import com.smartfocus.ai.ui.monitoring.MonitoringScreen
import com.smartfocus.ai.ui.reports.ReportsScreen
import com.smartfocus.ai.ui.settings.SettingsScreen

/** Connects each route to the screen it opens. */
@Composable
fun SmartFocusNavHost(
    navController: NavHostController,
    onReviewApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.Dashboard.route,
        modifier = modifier,
    ) {
        composable(TopLevelDestination.Dashboard.route) { DashboardScreen(onReviewApps, onOpenSettings) }
        composable(TopLevelDestination.Assistant.route) {
            AssistantScreen(
                onOpen = { place ->
                    when (place) {
                        Place.Focus -> onOpenFocus()
                        Place.Settings -> onOpenSettings()
                        Place.Apps -> onReviewApps()
                    }
                },
            )
        }
        composable(TopLevelDestination.Monitoring.route) { MonitoringScreen() }
        composable(TopLevelDestination.Focus.route) { FocusScreen(onOpenSettings) }
        composable(TopLevelDestination.Reports.route) { ReportsScreen() }
        composable(TopLevelDestination.Settings.route) { SettingsScreen() }
    }
}
