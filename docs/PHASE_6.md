# Phase 6: Warnings and blocking

SmartFocus now interrupts distracting content. It covers the app with its own screen. It does not close the other app, because Android does not allow that.

## 1. What was built

| Screen | When | Your choices |
|---|---|---|
| **Warning** | Content is distracting and you chose **Warn me** (standard) | Take me out · This is useful · 5 more minutes |
| **Block** | Content is distracting and you chose **Block it** | Take me out · I need this now |
| **Question** | SmartFocus is not sure | Take me out · This is useful · 5 more minutes |

### The rules

- Content judged as **learning** is never interrupted.
- Content SmartFocus is **not sure** about is never blocked, unless you choose **Treat as distracting**.
- **Waiting time** (grace period): 1 minute as standard, from none to 10 minutes. It starts again after a 10-minute break. If you come straight back, you are interrupted straight away.
- **This is useful** counts until you have been away from the content for a minute.
- **I need this now** is the emergency exit. After a 10-second wait it pauses all interruptions, for 10 minutes as standard. You can also start a pause in Settings.

### Limits you should know

- Home, Back, notifications and calls always work. Pressing Home removes the cover.
- Most video apps pause when the cover appears, because it asks Android for the sound. An app may ignore this.
- You can always turn detection off or uninstall SmartFocus. No app can or should prevent that.

## 2. Your data

Settings has a new card, **Your data**, that says what is stored and what never is. **Delete history** removes all records. **Delete history and settings** also removes your choices. Android keeps its own record of recent app use, so SmartFocus remembers when you deleted and does not copy older records again.

## 3. Run and test

1. Gear icon > **4. Interruptions**. Set **Wait before interrupting** to 30 s.
2. Watch Shorts for more than 30 seconds. The question or warning appears.
3. Tap **Take me out**: you are on the home screen. Open Shorts again: the screen comes back soon.
4. Choose **Block it** and **Treat as distracting**, and test **I need this now**.
5. Home shows **Distractions interrupted**.

## 4. Dependencies and permissions

There are no new libraries or permissions. The cover belongs to the accessibility service, so "Draw over other apps" is not needed.

## 5. Common errors

| Problem | Solution |
|---|---|
| Nothing appears | Check that detection is on, that **Test it** shows **Short videos**, and that no pause is running. |
| Interrupted while studying | Add your subject to **Always useful words**, or tap **This is useful**. |
| The video keeps playing under the cover | That app ignores Android's sound request. Tap **Take me out**. |
| The cover stays for a moment after leaving | The screen is checked every two seconds. |

## 6. New and changed files

Paths start from the `SmartFocusAI` folder. Also copy `app/schemas/` from the ZIP.

### `build.gradle.kts`

**Changed** · Folder: `app`

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    namespace = "com.smartfocus.ai"
    compileSdk {
        version = release(37) { minorApiLevel = 1 } // Android 17, SDK 37.1
    }

    defaultConfig {
        applicationId = "com.smartfocus.ai"
        minSdk = 26 // Android 8.0
        targetSdk = 36 // Android 16
        versionCode = 6
        versionName = "0.6.0"

        // The two kinds of phone processor, and x86_64 for the emulator.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }

    buildTypes {
        release {
            // Code shrinking is configured in Phase 10, together with signing.
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        // Lets Robolectric tests read the app's strings and icons.
        unitTests.isIncludeAndroidResources = true
    }
}

room {
    // Room saves a description of each database version here. Later versions need it so that
    // updating the app keeps your history.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.litert) // Runs the title classifier on the phone

    // The Compose BOM chooses matching versions for every Compose library below.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
```

### `MainActivity.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai`

```kotlin
package com.smartfocus.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.smartfocus.ai.ui.SmartFocusApp
import com.smartfocus.ai.ui.theme.SmartFocusTheme

/** The app's only activity. Every screen is a Compose function shown inside it. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartFocusTheme {
                SmartFocusApp()
            }
        }
    }

    // The accessibility service must know this, so that it never covers SmartFocus itself.
    override fun onStart() {
        super.onStart()
        (application as SmartFocusApplication).isOnScreen = true
    }

    override fun onStop() {
        (application as SmartFocusApplication).isOnScreen = false
        super.onStop()
    }
}
```

### `SmartFocusApplication.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai`

```kotlin
package com.smartfocus.ai

import android.app.Application
import androidx.work.Configuration
import com.smartfocus.ai.accessibility.DetectionLog
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.classifier.ContentClassifier
import com.smartfocus.ai.classifier.LiteRtTitleModel
import com.smartfocus.ai.data.DataEraser
import com.smartfocus.ai.data.blocking.InterruptionRepository
import com.smartfocus.ai.data.db.SmartFocusDatabase
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.settings.SettingsStore
import com.smartfocus.ai.data.usage.AndroidAppCatalog
import com.smartfocus.ai.data.usage.AndroidUsageEventSource
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import com.smartfocus.ai.work.UsageSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first

/** Created once when the app starts. Holds the objects that several screens share. */
class SmartFocusApplication : Application(), Configuration.Provider {
    val usageAccess by lazy { UsageAccess(this) }

    val appCatalog by lazy { AndroidAppCatalog(this) }
    val screenAccess by lazy { ScreenAccess(this) }
    val detectionLog = DetectionLog()
    val settingsStore by lazy { SettingsStore(this) }
    val contentClassifier by lazy { ContentClassifier(LiteRtTitleModel(this)) }

    /** True while SmartFocus itself is on screen, so that it never covers itself. */
    @Volatile var isOnScreen = false

    /** For short tasks that must finish even when the screen or service that began them closes. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database by lazy { SmartFocusDatabase.create(this) }

    val detectionRepository by lazy { DetectionRepository(database.detectionDao()) }

    val interruptionRepository by lazy { InterruptionRepository(database.interruptionDao()) }

    val dataEraser by lazy { DataEraser(database, settingsStore) }

    val usageRepository by lazy {
        UsageRepository(
            dao = database.usageDao(),
            detectionDao = database.detectionDao(),
            interruptionDao = database.interruptionDao(),
            historyStart = { settingsStore.settings.first().historyStart },
            eventSource = AndroidUsageEventSource(this),
            catalog = appCatalog,
            hasAccess = usageAccess::isGranted,
        )
    }

    /** Lets WorkManager start when it is first used, instead of before the app is ready. */
    override val workManagerConfiguration = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        UsageSyncWorker.schedule(this)
    }
}
```

### `SmartFocusAccessibilityService.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.blocking.Choice
import com.smartfocus.ai.blocking.Interruption
import com.smartfocus.ai.blocking.InterruptionOverlay
import com.smartfocus.ai.blocking.InterruptionPolicy
import com.smartfocus.ai.classifier.findTitle
import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.settings.AppSettings
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Looks at the screen of the apps you chose, and only those.
 *
 * Android is told to send events from the chosen apps only. While one of them is open, the screen
 * is checked every two seconds. The rest of the time this service does nothing.
 */
class SmartFocusAccessibilityService : AccessibilityService() {
    // One task at a time, away from the main thread, so the phone never has to wait for a check.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val app get() = application as SmartFocusApplication

    private val reader = ScreenReader()
    private val tracker = DetectionTracker()
    private var watchedApps = emptySet<String>()
    private var checking: Job? = null
    private val policy = InterruptionPolicy()
    private val overlay by lazy { InterruptionOverlay(this) }

    /** The interruption that covers the screen now. Only used by [scope]. */
    private var shown: Interruption? = null
    private var settings = AppSettings()
    private val contentTimer = ContentTimer { packageName, learning, entertainment ->
        app.detectionRepository.addContentTime(packageName, learning, entertainment)
    }

    override fun onServiceConnected() {
        scope.launch { app.settingsStore.settings.collect { settings = it } }
        scope.launch {
            app.detectionRepository.watchedApps().collect { apps ->
                watchedApps = apps
                listenOnlyTo(apps)
            }
        }
    }

    private fun listenOnlyTo(apps: Set<String>) {
        // Android treats an empty list as "every app", so SmartFocus itself is used in its place.
        serviceInfo = serviceInfo?.apply {
            packageNames = apps.ifEmpty { setOf(packageName) }.toTypedArray()
        } ?: return
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val source = event.packageName?.toString() ?: return
        val moved = event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED && event.isVertical()
        val time = System.currentTimeMillis()
        scope.launch {
            if (source !in watchedApps) return@launch
            if (moved) tracker.movement(source, time)
            if (checking?.isActive != true) checking = launch { checkWhileOpen() }
        }
    }

    /** Android 8 does not report the direction, so there every scroll counts as vertical. */
    private fun AccessibilityEvent.isVertical(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.P || abs(scrollDeltaY) > abs(scrollDeltaX)

    private suspend fun checkWhileOpen() {
        app.detectionRepository.markMonitoredToday()
        do {
            val watchedAppIsOpen = check(System.currentTimeMillis())
            delay(CHECK_INTERVAL)
        } while (watchedAppIsOpen || tracker.isTracking)
        contentTimer.save()
    }

    /** Checks the screen once. Returns false when none of the chosen apps is in front. */
    private suspend fun check(time: Long): Boolean {
        val screenIsOn = getSystemService(PowerManager::class.java).isInteractive
        val root = if (screenIsOn) rootInActiveWindow else null
        val frontApp = root?.packageName?.toString()
        shown?.let { return checkWhileCovered(it, frontApp, screenIsOn, time) }
        val openApp = frontApp?.takeIf { it in watchedApps }
        if (root == null || openApp == null) {
            save(tracker.observe(packageName = null, kind = null, time))
            return false
        }

        val texts = if (settings.judgeContent) mutableListOf<String>() else null
        val snapshot = reader.read(openApp, root, texts)
        val evidence = snapshot.shortVideoEvidence(tracker.recentSwipes(openApp, time))
        val kind = tracker.kindAt(openApp, time, isShortVideo = evidence != null)
        // Only something you are watching is judged, not the many titles in a feed.
        val title = texts?.takeIf { evidence != null || snapshot.videoPlayer }?.let(::findTitle)
        val verdict = title?.let {
            app.contentClassifier.judge(it, settings.usefulWordList, settings.distractingWordList)
        }
        contentTimer.add(openApp, verdict, time)
        app.detectionLog.add(ScreenCheck(time, snapshot, kind, evidence, title, verdict))
        save(tracker.observe(openApp, kind, time, verdict))
        policy.check(openApp, kind, verdict, time, settings)?.let { cover(it) }
        return true
    }

    private suspend fun cover(interruption: Interruption) {
        shown = interruption
        val label = app.appCatalog.find(interruption.packageName)?.label ?: interruption.packageName
        withContext(Dispatchers.Main) {
            overlay.show(interruption, label, settings.emergencyMinutes) { choice ->
                scope.launch {
                    if (choice == Choice.Leave) performGlobalAction(GLOBAL_ACTION_HOME)
                    finishInterruption(interruption, choice)
                }
            }
        }
    }

    /** Leaving with the phone's own Home or Back button also removes the cover. */
    private suspend fun checkWhileCovered(
        interruption: Interruption,
        frontApp: String?,
        screenIsOn: Boolean,
        time: Long,
    ): Boolean {
        save(tracker.observe(packageName = null, kind = null, time))
        // While you touch the cover, Android can report SmartFocus as the app in front.
        val coverIsTouched = frontApp == packageName && !app.isOnScreen
        val stillOpen = screenIsOn &&
            (frontApp == null || frontApp == interruption.packageName || coverIsTouched)
        if (!stillOpen) finishInterruption(interruption, Choice.Leave)
        return stillOpen
    }

    private suspend fun finishInterruption(interruption: Interruption, choice: Choice) {
        if (shown != interruption) return // Already finished, for example by tapping twice.
        shown = null
        policy.answered(interruption.packageName, choice, System.currentTimeMillis())
        if (choice == Choice.Emergency) {
            app.settingsStore.update {
                it.copy(pausedUntil = System.currentTimeMillis() + it.emergencyMinutes * 60_000L)
            }
        }
        withContext(Dispatchers.Main) { overlay.hide() }
        app.interruptionRepository.save(interruption, choice)
    }

    private suspend fun save(detection: Detection?) {
        if (detection != null) app.detectionRepository.save(detection)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        // Saved in the app's own scope, because this service's scope ends here.
        tracker.finish()?.let { last -> app.scope.launch { app.detectionRepository.save(last) } }
        scope.cancel()
        overlay.hide()
        super.onDestroy()
    }

    private companion object {
        const val CHECK_INTERVAL = 2_000L
    }
}
```

### `InterruptionOverlay.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/blocking`

```kotlin
package com.smartfocus.ai.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.smartfocus.ai.ui.theme.SmartFocusTheme

/**
 * Covers the app below with a SmartFocus screen. It does not close or change the other app.
 *
 * The window belongs to the accessibility service, so no extra "draw over other apps" permission
 * is needed. The phone's own Back, Home and notifications keep working. All functions must be
 * called on the main thread.
 */
class InterruptionOverlay(private val service: AccessibilityService) {
    private val windows = service.getSystemService(WindowManager::class.java)
    private val audio = service.getSystemService(AudioManager::class.java)
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null

    // Asking for the sound makes well-behaved apps pause their video.
    private val soundRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build())
        .setOnAudioFocusChangeListener {}
        .build()

    fun show(interruption: Interruption, appLabel: String, emergencyMinutes: Int, onChoice: (Choice) -> Unit) {
        hide()
        val newOwner = OverlayOwner()
        val newView = ComposeView(service).apply {
            setViewTreeLifecycleOwner(newOwner)
            setViewTreeSavedStateRegistryOwner(newOwner)
            setContent {
                SmartFocusTheme { InterruptionScreen(interruption, appLabel, emergencyMinutes, onChoice) }
            }
        }
        val layout = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.OPAQUE,
        )
        windows.addView(newView, layout)
        newOwner.start()
        view = newView
        owner = newOwner
        audio.requestAudioFocus(soundRequest)
    }

    fun hide() {
        val shown = view ?: return
        view = null
        windows.removeView(shown)
        owner?.stop()
        owner = null
        audio.abandonAudioFocusRequest(soundRequest)
    }
}

