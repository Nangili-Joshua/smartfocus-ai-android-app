package com.smartfocus.ai.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.smartfocus.ai.R

/** The six main sections of the app. */
enum class TopLevelDestination(
    val route: String,
    @StringRes val label: Int,
    @StringRes val title: Int,
    @DrawableRes val icon: Int,
) {
    Dashboard("dashboard", R.string.nav_dashboard, R.string.title_dashboard, R.drawable.ic_nav_dashboard),
    Assistant("assistant", R.string.nav_assistant, R.string.title_assistant, R.drawable.ic_nav_assistant),
    Monitoring("monitoring", R.string.nav_monitoring, R.string.title_monitoring, R.drawable.ic_nav_monitoring),
    Focus("focus", R.string.nav_focus, R.string.title_focus, R.drawable.ic_nav_focus),
    Reports("reports", R.string.nav_reports, R.string.title_reports, R.drawable.ic_nav_reports),
    Settings("settings", R.string.nav_settings, R.string.title_settings, R.drawable.ic_nav_settings),
    ;

    companion object {
        /** Five items is the most that fit a phone, so Settings opens from the top bar instead. */
        val bottomBarItems = entries - Settings
    }
}
