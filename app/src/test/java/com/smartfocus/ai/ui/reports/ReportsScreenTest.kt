package com.smartfocus.ai.ui.reports

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.smartfocus.ai.data.report.AppTotal
import com.smartfocus.ai.data.report.Period
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.report.Summary
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS", application = Application::class)
class ReportsScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val monday = LocalDate.of(2026, 1, 5)
    private val calls = mutableListOf<Any>()

    private fun week(unproductive: Int) = Summary(
        List(7) { DayUsage(monday.plusDays(it.toLong()), mapOf(AppCategory.SocialMedia to unproductive.minutes)) },
    )

    private fun show(report: Report) = rule.setContent {
        ReportsContent(ReportsUiState(report, hasAccess = true), { calls += it }, { calls += it })
    }

    private val report =
        Report(Period.Week, week(60), week(90), listOf(AppTotal("Insta", AppCategory.SocialMedia, 420.minutes, 9)), null, 0)

    @Test
    fun comparesWithTheWeekBefore() {
        show(report)
        rule.onNodeWithText("Unproductive", substring = true).assertExists()
        rule.onNodeWithText("10 more than before", substring = true).assertExists()
        rule.onNodeWithText("Insta").assertExists()
    }

    @Test
    fun periodAndExportAreChosenWithATap() {
        show(report)
        rule.onNodeWithText("30 days").performClick()
        rule.onNodeWithText("Save as PDF").performScrollTo().performClick()
        assertEquals(listOf(Period.Month, ExportFormat.Pdf), calls)
    }

    @Test
    fun everyDayCanBeReadAsText() {
        show(report)
        rule.onNodeWithText("11 Sun").assertDoesNotExist()
        rule.onNodeWithText("All days").performScrollTo().performClick()
        rule.onNodeWithText("11 Sun", substring = true).assertExists()
    }

    @Test
    fun withoutHistoryThereIsNothingToExport() {
        show(report.copy(current = Summary(listOf(DayUsage(monday, emptyMap())))))
        rule.onNodeWithText("No phone use was recorded in this period.").assertExists()
        rule.onNodeWithText("Save as PDF").assertDoesNotExist()
    }
}