/** Compose needs these to run. An activity provides them by itself, but a service does not. */
private class OverlayOwner : SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

    init {
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.CREATED
    }

    fun start() {
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.DESTROYED
    }
}
```

### `InterruptionPolicy.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/blocking`

```kotlin
package com.smartfocus.ai.blocking

import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.data.settings.UnsureResponse

/** The three screens that can cover a distraction. */
enum class InterruptionType { Warning, Block, Question }

/** What you chose, or did, when you were interrupted. */
enum class Choice { Leave, Continue, Useful, Emergency }

/** Asks the service to cover the app. [distractedMillis] is how long the distraction has lasted. */
data class Interruption(val packageName: String, val type: InterruptionType, val distractedMillis: Long)

/** After "a few more minutes" you are left alone for this long. */
const val CONTINUE_MINUTES = 5

/** Time counts as uninterrupted when two checks are at most this far apart. */
private const val MAX_GAP = 5_000L

/** After a real break of this length, the grace period starts again. */
private const val BREAK = 10 * 60_000L

/** "This is useful" is valid until you have been away from the content for this long. */
private const val VISIT_ENDS_AFTER = 60_000L

/**
 * Decides when to interrupt you. It uses no Android code, so it can be tested on a computer.
 *
 * Content that is judged as learning is never interrupted. When the judgement is unsure, the app
 * asks you or stays quiet, and only blocks if you chose to treat unsure content as distracting.
 */
class InterruptionPolicy {
    private class AppState {
        var distracted = 0L
        var lastSeen = Long.MIN_VALUE / 2
        var quietUntil = 0L
        var isUseful = false
    }

    private val states = mutableMapOf<String, AppState>()

    fun check(
        packageName: String,
        kind: DetectionKind?,
        verdict: Verdict?,
        time: Long,
        settings: AppSettings,
    ): Interruption? {
        val type = interruptionFor(kind, verdict, settings) ?: return null
        val state = states.getOrPut(packageName) { AppState() }

        val away = time - state.lastSeen
        if (away > BREAK) state.distracted = 0
        if (away > VISIT_ENDS_AFTER) state.isUseful = false
        if (away in 0..MAX_GAP) state.distracted += away
        state.lastSeen = time

        val leftAlone = state.isUseful || time < state.quietUntil || time < settings.pausedUntil
        if (leftAlone || state.distracted < settings.graceSeconds * 1_000L) return null
        return Interruption(packageName, type, state.distracted)
    }

    fun answered(packageName: String, choice: Choice, time: Long) {
        val state = states[packageName] ?: return
        when (choice) {
            Choice.Continue -> state.quietUntil = time + CONTINUE_MINUTES * 60_000L
            Choice.Useful -> state.isUseful = true
            // Coming straight back is interrupted again. An emergency pauses every app in settings.
            Choice.Leave, Choice.Emergency -> Unit
        }
    }

    private fun interruptionFor(kind: DetectionKind?, verdict: Verdict?, settings: AppSettings): InterruptionType? {
        val distracting = when (settings.distractionResponse) {
            DistractionResponse.Nothing -> return null
            DistractionResponse.Warn -> InterruptionType.Warning
            DistractionResponse.Block -> InterruptionType.Block
        }
        return when {
            verdict == Verdict.Learning -> null
            verdict == Verdict.Entertainment -> distracting
            kind == null -> null
            else -> when (settings.unsureResponse) {
                UnsureResponse.Nothing -> null
                UnsureResponse.Ask -> InterruptionType.Question
                UnsureResponse.Distracting -> distracting
            }
        }
    }
}
```

### `InterruptionScreen.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/blocking`

```kotlin
package com.smartfocus.ai.blocking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.formatDuration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** A short wait, long enough to notice an impulse, before blocking is paused. */
private const val EMERGENCY_WAIT_SECONDS = 10

