package com.smartfocus.ai.ui.assistant

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.smartfocus.ai.assistant.Place
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS", application = Application::class)
class AssistantScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val calls = mutableListOf<Any>()

    @Test
    fun asksTypedAndSuggestedQuestions() {
        rule.setContent { AssistantContent(emptyList(), { calls += it }, {}) }
        rule.onNodeWithText("How was my day?").performClick()
        rule.onNodeWithText("Your question").performTextInput("Screen time yesterday")
        rule.onNodeWithText("Ask").performClick()
        assertEquals(listOf("How was my day?", "Screen time yesterday"), calls)
    }

    @Test
    fun aTipLeadsToTheRightScreen() {
        val messages = listOf(Message("How can I improve?", fromYou = true), Message("Try a limit.", false, Place.Focus))
        rule.setContent { AssistantContent(messages, {}, { calls += it }) }
        rule.onNodeWithText("Open Focus").performClick()
        assertEquals(listOf(Place.Focus), calls)
    }
}
