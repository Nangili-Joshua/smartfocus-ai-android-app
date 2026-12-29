package com.smartfocus.ai.ui.dashboard

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS", application = Application::class)
class DashboardScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val friday = LocalDate.of(2026, 1, 2)
    private val days = listOf(
        DayUsage(friday.minusDays(1), mapOf(AppCategory.Educational to 60.minutes, AppCategory.SocialMedia to 60.minutes)),
        DayUsage(friday, mapOf(AppCategory.Research to 90.minutes, AppCategory.Uncategorised to 45.minutes)),
    )
    private var reviewed = false

    private fun show(days: List<DayUsage>, hasAccess: Boolean) {
        var selected by mutableStateOf<LocalDate?>(null)
        rule.setContent {
            dashboardState(days, selected, hasAccess)?.let {
                DashboardContent(it, onSelectDay = { day -> selected = day }, onReviewApps = { reviewed = true })
            }
        }
    }

    @Test
    fun tappingADayShowsThatDay() {
        show(days, hasAccess = true)
        rule.onNodeWithContentDescription("Discipline score: 100 out of 100").assertExists()

        val thursday = rule.onNode(isSelectable() and hasContentDescription("Thursday, January 1", substring = true))
        thursday.performScrollTo().performClick()

        thursday.assertIsSelected()
        rule.onNodeWithText("Thursday, January 1").assertExists()
        rule.onNodeWithContentDescription("Discipline score: 50 out of 100").assertExists()
    }

    @Test
    fun uncategorisedTimeLeadsToAppReview() {
        show(days, hasAccess = true)
        rule.onNodeWithText("45m in apps that are not categorised", substring = true).assertExists()
        rule.onNodeWithText("Review apps").performScrollTo().performClick()
        assertTrue(reviewed)
    }

    @Test
    fun scoreExplanationOpensAndCloses() {
        show(days, hasAccess = true)
        rule.onNodeWithText("How it works").performScrollTo().performClick()
        rule.onNodeWithText("Up to 60 points", substring = true).assertExists()
        rule.onNodeWithText("Hide").performScrollTo().performClick()
        rule.onNodeWithText("Up to 60 points", substring = true).assertDoesNotExist()
    }

    @Test
    fun withoutAccessOrHistoryOnlyThePermissionIsExplained() {
        show(listOf(DayUsage(friday, emptyMap())), hasAccess = false)
        rule.onNodeWithText("Allow Usage Access to begin").assertExists()
        rule.onNodeWithText("Discipline score").assertDoesNotExist()
    }

    @Test
    fun earlierHistoryStaysVisibleWithoutAccess() {
        show(days, hasAccess = false)
        rule.onNodeWithText("Allow Usage Access to begin").assertExists()
        rule.onNodeWithText("Discipline score").assertExists()
    }
}