/** The full-screen warning, block or question. */
@Composable
fun InterruptionScreen(
    interruption: Interruption,
    appLabel: String,
    emergencyMinutes: Int,
    onChoice: (Choice) -> Unit,
) {
    val duration = formatDuration(interruption.distractedMillis.milliseconds)
    val (title, message) = when (interruption.type) {
        InterruptionType.Warning ->
            stringResource(R.string.warning_title) to stringResource(R.string.warning_message, duration, appLabel)
        InterruptionType.Block ->
            stringResource(R.string.block_title, appLabel) to stringResource(R.string.block_message, duration)
        InterruptionType.Question ->
            stringResource(R.string.question_title) to stringResource(R.string.question_message, appLabel)
    }

    Surface(Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            Text(message, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 12.dp))
            Button(onClick = { onChoice(Choice.Leave) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.choice_leave))
            }
            if (interruption.type != InterruptionType.Block) {
                OutlinedButton(onClick = { onChoice(Choice.Useful) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.choice_useful))
                }
                TextButton(onClick = { onChoice(Choice.Continue) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.choice_continue, CONTINUE_MINUTES))
                }
            } else {
                EmergencyButton(emergencyMinutes) { onChoice(Choice.Emergency) }
            }
        }
    }
}

@Composable
private fun EmergencyButton(minutes: Int, onPause: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(EMERGENCY_WAIT_SECONDS) }
    if (!started) {
        TextButton(onClick = { started = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.emergency_start))
        }
        return
    }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1_000)
            secondsLeft--
        }
    }
    OutlinedButton(onClick = onPause, enabled = secondsLeft == 0, modifier = Modifier.fillMaxWidth()) {
        Text(
            if (secondsLeft > 0) stringResource(R.string.emergency_wait, secondsLeft)
            else stringResource(R.string.emergency_pause, minutes),
        )
    }
}
```

### `DataEraser.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data`

```kotlin
package com.smartfocus.ai.data

import com.smartfocus.ai.data.db.SmartFocusDatabase
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Deletes your data from the phone. */
class DataEraser(private val database: SmartFocusDatabase, private val settingsStore: SettingsStore) {

    /** Your choices of apps, categories and settings are kept unless [settingsToo] is true. */
    suspend fun erase(settingsToo: Boolean) = withContext(Dispatchers.IO) {
        // Android remembers recent app use itself. Without this it would be copied again.
        val now = System.currentTimeMillis()
        settingsStore.update { (if (settingsToo) AppSettings() else it).copy(historyStart = now) }
        if (settingsToo) {
            database.clearAllTables()
        } else {
            database.usageDao().deleteSessions()
            database.detectionDao().deleteHistory()
            database.interruptionDao().deleteAll()
        }
    }
}
```

### `InterruptionRepository.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/blocking`

```kotlin
package com.smartfocus.ai.data.blocking

import com.smartfocus.ai.blocking.Choice
import com.smartfocus.ai.blocking.Interruption
import com.smartfocus.ai.data.db.InterruptionDao
import com.smartfocus.ai.data.db.InterruptionEntity
import java.time.Clock
import java.time.LocalDate

/** Remembers how interruptions ended, for the dashboard and reports. */
class InterruptionRepository(
    private val dao: InterruptionDao,
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    suspend fun save(interruption: Interruption, choice: Choice) {
        val clock = clock()
        dao.add(
            InterruptionEntity(
                date = LocalDate.now(clock),
                time = clock.millis(),
                packageName = interruption.packageName,
                type = interruption.type,
                choice = choice,
            ),
        )
    }
}
```

### `DetectionDao.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/db`

```kotlin
package com.smartfocus.ai.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.DetectionKind
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** A finished distraction. There is deliberately no column for text from the screen. */
@Entity(tableName = "detections", indices = [Index("date")])
data class DetectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** The day on which it started. */
    val date: LocalDate,
    val packageName: String,
    val kind: DetectionKind,
    val startMillis: Long,
    val endMillis: Long,
    val swipes: Int,
    /** What the content seemed to be, or null when content was not judged. */
    val verdict: Verdict? = null,
)

/** How long content in one app was judged as learning or entertainment on one day. No titles. */
@Entity(tableName = "content_time", primaryKeys = ["date", "packageName"])
data class ContentTimeEntity(
    val date: LocalDate,
    val packageName: String,
    val learningMillis: Long,
    val entertainmentMillis: Long,
)

/** An app you allowed screen detection to look at. */
@Entity(tableName = "watched_apps")
data class WatchedAppEntity(@PrimaryKey val packageName: String)

/** A day on which screen detection was working. */
@Entity(tableName = "monitored_days")
data class MonitoredDayEntity(@PrimaryKey val date: LocalDate)

data class DetectionDayRow(val date: LocalDate, val count: Int, val shortVideoMillis: Long)

@Dao
interface DetectionDao {
    @Query("SELECT packageName FROM watched_apps")
    fun watchedApps(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun watch(app: WatchedAppEntity)

    @Query("DELETE FROM watched_apps WHERE packageName = :packageName")
    suspend fun unwatch(packageName: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMonitoredDay(day: MonitoredDayEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun startContentTime(empty: ContentTimeEntity)

    @Query(
        """
        UPDATE content_time SET learningMillis = learningMillis + :learning,
            entertainmentMillis = entertainmentMillis + :entertainment
        WHERE date = :date AND packageName = :packageName
        """,
    )
    suspend fun increaseContentTime(date: LocalDate, packageName: String, learning: Long, entertainment: Long)

    @Transaction
    suspend fun addContentTime(date: LocalDate, packageName: String, learning: Long, entertainment: Long) {
        startContentTime(ContentTimeEntity(date, packageName, 0, 0))
        increaseContentTime(date, packageName, learning, entertainment)
    }

    @Query("SELECT * FROM content_time WHERE date BETWEEN :first AND :last")
    fun contentTime(first: LocalDate, last: LocalDate): Flow<List<ContentTimeEntity>>

    /** Deletes what was found, but not your choice of apps. */
    @Transaction
    suspend fun deleteHistory() {
        deleteDetections()
        deleteContentTime()
        deleteMonitoredDays()
    }

    @Query("DELETE FROM detections")
    suspend fun deleteDetections()

    @Query("DELETE FROM content_time")
    suspend fun deleteContentTime()

    @Query("DELETE FROM monitored_days")
    suspend fun deleteMonitoredDays()

    @Insert
    suspend fun add(detection: DetectionEntity)

    @Query("SELECT * FROM detections WHERE date = :date ORDER BY startMillis DESC")
    fun detections(date: LocalDate): Flow<List<DetectionEntity>>

    /** One row for each day that was monitored, including days on which nothing was found. */
    @Query(
        """
        SELECT m.date AS date, COUNT(d.id) AS count,
            COALESCE(SUM(CASE WHEN d.kind = 'ShortVideos' THEN d.endMillis - d.startMillis END), 0)
                AS shortVideoMillis
        FROM monitored_days m LEFT JOIN detections d ON d.date = m.date
        WHERE m.date BETWEEN :first AND :last
        GROUP BY m.date
        """,
    )
    fun monitoredDays(first: LocalDate, last: LocalDate): Flow<List<DetectionDayRow>>
}
```

### `InterruptionDao.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/db`

```kotlin
package com.smartfocus.ai.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import com.smartfocus.ai.blocking.Choice
import com.smartfocus.ai.blocking.InterruptionType
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** One time that SmartFocus interrupted you, and what you did. */
@Entity(tableName = "interruptions", indices = [Index("date")])
data class InterruptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val time: Long,
    val packageName: String,
    val type: InterruptionType,
    val choice: Choice,
)

data class InterruptionDayRow(val date: LocalDate, val shown: Int, val left: Int)

@Dao
interface InterruptionDao {
    @Insert
    suspend fun add(interruption: InterruptionEntity)

    @Query("DELETE FROM interruptions")
    suspend fun deleteAll()

    @Query(
        """
        SELECT date, COUNT(*) AS shown, SUM(choice = 'Leave') AS "left" FROM interruptions
        WHERE date BETWEEN :first AND :last GROUP BY date
        """,
    )
    fun perDay(first: LocalDate, last: LocalDate): Flow<List<InterruptionDayRow>>
}
```

### `SmartFocusDatabase.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/db`

```kotlin
package com.smartfocus.ai.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.time.LocalDate

/** The app's private database. Other apps cannot read it, and it is not backed up. */
@Database(
    entities = [
        AppEntity::class,
        SessionEntity::class,
        DetectionEntity::class,
        WatchedAppEntity::class,
        MonitoredDayEntity::class,
        ContentTimeEntity::class,
        InterruptionEntity::class,
    ],
    version = 4,
    // Room adds the new tables and columns of each phase by itself and keeps your history.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
    ],
)
@TypeConverters(DateConverter::class)
abstract class SmartFocusDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao
    abstract fun detectionDao(): DetectionDao
    abstract fun interruptionDao(): InterruptionDao

