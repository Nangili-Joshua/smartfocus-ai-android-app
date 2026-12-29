package com.smartfocus.ai.ui.monitoring

import android.app.Application
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.AppSession
import com.smartfocus.ai.data.usage.AppUsage
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w400dp-h800dp", application = Application::class)
class MonitoringScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val today = LocalDate.of(2026, 1, 2)
    private val state = MonitoringUiState(
        hasAccess = true,
        days = listOf(today, today.minusDays(1)),
        selectedDate = today,
        apps = listOf(
            AppUsage("tube", "Tube", AppCategory.Uncategorised, 80.minutes, opens = 1),
            AppUsage("chat", "Chat", AppCategory.Communication, 20.minutes, opens = 30),
        ),
        sessions = listOf(AppSession("tube", "Tube", 0, 80.minutes.inWholeMilliseconds)),
    )
    private val changes = mutableListOf<Pair<String, AppCategory>>()

    private fun show(state: MonitoringUiState) = rule.setContent {
        MonitoringContent(state, onSelectDay = {}, onSetCategory = { app, category -> changes += app to category })
    }

    private fun top(text: String) = rule.onNodeWithText(text).getUnclippedBoundsInRoot().top

    @Test
    fun sortsByTimeOrByOpenings() {
        show(state)
        rule.onNodeWithText("opened 1 time", substring = true).assertExists()
        assertTrue(top("Tube") < top("Chat"))
        rule.onNodeWithText("Opens").performClick()
        assertTrue(top("Chat") < top("Tube"))
    }

    @Test
    fun tappingAnAppChangesItsCategory() {
        show(state)
        rule.onNodeWithText("Tube").performClick()
        rule.onNode(isSelectable() and hasText("Not categorised")).assertIsSelected()
        rule.onNode(isSelectable() and hasText("Educational")).performClick()
        assertEquals(listOf("tube" to AppCategory.Educational), changes)
        rule.onNodeWithText("Category for Tube").assertDoesNotExist()
    }

    @Test
    fun historyShowsOpeningsAndClosings() {
        show(state)
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("1h 20m").assertExists()
        rule.onNodeWithText("Chat").assertDoesNotExist()
        rule.onNodeWithText("Distractions").assertDoesNotExist()
    }

    @Test
    fun historyListsDistractions() {
        show(state.copy(detections = listOf(Detection("tube", DetectionKind.ShortVideos, 0, 12.minutes.inWholeMilliseconds, 40))))
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("Short videos · Tube").assertExists()
        rule.onNodeWithText("12m").assertExists()
    }

    @Test
    fun emptyDaySaysSo() {
        show(state.copy(apps = emptyList(), sessions = emptyList()))
        rule.onNodeWithText("No app use recorded for this day.").assertExists()
    }

    @Test
    fun withoutAccessThePermissionIsExplained() {
        show(state.copy(hasAccess = false, apps = emptyList(), sessions = emptyList()))
        rule.onNodeWithText("Allow Usage Access to begin").assertExists()
        rule.onNodeWithText("History").assertDoesNotExist()
    }
}
