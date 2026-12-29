package com.smartfocus.ai.ui.settings

import android.app.Application
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.smartfocus.ai.accessibility.Evidence
import com.smartfocus.ai.accessibility.ScreenCheck
import com.smartfocus.ai.accessibility.ScreenSnapshot
import com.smartfocus.ai.data.detection.DetectionKind
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS", application = Application::class)
class SettingsScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val video = WatchableApp("video", "Video app", watched = false)
    private val deleted = mutableListOf<Boolean>()
    private val choices = mutableListOf<Pair<String, Boolean>>()

    private fun show(isOn: Boolean, app: WatchableApp, checks: List<ScreenCheck> = emptyList()) = rule.setContent {
        SettingsContent(
            state = SettingsUiState(isOn, listOf(app), checks),
            onSetWatched = { name, watched -> choices += name to watched },
            onChangeSettings = {},
            onDeleteData = { deleted += it },
        )
    }

    @Test
    fun noAppIsChosenForYouAndOneIsNeeded() {
        show(isOn = false, video)
        rule.onNodeWithText("Open accessibility settings").assertIsNotEnabled()
        rule.onNodeWithText("Video app").performScrollTo().assertIsOff().performClick()
        assertEquals(listOf("video" to true), choices)
    }

    @Test
    fun detectionCanBeTurnedOnOnceAnAppIsChosen() {
        show(isOn = false, video.copy(watched = true))
        rule.onNodeWithText("Open accessibility settings").assertIsEnabled()
        rule.onNodeWithText("Test it").assertDoesNotExist()
    }

    @Test
    fun deletingAsksFirst() {
        show(isOn = false, video)
        rule.onNodeWithText("Delete history").performScrollTo().performClick()
        assertEquals(emptyList<Boolean>(), deleted)
        rule.onNodeWithText("Delete").performClick()
        assertEquals(listOf(false), deleted)
    }

    @Test
    fun testResultsSayWhatWasRecognisedAndWhy() {
        val check = ScreenCheck(0, ScreenSnapshot("video"), DetectionKind.ShortVideos, Evidence.SwipePattern)
        show(isOn = true, video.copy(watched = true), listOf(check))
        rule.onNodeWithText("Short videos, recognised by your swipes").assertExists()
    }
}