    companion object {
        fun create(context: Context): SmartFocusDatabase =
            Room.databaseBuilder(context, SmartFocusDatabase::class.java, "smartfocus.db").build()
    }
}

/** Stores dates as day numbers, so that the database can compare and sort them. */
class DateConverter {
    @TypeConverter
    fun toNumber(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toDate(number: Long?): LocalDate? = number?.let(LocalDate::ofEpochDay)
}
```

### `UsageDao.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/db`

```kotlin
package com.smartfocus.ai.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.smartfocus.ai.data.usage.AppCategory
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

data class AppTimeRow(val date: LocalDate, val packageName: String, val category: AppCategory, val millis: Long)

data class AppUsageRow(
    val packageName: String,
    val label: String,
    val category: AppCategory,
    val millis: Long,
    val opens: Int,
)

data class SessionRow(val packageName: String, val label: String, val startMillis: Long, val endMillis: Long)

@Dao
interface UsageDao {
    @Query(
        """
        SELECT s.date AS date, a.packageName AS packageName, a.category AS category,
            SUM(s.endMillis - s.startMillis) AS millis
        FROM sessions s JOIN apps a ON a.packageName = s.packageName
        WHERE s.date BETWEEN :first AND :last
        GROUP BY s.date, a.packageName
        """,
    )
    fun appTime(first: LocalDate, last: LocalDate): Flow<List<AppTimeRow>>

    @Query(
        """
        SELECT a.packageName AS packageName, a.label AS label, a.category AS category,
            SUM(s.endMillis - s.startMillis) AS millis, SUM(s.isOpening) AS opens
        FROM sessions s JOIN apps a ON a.packageName = s.packageName
        WHERE s.date = :date
        GROUP BY a.packageName
        """,
    )
    fun appUsage(date: LocalDate): Flow<List<AppUsageRow>>

    @Query(
        """
        SELECT s.packageName AS packageName, a.label AS label, s.startMillis AS startMillis,
            s.endMillis AS endMillis
        FROM sessions s JOIN apps a ON a.packageName = s.packageName
        WHERE s.date = :date
        ORDER BY s.startMillis DESC
        """,
    )
    fun sessions(date: LocalDate): Flow<List<SessionRow>>

    @Query("SELECT MAX(date) FROM sessions")
    suspend fun latestDate(): LocalDate?

    @Query("SELECT packageName FROM apps")
    suspend fun knownPackages(): List<String>

    @Query("UPDATE apps SET category = :category WHERE packageName = :packageName")
    suspend fun setCategory(packageName: String, category: AppCategory)

    /** Keeps the existing row, and so the category you chose, when the app is already known. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addApps(apps: List<AppEntity>)

    @Insert
    suspend fun addSessions(sessions: List<SessionEntity>)

    @Query("DELETE FROM sessions WHERE date >= :first")
    suspend fun deleteSessionsFrom(first: LocalDate)

    @Query("DELETE FROM sessions")
    suspend fun deleteSessions()

    /** Replaces everything from [first] onwards in one step, so screens never see half an update. */
    @Transaction
    suspend fun replaceFrom(first: LocalDate, newApps: List<AppEntity>, sessions: List<SessionEntity>) {
        addApps(newApps)
        deleteSessionsFrom(first)
        addSessions(sessions)
    }
}
```

### `AppSettings.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/settings`

```kotlin
package com.smartfocus.ai.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** What happens when content is clearly distracting. */
enum class DistractionResponse { Nothing, Warn, Block }

/** What happens when the app cannot tell whether content is distracting. */
enum class UnsureResponse { Nothing, Ask, Distracting }

/** Your choices. Everything that reads more of the screen is off until you turn it on. */
data class AppSettings(
    /** Allows reading the title of the video you are watching, to tell learning from entertainment. */
    val judgeContent: Boolean = false,
    /** Words you typed, separated by commas. */
    val usefulWords: String = "",
    val distractingWords: String = "",
    val setupHidden: Boolean = false,
    val distractionResponse: DistractionResponse = DistractionResponse.Warn,
    val unsureResponse: UnsureResponse = UnsureResponse.Ask,
    /** How long a distraction may last before you are interrupted. */
    val graceSeconds: Int = 60,
    val emergencyMinutes: Int = 10,
    /** Nothing interrupts you before this time, in milliseconds. Set by the emergency button. */
    val pausedUntil: Long = 0,
    /** Android's own records from before this time are ignored, so deleted history stays deleted. */
    val historyStart: Long = 0,
) {
    val usefulWordList: List<String> get() = usefulWords.toWordList()
    val distractingWordList: List<String> get() = distractingWords.toWordList()

    private fun String.toWordList() = split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }
}

private val Context.dataStore by preferencesDataStore("settings")

/** Saves your choices in the app's private storage. */
class SettingsStore(private val context: Context) {
    val settings: Flow<AppSettings> = context.dataStore.data.map(::read).distinctUntilChanged()

    /** Reading and writing happen in one step, so two quick changes cannot undo each other. */
    suspend fun update(change: (AppSettings) -> AppSettings) {
        context.dataStore.edit { saved ->
            val new = change(read(saved))
            saved[JUDGE_CONTENT] = new.judgeContent
            saved[USEFUL_WORDS] = new.usefulWords
            saved[DISTRACTING_WORDS] = new.distractingWords
            saved[SETUP_HIDDEN] = new.setupHidden
            saved[DISTRACTION_RESPONSE] = new.distractionResponse.name
            saved[UNSURE_RESPONSE] = new.unsureResponse.name
            saved[GRACE_SECONDS] = new.graceSeconds
            saved[EMERGENCY_MINUTES] = new.emergencyMinutes
            saved[PAUSED_UNTIL] = new.pausedUntil
            saved[HISTORY_START] = new.historyStart
        }
    }

    private fun read(saved: Preferences): AppSettings {
        val default = AppSettings()
        return AppSettings(
            judgeContent = saved[JUDGE_CONTENT] ?: default.judgeContent,
            usefulWords = saved[USEFUL_WORDS] ?: default.usefulWords,
            distractingWords = saved[DISTRACTING_WORDS] ?: default.distractingWords,
            setupHidden = saved[SETUP_HIDDEN] ?: default.setupHidden,
            distractionResponse = enumFrom(saved[DISTRACTION_RESPONSE], default.distractionResponse),
            unsureResponse = enumFrom(saved[UNSURE_RESPONSE], default.unsureResponse),
            graceSeconds = saved[GRACE_SECONDS] ?: default.graceSeconds,
            emergencyMinutes = saved[EMERGENCY_MINUTES] ?: default.emergencyMinutes,
            pausedUntil = saved[PAUSED_UNTIL] ?: default.pausedUntil,
            historyStart = saved[HISTORY_START] ?: default.historyStart,
        )
    }

    private inline fun <reified T : Enum<T>> enumFrom(name: String?, default: T): T =
        enumValues<T>().find { it.name == name } ?: default

    private companion object {
        val JUDGE_CONTENT = booleanPreferencesKey("judge_content")
        val USEFUL_WORDS = stringPreferencesKey("useful_words")
        val DISTRACTING_WORDS = stringPreferencesKey("distracting_words")
        val SETUP_HIDDEN = booleanPreferencesKey("setup_hidden")
        val DISTRACTION_RESPONSE = stringPreferencesKey("distraction_response")
        val UNSURE_RESPONSE = stringPreferencesKey("unsure_response")
        val GRACE_SECONDS = intPreferencesKey("grace_seconds")
        val EMERGENCY_MINUTES = intPreferencesKey("emergency_minutes")
        val PAUSED_UNTIL = longPreferencesKey("paused_until")
        val HISTORY_START = longPreferencesKey("history_start")
    }
}
```

### `DayUsage.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import java.time.LocalDate
import kotlin.time.Duration

/** How a kind of phone use affects your discipline score. */
enum class UsageKind { Productive, Neutral, Unproductive }

/** The app categories, each counted as productive, neutral or unproductive. */
enum class AppCategory(val kind: UsageKind) {
    Educational(UsageKind.Productive),
    Research(UsageKind.Productive),
    Productivity(UsageKind.Productive),
    Communication(UsageKind.Neutral),
    Entertainment(UsageKind.Unproductive),
    SocialMedia(UsageKind.Unproductive),
    Unproductive(UsageKind.Unproductive),

    /** Not judged: the app is unknown, or can be used for both learning and entertainment. */
    Uncategorised(UsageKind.Neutral),
}

