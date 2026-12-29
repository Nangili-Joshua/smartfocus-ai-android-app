package com.smartfocus.ai.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.navigation.SmartFocusNavHost
import com.smartfocus.ai.ui.navigation.TopLevelDestination
import com.smartfocus.ai.ui.theme.SmartFocusTheme

/** The app frame: title bar on top, current screen in the middle, navigation at the bottom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartFocusApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = TopLevelDestination.entries
        .find { it.route == backStackEntry?.destination?.route }
        ?: TopLevelDestination.Dashboard
    val inSettings = current == TopLevelDestination.Settings

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(current.title)) },
                navigationIcon = {
                    if (inSettings) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(painterResource(R.drawable.ic_back), stringResource(R.string.nav_back))
                        }
                    }
                },
                actions = {
                    if (!inSettings) {
                        IconButton(onClick = { navController.openSettings() }) {
                            Icon(
                                painterResource(TopLevelDestination.Settings.icon),
                                stringResource(TopLevelDestination.Settings.label),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!inSettings) {
                NavigationBar {
                    TopLevelDestination.bottomBarItems.forEach { destination ->
                        NavigationBarItem(
                            selected = destination == current,
                            onClick = { navController.openTab(destination) },
                            icon = {
                                // The label below already names the item for screen readers.
                                Icon(painterResource(destination.icon), contentDescription = null)
                            },
                            label = {
                                Text(
                                    text = stringResource(destination.label),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        SmartFocusNavHost(
            navController = navController,
            onReviewApps = { navController.openTab(TopLevelDestination.Monitoring) },
            onOpenSettings = { navController.openSettings() },
            onOpenFocus = { navController.openTab(TopLevelDestination.Focus) },
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}

/** Opens a bottom-bar section without stacking copies; Back always returns to the dashboard first. */
private fun NavHostController.openTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Opens Settings on top of the current section, so Back returns to where you were. */
private fun NavHostController.openSettings() {
    navigate(TopLevelDestination.Settings.route) { launchSingleTop = true }
}

@Preview
@Composable
private fun SmartFocusAppPreview() {
    SmartFocusTheme { SmartFocusApp() }
}
