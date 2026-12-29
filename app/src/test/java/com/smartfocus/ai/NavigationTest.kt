package com.smartfocus.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.smartfocus.ai.ui.navigation.TopLevelDestination
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Starts the real MainActivity on the computer (no phone needed) and taps through it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NavigationTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val expectedText = mapOf(
        TopLevelDestination.Dashboard to R.string.title_dashboard,
        TopLevelDestination.Assistant to R.string.assistant_intro,
        TopLevelDestination.Monitoring to R.string.title_monitoring,
        TopLevelDestination.Focus to R.string.title_focus,
        TopLevelDestination.Reports to R.string.report_period,
        TopLevelDestination.Settings to R.string.title_settings,
    )

    private fun tab(destination: TopLevelDestination) =
        rule.onNode(hasText(rule.activity.getString(destination.label)) and hasClickAction())

    private fun assertScreenShown(destination: TopLevelDestination) {
        rule.onNodeWithText(rule.activity.getString(expectedText.getValue(destination))).assertIsDisplayed()
    }

    private fun tapIcon(description: Int) {
        rule.onNodeWithContentDescription(rule.activity.getString(description)).performClick()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
    }

    @Test
    fun appOpensOnDashboard() {
        tab(TopLevelDestination.Dashboard).assertIsSelected()
        assertScreenShown(TopLevelDestination.Dashboard)
    }

    @Test
    fun everyTabOpensItsOwnScreen() {
        TopLevelDestination.bottomBarItems.reversed().forEach { destination ->
            tab(destination).performClick()
            tab(destination).assertIsSelected()
            assertScreenShown(destination)
        }
    }

    @Test
    fun backReturnsToDashboard() {
        tab(TopLevelDestination.Reports).performClick()
        tab(TopLevelDestination.Focus).performClick()
        pressBack()
        assertScreenShown(TopLevelDestination.Dashboard)
    }

    @Test
    fun settingsReturnsToTheSectionItWasOpenedFrom() {
        tab(TopLevelDestination.Reports).performClick()
        tapIcon(R.string.nav_settings)
        assertScreenShown(TopLevelDestination.Settings)
        tapIcon(R.string.nav_back)
        assertScreenShown(TopLevelDestination.Reports)
    }
}