/** Everything the app knows about one day of phone use. */
data class DayUsage(
    val date: LocalDate,
    val timeByCategory: Map<AppCategory, Duration>,
    /** The next two are null on days when screen detection was not working. */
    val distractionsDetected: Int? = null,
    val shortVideoTime: Duration? = null,
    val focusTime: Duration? = null,
    /** How often you left after an interruption, or null when you were not interrupted. */
    val distractionsInterrupted: Int? = null,
) {
    val screenTime: Duration = timeByCategory.values.fold(Duration.ZERO, Duration::plus)

    fun timeFor(kind: UsageKind): Duration =
        timeByCategory.filterKeys { it.kind == kind }.values.fold(Duration.ZERO, Duration::plus)
}
```

### `UsageRepository.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import com.smartfocus.ai.data.db.AppEntity
import com.smartfocus.ai.data.db.AppTimeRow
import com.smartfocus.ai.data.db.ContentTimeEntity
import com.smartfocus.ai.data.db.DetectionDao
import com.smartfocus.ai.data.db.InterruptionDao
import com.smartfocus.ai.data.db.SessionEntity
import com.smartfocus.ai.data.db.UsageDao
import java.time.Clock
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One app's use on one day. */
data class AppUsage(
    val packageName: String,
    val label: String,
    val category: AppCategory,
    val time: Duration,
    val opens: Int,
)

/** One opening and closing of an app, ready to show in a list. */
data class AppSession(val packageName: String, val label: String, val start: Long, val end: Long)

/** The number of days shown on screen, and the most that is copied from Android the first time. */
const val VISIBLE_DAYS = 7L

/** Start reading this much earlier, to notice an app that was already open at midnight. */
private val LOOK_BACK = 6.hours

/**
 * Adds up time per category. Where content was judged, that part of an app's time counts as learning
 * or entertainment, whatever the app's own category is. The rest keeps the app's category.
 */
private fun List<AppTimeRow>.timeByCategory(
    judgedPart: (AppTimeRow) -> ContentTimeEntity?,
): Map<AppCategory, Duration> {
    val total = mutableMapOf<AppCategory, Duration>()
    fun add(category: AppCategory, millis: Long) {
        if (millis > 0) total[category] = (total[category] ?: Duration.ZERO) + millis.milliseconds
    }
    forEach { app ->
        val judged = judgedPart(app)
        val learning = (judged?.learningMillis ?: 0).coerceAtMost(app.millis)
        val entertainment = (judged?.entertainmentMillis ?: 0).coerceAtMost(app.millis - learning)
        add(AppCategory.Educational, learning)
        add(AppCategory.Entertainment, entertainment)
        add(app.category, app.millis - learning - entertainment)
    }
    return total
}

/** Copies usage from Android into the app's own database, and gives it to the screens. */
class UsageRepository(
    private val dao: UsageDao,
    private val detectionDao: DetectionDao,
    private val interruptionDao: InterruptionDao,
    private val eventSource: UsageEventSource,
    private val catalog: AppCatalog,
    private val hasAccess: () -> Boolean,
    /** Android's records from before this time are ignored, because you deleted that history. */
    private val historyStart: suspend () -> Long = { 0 },
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    private val syncLock = Mutex()

    fun today(): LocalDate = LocalDate.now(clock())

    /** The last seven days, oldest first, ending today. Days without phone use are included. */
    fun lastSevenDays(): Flow<List<DayUsage>> {
        val today = today()
        val first = today.minusDays(VISIBLE_DAYS - 1)
        return combine(
            dao.appTime(first, today),
            detectionDao.contentTime(first, today),
            detectionDao.monitoredDays(first, today),
            interruptionDao.perDay(first, today),
        ) { rows, content, monitoredDays, interruptions ->
            val interruptedDays = interruptions.associateBy { it.date }
            val judged = content.associateBy { it.date to it.packageName }
            val byDate = rows.groupBy { it.date }
            val detections = monitoredDays.associateBy { it.date }
            (0 until VISIBLE_DAYS).map { offset ->
                val date = first.plusDays(offset)
                DayUsage(
                    date = date,
                    timeByCategory = byDate[date].orEmpty().timeByCategory { judged[date to it.packageName] },
                    distractionsDetected = detections[date]?.count,
                    shortVideoTime = detections[date]?.shortVideoMillis?.milliseconds,
                    distractionsInterrupted = interruptedDays[date]?.left,
                )
            }
        }
    }

    fun appUsage(date: LocalDate): Flow<List<AppUsage>> = dao.appUsage(date).map { rows ->
        rows.map { AppUsage(it.packageName, it.label, it.category, it.millis.milliseconds, it.opens) }
    }

    /** Openings and closings on one day, latest first. */
    fun sessions(date: LocalDate): Flow<List<AppSession>> = dao.sessions(date).map { rows ->
        rows.map { AppSession(it.packageName, it.label, it.startMillis, it.endMillis) }
    }

    suspend fun setCategory(packageName: String, category: AppCategory) = dao.setCategory(packageName, category)

    /**
     * Brings the database up to date. Only the latest stored day and newer days are rewritten,
     * because Android may already have forgotten older events that the database still has.
     */
    suspend fun sync() = syncLock.withLock {
        withContext(Dispatchers.IO) {
            if (!hasAccess()) return@withContext

            val clock = clock()
            val now = clock.millis()
            val today = LocalDate.now(clock)
            val oldest = today.minusDays(VISIBLE_DAYS - 1)
            val first = (dao.latestDate() ?: oldest).coerceIn(oldest, today)
            val from = maxOf(first.startMillis(clock.zone) - LOOK_BACK.inWholeMilliseconds, historyStart())

            val events = eventSource.events(from, now)
            if (events.isEmpty()) return@withContext

            val known = dao.knownPackages().toSet()
            val sessions = sessionsFrom(events, now)
            val newApps = sessions.map { it.packageName }.distinct()
                .filter { it !in known }
                .mapNotNull(catalog::find)
            val counted = known + newApps.map { it.packageName }

            dao.replaceFrom(
                first = first,
                newApps = newApps.map { AppEntity(it.packageName, it.label, it.category) },
                sessions = sessions
                    .filter { it.packageName in counted }
                    .flatMap { it.splitByDay(clock.zone) }
                    .filter { it.date >= first }
                    .map { SessionEntity(0, it.date, it.packageName, it.start, it.end, it.isOpening) },
            )
        }
    }
}
```

### `OptionChips.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** A question with a few answers, of which one is chosen. */
@Composable
fun <T> OptionChips(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.selectableGroup(),
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(label(option)) },
                )
            }
        }
    }
}
```

### `DataCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/settings`

```kotlin
package com.smartfocus.ai.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.SectionCard

/** What is stored, and the buttons that delete it. */
@Composable
fun DataCard(onDelete: (settingsToo: Boolean) -> Unit, modifier: Modifier = Modifier) {
    // Null while no question is open. Otherwise: whether the settings are deleted too.
    var asking by rememberSaveable { mutableStateOf<Boolean?>(null) }

    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.data_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.data_stored), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.data_not_stored), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = { asking = false }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.data_delete_history))
            }
            OutlinedButton(onClick = { asking = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.data_delete_all))
            }
        }
    }

    asking?.let { settingsToo ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = {
                Text(stringResource(if (settingsToo) R.string.data_delete_all else R.string.data_delete_history))
            },
            text = { Text(stringResource(R.string.data_delete_warning)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(settingsToo)
                        asking = null
                    },
                ) { Text(stringResource(R.string.data_delete_confirm)) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
```

### `InterruptionCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/settings`

```kotlin
package com.smartfocus.ai.ui.settings

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.data.settings.UnsureResponse
import com.smartfocus.ai.ui.components.OptionChips
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import java.util.Date
import kotlin.time.Duration.Companion.seconds

private val graceOptions = listOf(0, 30, 60, 120, 300, 600)
private val emergencyOptions = listOf(5, 10, 30, 60)

/** When and how SmartFocus interrupts you, and the emergency pause. */
@Composable
fun InterruptionCard(
    settings: AppSettings,
    now: Long,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.interrupt_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.interrupt_what), style = MaterialTheme.typography.bodyMedium)
            OptionChips(
                title = stringResource(R.string.interrupt_distracting),
                options = DistractionResponse.entries,
                selected = settings.distractionResponse,
                label = {
                    stringResource(
                        when (it) {
                            DistractionResponse.Nothing -> R.string.response_nothing
                            DistractionResponse.Warn -> R.string.response_warn
                            DistractionResponse.Block -> R.string.response_block
                        },
                    )
                },
                onSelect = { choice -> onChange { it.copy(distractionResponse = choice) } },
            )
            if (settings.distractionResponse == DistractionResponse.Nothing) return@Column

            OptionChips(
                title = stringResource(R.string.interrupt_unsure),
                options = UnsureResponse.entries,
                selected = settings.unsureResponse,
                label = {
                    stringResource(
                        when (it) {
                            UnsureResponse.Nothing -> R.string.response_nothing
                            UnsureResponse.Ask -> R.string.response_ask
                            UnsureResponse.Distracting -> R.string.response_distracting
                        },
                    )
                },
                onSelect = { choice -> onChange { it.copy(unsureResponse = choice) } },
            )
            OptionChips(
                title = stringResource(R.string.interrupt_grace),
                options = graceOptions,
                selected = settings.graceSeconds,
                label = {
                    when {
                        it == 0 -> stringResource(R.string.grace_none)
                        it < 60 -> stringResource(R.string.grace_seconds, it)
                        else -> formatDuration(it.seconds)
                    }
                },
                onSelect = { choice -> onChange { it.copy(graceSeconds = choice) } },
            )
            OptionChips(
                title = stringResource(R.string.emergency_length),
                options = emergencyOptions,
                selected = settings.emergencyMinutes,
                label = { formatDuration((it * 60).seconds) },
                onSelect = { choice -> onChange { it.copy(emergencyMinutes = choice) } },
            )
            if (settings.pausedUntil > now) {
                val until = DateFormat.getTimeFormat(context).format(Date(settings.pausedUntil))
                Text(stringResource(R.string.paused_until, until), style = MaterialTheme.typography.bodyLarge)
                OutlinedButton(
                    onClick = { onChange { it.copy(pausedUntil = 0) } },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.pause_end)) }
            } else {
                OutlinedButton(
                    onClick = {
                        onChange { it.copy(pausedUntil = System.currentTimeMillis() + it.emergencyMinutes * 60_000L) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.emergency_pause, settings.emergencyMinutes)) }
            }
        }
    }
}
```

### `SettingsScreen.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/settings`

```kotlin
package com.smartfocus.ai.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.data.settings.AppSettings

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state?.let { SettingsContent(it, viewModel::setWatched, viewModel::changeSettings, viewModel::deleteData) }
}

