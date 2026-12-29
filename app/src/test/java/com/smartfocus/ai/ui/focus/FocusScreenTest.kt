package com.smartfocus.ai.ui.focus

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.smartfocus.ai.data.focus.FocusPlan
import com.smartfocus.ai.data.focus.Schedule
import com.smartfocus.ai.data.settings.AppSettings
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-h900dp", application = Application::class)
class FocusScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val calls = mutableListOf<Any?>()
    private val actions = FocusActions(
        start = { focus, pause, rounds -> calls += Triple(focus, pause, rounds) },
        end = { calls += "end" },
        saveSchedule = { calls += it },
        setLimit = { app, minutes -> calls += app to minutes },
    )

    private fun show(plan: FocusPlan? = null, now: Long = 0) = rule.setContent {
        val apps = listOf(LimitedApp("tube", "Tube", null))
        FocusContent(FocusUiState(plan, emptyList(), apps, AppSettings(), canBlock = true), now, actions)
    }

    @Test
    fun startsTheChosenSession() {
        show()
        rule.onNodeWithText("45m").performClick()
        rule.onNodeWithText("2").performClick()
        rule.onNodeWithText("10m").performClick()
        rule.onNodeWithText("Start focusing").performScrollTo().performClick()
        assertEquals(listOf(Triple(45, 10, 2)), calls)
    }

    @Test
    fun aRunningSessionShowsTheTimeLeftAndAsksBeforeEnding() {
        show(FocusPlan(0, 25, 5, 2), now = 65_000)
        rule.onNodeWithText("23:55").assertExists()
        rule.onNodeWithText("Round 1 of 2").assertExists()
        rule.onNodeWithText("End session").performClick()
        assertEquals(emptyList<Any?>(), calls)
        rule.onNodeWithText("Keep going").performClick()
        assertEquals(emptyList<Any?>(), calls)
    }

    @Test
    fun addsAWeeklyTime() {
        show()
        rule.onNodeWithText("Add a focus time").performScrollTo().performClick()
        rule.onNodeWithText("Save").performClick()
        val weekdays = DayOfWeek.entries.take(5).toSet()
        assertEquals(listOf(Schedule(0, weekdays, 17 * 60, 19 * 60, enabled = true)), calls)
    }

    @Test
    fun setsADailyLimit() {
        show()
        rule.onNodeWithText("Tube").performScrollTo().performClick()
        rule.onNodeWithText("30m").performClick()
        assertEquals(listOf("tube" to 30), calls)
    }
}
