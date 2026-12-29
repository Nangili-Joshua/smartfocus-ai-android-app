package com.smartfocus.ai.ui.settings

import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import com.smartfocus.ai.accessibility.DetectionLog
import com.smartfocus.ai.accessibility.Evidence
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.accessibility.ScreenCheck
import com.smartfocus.ai.accessibility.ScreenSnapshot
import com.smartfocus.ai.data.DataEraser
import com.smartfocus.ai.data.db.SmartFocusDatabase
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.settings.SettingsStore
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.InstalledApp
import java.time.Clock
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Uses the real screen, database and detection log together. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS", application = Application::class)
class SettingsViewModelTest {

    @get:Rule
    val rule = createComposeRule()

    private val youtube = "com.google.android.youtube"
    private val context = RuntimeEnvironment.getApplication()
    private val database = Room.inMemoryDatabaseBuilder(context, SmartFocusDatabase::class.java).build()
    private val store = SettingsStore(context)
    private val log = DetectionLog()
    private val viewModel = SettingsViewModel(
        repository = DetectionRepository(database.detectionDao()) { Clock.systemDefaultZone() },
        screenAccess = ScreenAccess(context),
        catalog = { if (it == youtube) InstalledApp(it, "YouTube", AppCategory.Uncategorised) else null },
        log = log,
        settingsStore = store,
        dataEraser = DataEraser(database, store),
        setDailyReview = {},
    )

    @After
    fun close() = database.close()

    /** The database answers on another thread, so its result must be passed to the main thread. */
    private fun waitFor(condition: () -> Boolean) = rule.waitUntil(10_000) {
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

    @Test
    fun choosingAnAppIsSavedAndNewResultsArrive() {
        rule.setContent { SettingsScreen(viewModel) }
        waitFor { viewModel.uiState.value != null }

        rule.onNodeWithText("YouTube").performScrollTo().performClick()
        waitFor { viewModel.uiState.value!!.apps.single().watched }
        rule.onNodeWithText("YouTube").assertIsOn()
        rule.onNodeWithText("Screen detection is off").assertExists()

        val check = ScreenCheck(1, ScreenSnapshot(youtube), DetectionKind.ShortVideos, Evidence.KnownScreen)
        log.add(check)
        waitFor { viewModel.uiState.value!!.checks.isNotEmpty() }
        assertEquals(listOf(check), viewModel.uiState.value!!.checks)
    }
}