@Composable
internal fun SettingsContent(
    state: SettingsUiState,
    onSetWatched: (packageName: String, Boolean) -> Unit,
    onChangeSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDeleteData: (settingsToo: Boolean) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        DetectionInfoCard(state.detectionIsOn, Modifier.fillMaxWidth())
        AppChoiceCard(state.apps, onSetWatched, Modifier.fillMaxWidth())
        TurnOnCard(state.detectionIsOn, canTurnOn = state.apps.any { it.watched }, Modifier.fillMaxWidth())
        ContentCard(state.settings, onChangeSettings, Modifier.fillMaxWidth())
        InterruptionCard(state.settings, System.currentTimeMillis(), onChangeSettings, Modifier.fillMaxWidth())
        if (state.detectionIsOn) TestCard(state, Modifier.fillMaxWidth())
        DataCard(onDeleteData, Modifier.fillMaxWidth())
    }
}
```

### `SettingsViewModel.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/settings`

```kotlin
package com.smartfocus.ai.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.accessibility.DetectionLog
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.accessibility.ScreenCheck
import com.smartfocus.ai.data.DataEraser
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.detection.watchableApps
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.SettingsStore
import com.smartfocus.ai.data.usage.AppCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WatchableApp(val packageName: String, val label: String, val watched: Boolean)

data class SettingsUiState(
    val detectionIsOn: Boolean,
    /** Installed apps for which screen detection is possible. */
    val apps: List<WatchableApp>,
    val checks: List<ScreenCheck>,
    val settings: AppSettings = AppSettings(),
)

