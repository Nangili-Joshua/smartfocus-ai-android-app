package com.smartfocus.ai.blocking

import android.app.Application
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS", application = Application::class)
class InterruptionScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val choices = mutableListOf<Choice>()

    private fun show(type: InterruptionType) = rule.setContent {
        InterruptionScreen(Interruption("app", type, 120_000), "Video app", emergencyMinutes = 10) { choices += it }
    }

    @Test
    fun aWarningCanBeContinued() {
        show(InterruptionType.Warning)
        rule.onNodeWithText("You have spent 2m on distracting content in Video app.").assertExists()
        rule.onNodeWithText("5 more minutes").performClick()
        rule.onNodeWithText("Take me out").performClick()
        assertEquals(listOf(Choice.Continue, Choice.Leave), choices)
    }

    @Test
    fun aBlockHasOnlyTheEmergencyExitAfterAShortWait() {
        show(InterruptionType.Block)
        rule.onNodeWithText("5 more minutes").assertDoesNotExist()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("I need this now").performClick()
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Wait 10 s").assertIsNotEnabled()
        rule.mainClock.advanceTimeBy(11_000)
        rule.onNodeWithText("Pause interruptions for 10 minutes").assertIsEnabled().performClick()
        assertEquals(listOf(Choice.Emergency), choices)
    }
}