class SettingsViewModel(
    private val repository: DetectionRepository,
    private val screenAccess: ScreenAccess,
    private val catalog: AppCatalog,
    log: DetectionLog,
    private val settingsStore: SettingsStore,
    private val dataEraser: DataEraser,
) : ViewModel() {
    private val detectionIsOn = MutableStateFlow(screenAccess.isGranted())
    private val installed = MutableStateFlow(findInstalled())

    val uiState: StateFlow<SettingsUiState?> =
        combine(
            detectionIsOn,
            installed,
            repository.watchedApps(),
            log.checks,
            settingsStore.settings,
        ) { isOn, installed, watched, checks, settings ->
            SettingsUiState(
                detectionIsOn = isOn,
                apps = installed.map { (packageName, label) ->
                    WatchableApp(packageName, label, packageName in watched)
                },
                checks = checks,
                settings = settings,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    private fun findInstalled(): List<Pair<String, String>> =
        watchableApps.mapNotNull(catalog::find).map { it.packageName to it.label }

    /** Called whenever the screen appears, including on return from Android settings. */
    fun refresh() {
        detectionIsOn.value = screenAccess.isGranted()
        installed.value = findInstalled()
    }

    fun setWatched(packageName: String, watched: Boolean) {
        viewModelScope.launch { repository.setWatched(packageName, watched) }
    }

    fun changeSettings(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.update(change) }
    }

    fun deleteData(settingsToo: Boolean) {
        viewModelScope.launch { dataEraser.erase(settingsToo) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                SettingsViewModel(
                    repository = app.detectionRepository,
                    screenAccess = app.screenAccess,
                    catalog = app.appCatalog,
                    log = app.detectionLog,
                    settingsStore = app.settingsStore,
                    dataEraser = app.dataEraser,
                )
            }
        }
    }
}
```

### `strings.xml`

**Changed** · Folder: `app/src/main/res/values`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">SmartFocus AI</string>

    <!-- Bottom navigation labels: keep them short, five must fit side by side -->
    <string name="nav_dashboard">Home</string>
    <string name="nav_assistant">Assistant</string>
    <string name="nav_monitoring">Apps</string>
    <string name="nav_focus">Focus</string>
    <string name="nav_reports">Reports</string>
    <!-- Read aloud for the gear icon in the top bar -->
    <string name="nav_settings">Settings</string>
    <string name="nav_back">Back</string>

    <!-- Screen titles -->
    <string name="title_dashboard">Dashboard</string>
    <string name="title_assistant">AI Assistant</string>
    <string name="title_monitoring">App Monitoring</string>
    <string name="title_focus">Focus Mode</string>
    <string name="title_reports">Reports</string>
    <string name="title_settings">Settings</string>

    <!-- Temporary text, removed as each phase replaces its screen -->
    <string name="placeholder_phase">Coming in Phase %1$d</string>
    <string name="placeholder_assistant">Your assistant will review your day and suggest better habits here.</string>
    <string name="placeholder_focus">Focus sessions, daily limits and rest periods will be set up here.</string>
    <string name="placeholder_reports">Daily, weekly and monthly reports, with PDF and CSV export, will appear here.</string>

    <!-- Time -->
    <string name="duration_hours">%1$dh</string>
    <string name="duration_minutes">%1$dm</string>
    <string name="duration_under_minute">&lt;1m</string>
    <string name="duration_hours_minutes">%1$dh %2$dm</string>
    <string name="today">Today</string>

    <!-- Usage kinds and categories -->
    <string name="kind_productive">Productive</string>
    <string name="kind_neutral">Neutral</string>
    <string name="kind_unproductive">Unproductive</string>
    <string name="category_educational">Educational</string>
    <string name="category_research">Research</string>
    <string name="category_productivity">Productivity</string>
    <string name="category_communication">Communication</string>
    <string name="category_entertainment">Entertainment</string>
    <string name="category_social_media">Social media</string>
    <string name="category_unproductive">Other unproductive</string>
    <string name="category_uncategorised">Not categorised</string>

    <!-- Dashboard -->
    <string name="score_title">Discipline score</string>
    <string name="score_description">Discipline score: %1$d out of 100</string>
    <string name="score_none">No discipline score for this day</string>
    <string name="score_up">Up %1$d from the day before</string>
    <string name="score_down">Down %1$d from the day before</string>
    <string name="score_same">Same as the day before</string>
    <string name="score_explain">How it works</string>
    <string name="score_hide">Hide</string>
    <string name="score_explanation">Up to 60 points come from balance: how much of your productive and unproductive time was productive. Up to 40 points come from restraint: you get all 40 with no unproductive time, and none after two hours. Neutral time, such as messages and uncategorised apps, does not count.</string>
    <string name="message_no_data">No phone use was recorded.</string>
    <string name="message_no_score">No productive or unproductive use to score yet.</string>
    <string name="message_high">Excellent! You kept distractions under control.</string>
    <string name="message_medium">Good effort. Unproductive apps took %1$s. Can you trim that?</string>
    <string name="message_low">Unproductive apps took %1$s. Choose one task and finish it first.</string>
    <string name="week_title">Last 7 days</string>
    <string name="week_hint">Tap a day to see its details</string>
    <string name="day_description">%1$s: screen time %2$s, productive %3$s, unproductive %4$s</string>
    <string name="stat_screen_time">Screen time</string>
    <string name="stat_focus">Focus sessions</string>
    <string name="stat_productive">Productive</string>
    <string name="stat_unproductive">Unproductive</string>
    <string name="stat_short_videos">Short videos</string>
    <string name="stat_detected">Distractions detected</string>
    <string name="stat_interrupted">Distractions interrupted</string>
    <string name="categories_title">Time by category</string>
    <string name="uncategorised_notice">%1$s in apps that are not categorised is not part of the score.</string>
    <string name="review_apps">Review apps</string>

    <!-- Usage Access -->
    <string name="access_title">Allow Usage Access to begin</string>
    <string name="access_reads">SmartFocus needs to see which apps you open and for how long. It cannot see messages, passwords or anything else on your screen through this permission.</string>
    <string name="access_privacy">Your history stays on this phone. The app has no internet permission, so it cannot send it anywhere.</string>
    <string name="access_button">Open Android settings</string>
    <string name="access_help">Find SmartFocus AI in the list, turn it on, then come back. You can turn it off again at any time.</string>

    <!-- App Monitoring -->
    <string name="view_time">Time</string>
    <string name="view_opens">Opens</string>
    <string name="view_history">History</string>
    <string name="no_usage">No app use recorded for this day.</string>
    <string name="category_hint">Tap an app to change its category.</string>
    <string name="change_category">Change category</string>
    <string name="category_dialog_title">Category for %1$s</string>
    <string name="cancel">Cancel</string>
    <string name="session_times">%1$s – %2$s</string>
    <!-- For example "Social media · opened 5 times" -->
    <string name="app_details">%1$s · %2$s</string>
    <plurals name="opened_times">
        <item quantity="one">opened %d time</item>
        <item quantity="other">opened %d times</item>
    </plurals>
    <string name="distractions_title">Distractions</string>
    <string name="sessions_title">Opened and closed</string>

    <!-- Screen detection -->
    <string name="kind_short_videos">Short videos</string>
    <string name="kind_continuous_scrolling">Continuous scrolling</string>
    <string name="accessibility_summary">Recognises short videos and endless scrolling</string>
    <string name="accessibility_description">SmartFocus AI uses this to recognise short videos and endless scrolling, only in the apps you chose in its settings. It looks at the layout of the screen and the names of tabs. If you allow it in SmartFocus, it also reads the text around a video you are watching, to find its title. It ignores text boxes and passwords, takes no screenshots, and never saves text from the screen. Nothing leaves your phone.</string>
    <string name="detection_on">Screen detection is on</string>
    <string name="detection_off">Screen detection is off</string>
    <string name="detection_what">Recognises short videos, such as Shorts and Reels, and scrolling without a break. For this, Android lets SmartFocus see the screen while you use the apps you choose below.</string>
    <string name="detection_privacy">It looks at the layout of the screen and the names of tabs. If you allow it below, it also reads the text around a video you are watching, to find its title. It ignores text boxes and passwords, takes no screenshots, and never saves text from the screen. Nothing leaves your phone.</string>
    <string name="detection_step_apps">1. Choose apps</string>
    <string name="detection_no_apps">None of the supported apps is installed. YouTube, Instagram, Facebook, Snapchat, TikTok, Moj, ShareChat, X, Threads, Reddit and Pinterest are supported.</string>
    <string name="detection_step_turn_on">2. Turn on detection</string>
    <string name="detection_turn_on_help">In Android settings, open Installed apps or Downloaded apps, choose SmartFocus AI and turn it on. Android will warn you that it can see the screen. That is correct, and SmartFocus limits it to the apps above.</string>
    <string name="detection_turn_off_help">You can turn detection off in Android settings at any time.</string>
    <string name="detection_open_settings">Open accessibility settings</string>
    <string name="test_title">Test it</string>
    <string name="test_help">Open one of your chosen apps, watch a few short videos, then come back. The latest results appear here.</string>
    <string name="test_copy_help">Wrong result? Copy the technical details to help fix it. They contain app versions and names of screen parts, not your content.</string>
    <string name="test_copy">Copy technical details</string>
    <string name="result_nothing">Nothing distracting found</string>
    <string name="result_short_videos">Short videos, recognised by %1$s</string>
    <string name="evidence_screen">the video player</string>
    <string name="evidence_tab">the selected tab</string>
    <string name="evidence_swipes">your swipes</string>
    <string name="setup_apps_title">Next step: choose apps</string>
    <string name="setup_apps_help">Choose the apps in which SmartFocus should look for short videos and endless scrolling. You can also do this later with the gear icon at the top.</string>
    <string name="setup_apps_button">Choose apps</string>
    <string name="setup_detection_title">Last step: turn on detection</string>
    <string name="setup_detection_help">In the list that opens, look for SmartFocus AI. On Samsung phones it is under Installed apps. Tap it and turn it on.</string>
    <string name="setup_restricted_help">Is the switch grey, or does Android say Restricted setting? Open App info, tap the three dots at the top right, and choose Allow restricted settings. Then try again.</string>
    <string name="setup_app_info">Open App info</string>
    <string name="setup_hide">Hide this</string>
    <string name="content_title">3. Tell learning from entertainment</string>
    <string name="content_what">SmartFocus can read the title of the video you are watching and judge it on your phone. When it is not sure, it says so and does not guess.</string>
    <string name="content_switch">Judge video titles</string>
    <string name="content_useful">Always useful words</string>
    <string name="content_distracting">Always distracting words</string>
    <string name="content_words_help">Separate words with commas, for example: physics, UPSC, python. Your words overrule the AI. For titles that are not in Latin letters, only your words are used.</string>
    <string name="verdict_learning">Seems to be learning</string>
    <string name="verdict_entertainment">Seems to be entertainment</string>
    <string name="verdict_unsure">Not sure what it is about</string>
    <string name="test_judged">“%1$s” – %2$s</string>
    <string name="interrupt_title">4. Interruptions</string>
    <string name="interrupt_what">SmartFocus covers the app with its own screen. It cannot close another app, and your phone\'s Home and Back buttons always work.</string>
    <string name="interrupt_distracting">When content is distracting</string>
    <string name="interrupt_unsure">When SmartFocus is not sure</string>
    <string name="interrupt_grace">Wait before interrupting</string>
    <string name="response_nothing">Do nothing</string>
    <string name="response_warn">Warn me</string>
    <string name="response_block">Block it</string>
    <string name="response_ask">Ask me</string>
    <string name="response_distracting">Treat as distracting</string>
    <string name="grace_none">No wait</string>
    <string name="grace_seconds">%1$d s</string>
    <string name="emergency_length">Length of an emergency pause</string>
    <string name="paused_until">Interruptions are paused until %1$s.</string>
    <string name="pause_end">End the pause</string>
    <string name="warning_title">Is this what you wanted to do?</string>
    <string name="warning_message">You have spent %1$s on distracting content in %2$s.</string>
    <string name="block_title">%1$s is blocked for now</string>
    <string name="block_message">You have spent %1$s on distracting content. Take a break, or go back to what you planned.</string>
    <string name="question_title">Is this useful to you?</string>
    <string name="question_message">SmartFocus cannot tell whether what you are watching in %1$s helps you.</string>
    <string name="choice_leave">Take me out</string>
    <string name="choice_useful">This is useful</string>
    <string name="choice_continue">%1$d more minutes</string>
    <string name="emergency_start">I need this now</string>
    <string name="emergency_wait">Wait %1$d s</string>
    <string name="emergency_pause">Pause interruptions for %1$d minutes</string>
    <string name="data_title">Your data</string>
    <string name="data_stored">Stored on this phone: which apps you used and when, distractions and their times, how interruptions ended, and your settings.</string>
    <string name="data_not_stored">Never stored: text or pictures from your screen, passwords, messages, and what you type in other apps.</string>
    <string name="data_delete_history">Delete history</string>
    <string name="data_delete_all">Delete history and settings</string>
    <string name="data_delete_warning">This cannot be undone. SmartFocus starts again from now.</string>
    <string name="data_delete_confirm">Delete</string>
</resources>
```

### `InterruptionPolicyTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/blocking`

```kotlin
package com.smartfocus.ai.blocking

import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.DetectionKind.ShortVideos
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.data.settings.UnsureResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InterruptionPolicyTest {
    private val policy = InterruptionPolicy()
    private val block = AppSettings(distractionResponse = DistractionResponse.Block)

    /** Checks every two seconds and returns the second at which it interrupts, or null. */
    private fun firstInterruption(
        verdict: Verdict?,
        seconds: IntRange,
        settings: AppSettings = block,
    ): Pair<Int, InterruptionType>? = seconds.step(2).firstNotNullOfOrNull { second ->
        policy.check("app", ShortVideos, verdict, second * 1_000L, settings)?.let { second to it.type }
    }

    @Test
    fun blocksOnlyAfterTheGracePeriod() {
        assertEquals(60 to InterruptionType.Block, firstInterruption(Verdict.Entertainment, 0..200))
    }

    @Test
    fun learningIsNeverInterrupted() = assertNull(firstInterruption(Verdict.Learning, 0..2_000))

    @Test
    fun unsureContentIsAskedAboutAndNotBlocked() {
        assertEquals(60 to InterruptionType.Question, firstInterruption(Verdict.Unsure, 0..200))
        assertEquals(InterruptionType.Question, firstInterruption(null, 202..300)?.second)
        assertNull(firstInterruption(Verdict.Unsure, 302..900, block.copy(unsureResponse = UnsureResponse.Nothing)))
    }

    @Test
    fun youCanChooseToTreatUnsureContentAsDistracting() {
        val strict = block.copy(unsureResponse = UnsureResponse.Distracting)
        assertEquals(InterruptionType.Block, firstInterruption(Verdict.Unsure, 0..200, strict)?.second)
    }

    @Test
    fun fiveMoreMinutesLastFiveMinutes() {
        firstInterruption(Verdict.Entertainment, 0..200)
        policy.answered("app", Choice.Continue, 60_000)
        assertEquals(360, firstInterruption(Verdict.Entertainment, 62..900)?.first)
    }

    @Test
    fun usefulLastsUntilYouLeave() {
        firstInterruption(Verdict.Unsure, 0..200)
        policy.answered("app", Choice.Useful, 60_000)
        assertNull(firstInterruption(Verdict.Unsure, 62..1_800))
        assertEquals(1_900, firstInterruption(Verdict.Unsure, 1_900..2_000)?.first)
    }

    @Test
    fun comingStraightBackIsInterruptedAgainButARealBreakStartsOver() {
        firstInterruption(Verdict.Entertainment, 0..200)
        policy.answered("app", Choice.Leave, 60_000)
        assertEquals(90, firstInterruption(Verdict.Entertainment, 90..200)?.first)
        assertEquals(1_060, firstInterruption(Verdict.Entertainment, 1_000..1_200)?.first)
    }

    @Test
    fun anEmergencyPausesEverything() {
        assertEquals(300, firstInterruption(Verdict.Entertainment, 0..900, block.copy(pausedUntil = 300_000))?.first)
    }

    @Test
    fun interruptionsCanBeTurnedOff() {
        assertNull(firstInterruption(Verdict.Entertainment, 0..900, AppSettings(distractionResponse = DistractionResponse.Nothing)))
    }
}
```

### `InterruptionScreenTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/blocking`

```kotlin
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
```

### `UsageRepositoryTest.kt`

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import android.app.Application
import androidx.room.Room
import com.smartfocus.ai.blocking.Choice
import com.smartfocus.ai.blocking.Interruption
import com.smartfocus.ai.blocking.InterruptionType
import com.smartfocus.ai.data.blocking.InterruptionRepository
import com.smartfocus.ai.data.db.SmartFocusDatabase
import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.usage.UsageEvent.ScreenHidden
import com.smartfocus.ai.data.usage.UsageEvent.ScreenShown
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Uses the real database in memory, with made-up Android events. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class UsageRepositoryTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val monday = LocalDate.of(2026, 1, 5)
    private var now = at(monday, 12)
    private var access = true
    private var historyStart = 0L
    private var events = listOf<UsageEvent>()

    private val database = Room.inMemoryDatabaseBuilder(
        RuntimeEnvironment.getApplication(),
        SmartFocusDatabase::class.java,
    ).build()

    private val repository = UsageRepository(
        dao = database.usageDao(),
        detectionDao = database.detectionDao(),
        interruptionDao = database.interruptionDao(),
        historyStart = { historyStart },
        eventSource = { from, to -> events.filter { it.time in from..to } },
        catalog = { if (it == "launcher") null else InstalledApp(it, it.uppercase(), AppCategory.Uncategorised) },
        hasAccess = { access },
        clock = { Clock.fixed(Instant.ofEpochMilli(now), zone) },
    )

    private val detections = DetectionRepository(database.detectionDao()) { Clock.fixed(Instant.ofEpochMilli(now), zone) }

    @After
    fun close() = database.close()

    private fun at(date: LocalDate, hour: Int, minute: Int = 0) =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    private fun use(app: String, date: LocalDate, hour: Int, minutes: Int) = listOf(
        ScreenShown(app, "Main", at(date, hour)),
        ScreenHidden(app, "Main", at(date, hour, minutes)),
    )

    private suspend fun usage(date: LocalDate) =
        repository.appUsage(date).first().associate { it.packageName to (it.time to it.opens) }

    @Test
    fun addsUpTimeAndOpeningsPerApp() = runBlocking {
        events = use("a", monday, 8, 10) + use("launcher", monday, 9, 30) + use("a", monday, 10, 5)
        repository.sync()
        assertEquals(mapOf("a" to (15.minutes to 2)), usage(monday))
        assertEquals(15.minutes, repository.lastSevenDays().first().last().screenTime)
    }

    @Test
    fun syncingAgainDoesNotCountTwice() = runBlocking {
        events = use("a", monday, 8, 10)
        repository.sync()
        repository.sync()
        assertEquals(mapOf("a" to (10.minutes to 1)), usage(monday))
    }

    @Test
    fun historyStaysWhenAndroidForgetsOldEvents() = runBlocking {
        events = use("a", monday, 8, 10)
        repository.sync()
        val tuesday = monday.plusDays(1)
        now = at(tuesday, 12)
        events = events + use("b", tuesday, 9, 20)
        repository.sync()
        events = use("b", tuesday, 9, 20)
        repository.sync()
        assertEquals(mapOf("a" to (10.minutes to 1)), usage(monday))
        assertEquals(mapOf("b" to (20.minutes to 1)), usage(tuesday))
    }

    @Test
    fun chosenCategorySurvivesSync() = runBlocking {
        events = use("a", monday, 8, 10)
        repository.sync()
        repository.setCategory("a", AppCategory.Research)
        repository.sync()
        assertEquals(AppCategory.Research, repository.appUsage(monday).first().single().category)
    }

    @Test
    fun nothingIsReadWithoutPermission() = runBlocking {
        access = false
        events = use("a", monday, 8, 10)
        repository.sync()
        assertTrue(usage(monday).isEmpty())
    }

    @Test
    fun distractionsAreCountedOnlyForMonitoredDays() = runBlocking {
        detections.markMonitoredToday()
        detections.save(Detection("a", DetectionKind.ShortVideos, now - 600_000, now - 300_000, swipes = 9))
        detections.save(Detection("a", DetectionKind.ContinuousScrolling, now - 200_000, now - 100_000, swipes = 20))
        val (yesterday, today) = repository.lastSevenDays().first().takeLast(2)
        assertEquals(2, today.distractionsDetected)
        assertEquals(5.minutes, today.shortVideoTime)
        assertEquals(null, yesterday.distractionsDetected)
        assertEquals(DetectionKind.ContinuousScrolling, detections.detections(monday).first().first().kind)
    }

    @Test
    fun onlySupportedAppsCanBeWatched() = runBlocking {
        detections.setWatched("com.google.android.youtube", true)
        assertEquals(setOf("com.google.android.youtube"), detections.watchedApps().first())
        val refused = runCatching { detections.setWatched("com.some.bank", true) }
        assertTrue(refused.isFailure)
    }

    @Test
    fun judgedContentCountsByItsContentNotByItsApp() = runBlocking {
        events = use("tube", monday, 8, 30)
        repository.sync()
        repository.setCategory("tube", AppCategory.SocialMedia)
        detections.addContentTime("tube", learning = 10.minutes.inWholeMilliseconds, entertainment = 0)
        detections.addContentTime("tube", learning = 0, entertainment = 5.minutes.inWholeMilliseconds)
        val times = repository.lastSevenDays().first().last().timeByCategory
        assertEquals(
            mapOf(
                AppCategory.Educational to 10.minutes,
                AppCategory.Entertainment to 5.minutes,
                AppCategory.SocialMedia to 15.minutes,
            ),
            times,
        )
    }

    @Test
    fun deletedHistoryIsNotCopiedFromAndroidAgain() = runBlocking {
        events = use("a", monday, 8, 10) + use("a", monday, 11, 5)
        repository.sync()
        database.usageDao().deleteSessions()
        historyStart = at(monday, 10)
        repository.sync()
        assertEquals(mapOf("a" to (5.minutes to 1)), usage(monday))
    }

    @Test
    fun onlyLeavingCountsAsAnInterruptedDistraction() = runBlocking {
        val interruptions = InterruptionRepository(database.interruptionDao()) { Clock.fixed(Instant.ofEpochMilli(now), zone) }
        val interruption = Interruption("a", InterruptionType.Warning, 0)
        listOf(Choice.Leave, Choice.Continue, Choice.Leave, Choice.Useful).forEach { interruptions.save(interruption, it) }
        assertEquals(2, repository.lastSevenDays().first().last().distractionsInterrupted)
    }
}
```

### `SettingsScreenTest.kt`

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai/ui/settings`

```kotlin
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
```

### `SettingsViewModelTest.kt`

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai/ui/settings`

```kotlin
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
```
