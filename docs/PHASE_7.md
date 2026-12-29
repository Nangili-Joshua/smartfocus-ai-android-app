# Phase 7: Focus management

You can now plan your focus: sessions with breaks, times that repeat every week, and daily limits.

## 1. What was built

| Part | What it does |
|---|---|
| **Focus session** | 15 to 90 minutes, 1 to 4 rounds, with breaks between rounds. A notification tells you when a round or break ends. |
| **Weekly focus times** | For example Monday to Friday, 17:00 to 19:00. They start by themselves and can run past midnight. |
| **Daily limits** | A limit for each chosen app, and one for short videos in all apps together |
| **During focus time** | Block all chosen apps, or only distracting content |
| Dashboard | **Focus sessions** shows your focus time without breaks |

Focus times and limits are your own rules, so they apply at once, without a waiting time. The emergency exit (**I need this now**) works here too.

### Good to know

- Only the apps you chose for detection can be blocked. SmartFocus cannot see other apps.
- Nothing is blocked during a break.
- A session goes on when you close SmartFocus, or restart the phone.
- App limits are checked once a minute and need Usage Access.
- With **Only distracting content**, videos judged as learning are allowed. Everything the app is not sure about is blocked, because you asked for focus time.

## 2. Run and test

1. **Focus** > choose 15m > **Start focusing**. Allow notifications if you want them.
2. Open a chosen app: "It is focus time" appears within a few seconds.
3. End the session. The app opens normally.
4. Set a limit of 10 minutes for short videos and use it up.
5. Add a weekly focus time that starts in two minutes, and wait.

## 3. Dependencies and permissions

| Permission | Who grants it | Why |
|---|---|---|
| `POST_NOTIFICATIONS` | You, when you start the first session (Android 13 and later) | To tell you that a round has ended |

There are no new libraries.

## 4. Common errors

| Problem | Solution |
|---|---|
| "Nothing can be blocked yet" | Choose apps and turn on detection in Settings. |
| The notification comes late | Android delays background work to save power. Set SmartFocus to **Unrestricted** in the battery settings. The blocking itself is not affected. |
| A limit does not work | Check Usage Access, and that the app is turned on under **Choose apps**. |

## 5. New and changed files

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
        versionCode = 7
        versionName = "0.7.0"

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

### `AndroidManifest.xml`

**Changed** · Folder: `app/src/main`

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- There is deliberately no INTERNET permission: without it, Android itself prevents the app
     from sending your data anywhere. -->
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- Usage Access: lets the app see which apps were open and when, but not what was on screen.
         Declaring it is not enough. You turn it on yourself in Android settings. -->
    <uses-permission
        android:name="android.permission.PACKAGE_USAGE_STATS"
        tools:ignore="ProtectedPermissions" />

    <!-- Tells you when a focus session ends. Android asks you first (Android 13 and later). -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <!-- Lets the app read the name, icon and type of apps that can be opened from the home screen. -->
    <queries>
        <intent>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent>
        <intent>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.HOME" />
        </intent>
    </queries>

    <application
        android:name=".SmartFocusApplication"
        android:allowBackup="false"
        android:fullBackupContent="false"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.SmartFocus"
        tools:targetApi="31">

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <!-- Screen detection. BIND_ACCESSIBILITY_SERVICE means that only Android can start it, and
             Android does so only after you turn it on in the accessibility settings. -->
        <service
            android:name=".accessibility.SmartFocusAccessibilityService"
            android:exported="true"
            android:label="@string/app_name"
            android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">
            <intent-filter>
                <action android:name="android.accessibilityservice.AccessibilityService" />
            </intent-filter>
            <meta-data
                android:name="android.accessibilityservice"
                android:resource="@xml/accessibility_service" />
        </service>

        <!-- SmartFocusApplication configures WorkManager, so its automatic start is turned off. -->
        <provider
            android:name="androidx.startup.InitializationProvider"
            android:authorities="${applicationId}.androidx-startup"
            android:exported="false"
            tools:node="merge">
            <meta-data
                android:name="androidx.work.WorkManagerInitializer"
                android:value="androidx.startup"
                tools:node="remove" />
        </provider>
    </application>
</manifest>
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
import com.smartfocus.ai.data.focus.FocusRepository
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

    /** For short tasks that must finish even when the screen or service that began them closes. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database by lazy { SmartFocusDatabase.create(this) }

    val detectionRepository by lazy { DetectionRepository(database.detectionDao()) }

    val interruptionRepository by lazy { InterruptionRepository(database.interruptionDao()) }

    val focusRepository by lazy { FocusRepository(database.focusDao()) }

    val dataEraser by lazy { DataEraser(database, settingsStore) }

    val usageRepository by lazy {
        UsageRepository(
            dao = database.usageDao(),
            detectionDao = database.detectionDao(),
            interruptionDao = database.interruptionDao(),
            focusDao = database.focusDao(),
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

### `DetectionTracker.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.detection.DetectionKind

/** Movement events closer together than this belong to the same swipe... */
private const val SWIPE_GAP = 400L

/** ...unless the swipe has already lasted this long, which means several quick swipes in a row. */
private const val SWIPE_LENGTH = 1_500L

/** A longer rest than this between swipes ends a run of scrolling. */
private const val SCROLL_REST = 20_000L
private const val SCROLL_MIN_SWIPES = 10
private const val SCROLL_MIN_TIME = 60_000L

/** Leaving for less than this, for example to read a notification, does not end a distraction. */
private const val LEAVE_GRACE = 10_000L

/** Shorter visits are ignored, because you may have opened the feed by accident. */
private const val MIN_DURATION = 10_000L

/**
 * Turns separate looks at the screen into distractions with a beginning and an end.
 * All times are in milliseconds. It uses no Android code, so it can be tested on a computer.
 */
class DetectionTracker {
    private class Ongoing(val packageName: String, val kind: DetectionKind, val start: Long) {
        var lastSeen = start
        var swipes = 0
        private val verdicts = mutableListOf<Verdict>()

        fun note(verdict: Verdict?) {
            if (verdict != null) verdicts += verdict
        }

        /** The verdict that was given most often. */
        fun verdict(): Verdict? = verdicts.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
    }

    private var ongoing: Ongoing? = null

    /** The current run of swipes in one app, without long rests. */
    private val run = ArrayDeque<Long>()
    private var runPackage: String? = null
    private var lastMovement = 0L

    val isTracking: Boolean get() = ongoing != null

    /** How long the current short-video visit has lasted, which is not saved until it ends. */
    val ongoingShortVideoMillis: Long
        get() = ongoing?.takeIf { it.kind == DetectionKind.ShortVideos }?.let { it.lastSeen - it.start } ?: 0

    fun movement(packageName: String, time: Long) {
        val sameSwipe = packageName == runPackage && run.isNotEmpty() &&
            time - lastMovement <= SWIPE_GAP && time - run.last() <= SWIPE_LENGTH
        lastMovement = time
        if (sameSwipe) return

        if (packageName != runPackage || run.isNotEmpty() && time - run.last() > SCROLL_REST) run.clear()
        runPackage = packageName
        run.addLast(time)
        ongoing?.let { if (it.packageName == packageName) it.swipes++ }
    }

    /** Swipes in this app during the last minute. */
    fun recentSwipes(packageName: String, time: Long): Int =
        if (packageName == runPackage) run.count { time - it <= 60_000 } else 0

    fun kindAt(packageName: String, time: Long, isShortVideo: Boolean): DetectionKind? = when {
        isShortVideo -> DetectionKind.ShortVideos
        isScrolling(packageName, time) -> DetectionKind.ContinuousScrolling
        else -> null
    }

    private fun isScrolling(packageName: String, time: Long) = packageName == runPackage &&
        run.size >= SCROLL_MIN_SWIPES &&
        run.last() - run.first() >= SCROLL_MIN_TIME &&
        time - run.last() <= SCROLL_REST

    /**
     * Reports what is on screen now. [packageName] and [kind] are null when nothing distracting
     * is visible. Returns a distraction when one has just ended.
     */
    fun observe(packageName: String?, kind: DetectionKind?, time: Long, verdict: Verdict? = null): Detection? {
        val current = ongoing
        val continues = current != null && current.packageName == packageName && current.kind == kind
        if (continues) {
            current.lastSeen = time
            current.note(verdict)
            return null
        }
        if (kind == null && current != null && time - current.lastSeen <= LEAVE_GRACE) return null

        val finished = finish()
        if (packageName != null && kind != null) {
            // Scrolling is only recognised after a while, so its start lies in the past.
            val isScrolling = kind == DetectionKind.ContinuousScrolling
            ongoing = Ongoing(packageName, kind, if (isScrolling) run.first() else time).apply {
                lastSeen = time
                note(verdict)
                if (isScrolling) swipes = run.size
            }
        }
        return finished
    }

    /** Ends the current distraction, for example when detection is turned off. */
    fun finish(): Detection? {
        val ended = ongoing ?: return null
        ongoing = null
        if (ended.lastSeen - ended.start < MIN_DURATION) return null
        return Detection(
            packageName = ended.packageName,
            kind = ended.kind,
            start = ended.start,
            end = ended.lastSeen,
            swipes = ended.swipes,
            verdict = ended.verdict(),
        )
    }
}
```

### `RuleWatcher.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.blocking.ActiveRules
import com.smartfocus.ai.data.focus.FocusPlan
import com.smartfocus.ai.data.focus.Schedule
import com.smartfocus.ai.data.settings.AppSettings
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** How often the time spent in an app is brought up to date while the app is open. */
private const val USAGE_REFRESH = 60_000L

/** Knows which focus times and daily limits are in force. Used by the service only. */
class RuleWatcher(private val app: SmartFocusApplication) {
    private var plan: FocusPlan? = null
    private var schedules = emptyList<Schedule>()
    private var limits = emptyMap<String, Int>()
    private var lastRefresh = 0L

    fun start(scope: CoroutineScope) {
        scope.launch { app.focusRepository.currentPlan().collect { plan = it } }
        scope.launch { app.focusRepository.schedules().collect { schedules = it } }
        scope.launch { app.focusRepository.limits().collect { limits = it } }
    }

    /** [ongoingShortVideo] is the length of a short-video visit that has not been saved yet. */
    suspend fun rulesFor(
        packageName: String,
        isShortVideo: Boolean,
        ongoingShortVideo: Long,
        time: Long,
        settings: AppSettings,
    ) = ActiveRules(
        focusUntil = focusUntil(time),
        reachedLimit = reachedAppLimit(packageName, time)
            ?: settings.shortVideoLimitMinutes?.takeIf {
                isShortVideo &&
                    app.detectionRepository.shortVideoMillisToday() + ongoingShortVideo >= it * 60_000L
            },
    )

    private fun focusUntil(time: Long): Long? {
        plan?.phaseAt(time)?.let { return if (it.isBreak) null else it.endsAt }
        val zone = ZoneId.systemDefault()
        val now = Instant.ofEpochMilli(time).atZone(zone).toLocalDateTime()
        return schedules.mapNotNull { it.runningUntil(now) }.maxOrNull()?.atZone(zone)?.toInstant()?.toEpochMilli()
    }

    private suspend fun reachedAppLimit(packageName: String, time: Long): Int? {
        val limit = limits[packageName] ?: return null
        if (time - lastRefresh !in 0 until USAGE_REFRESH) {
            app.usageRepository.sync()
            lastRefresh = time
        }
        return limit.takeIf { app.usageRepository.timeToday(packageName).inWholeMinutes >= it }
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
import android.view.accessibility.AccessibilityWindowInfo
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
    private val ruleWatcher by lazy { RuleWatcher(app) }
    private val overlay by lazy { InterruptionOverlay(this) }

    /** The interruption that covers the screen now. Only used by [scope]. */
    private var shown: Interruption? = null
    private var unconfirmedChecks = 0
    private var settings = AppSettings()
    private val contentTimer = ContentTimer { packageName, learning, entertainment ->
        app.detectionRepository.addContentTime(packageName, learning, entertainment)
    }

    override fun onServiceConnected() {
        ruleWatcher.start(scope)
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
        shown?.let { return checkWhileCovered(it, time) }
        val root = if (screenIsOn()) rootInActiveWindow else null
        val openApp = root?.packageName?.toString()?.takeIf { it in watchedApps }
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
        val rules = ruleWatcher.rulesFor(
            packageName = openApp,
            isShortVideo = evidence != null,
            ongoingShortVideo = tracker.ongoingShortVideoMillis,
            time = time,
            settings = settings,
        )
        policy.check(openApp, kind, verdict, time, settings, rules)?.let { cover(it) }
        return true
    }

    private suspend fun cover(interruption: Interruption) {
        shown = interruption
        unconfirmedChecks = 0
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

    private fun screenIsOn() = getSystemService(PowerManager::class.java).isInteractive

    /**
     * Keeps the cover only while the interrupted app is certainly still in front. Leaving with the
     * phone's own Home or Back button removes it, and so does any doubt that lasts a few seconds:
     * a cover that stays by mistake would be far worse than one that disappears too early.
     */
    private suspend fun checkWhileCovered(interruption: Interruption, time: Long): Boolean {
        save(tracker.observe(packageName = null, kind = null, time))
        val frontApp = if (screenIsOn()) appInFront() else null
        when {
            frontApp == interruption.packageName -> unconfirmedChecks = 0
            frontApp != null || !screenIsOn() -> finishInterruption(interruption, Choice.Leave)
            ++unconfirmedChecks >= MAX_UNCONFIRMED_CHECKS -> removeCover()
        }
        return shown != null
    }

    /** The cover never has the focus, so the focused window belongs to the app below it. */
    private fun appInFront(): String? {
        forgetOldAnswers()
        return windows.find { it.isFocused && it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            ?.root?.packageName?.toString()
    }

    /** Android remembers earlier answers, and only clears them for events from the chosen apps. */
    private fun forgetOldAnswers() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) clearCache() else serviceInfo = serviceInfo
    }

    private suspend fun removeCover() {
        shown = null
        withContext(Dispatchers.Main) { overlay.hide() }
    }

    private suspend fun finishInterruption(interruption: Interruption, choice: Choice) {
        if (shown != interruption) return // Already finished, for example by tapping twice.
        removeCover()
        policy.answered(interruption.packageName, choice, System.currentTimeMillis())
        if (choice == Choice.Emergency) {
            app.settingsStore.update {
                it.copy(pausedUntil = System.currentTimeMillis() + it.emergencyMinutes * 60_000L)
            }
        }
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
        const val MAX_UNCONFIRMED_CHECKS = 3
    }
}
```

### `InterruptionPolicy.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/blocking`

```kotlin
package com.smartfocus.ai.blocking

import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.data.settings.UnsureResponse

/**
 * The screens that can cover an app. The first three are about what you are watching. [Focus] and
 * [Limit] follow rules that you set yourself, so they need no judgement and no waiting time.
 */
enum class InterruptionType { Warning, Block, Question, Focus, Limit }

/** What you chose, or did, when you were interrupted. */
enum class Choice { Leave, Continue, Useful, Emergency }

/** The rules you set that are in force at this moment. */
data class ActiveRules(
    /** The end of the current focus time, in milliseconds, or null outside focus time. */
    val focusUntil: Long? = null,
    /** The daily limit in minutes that you have used up, or null. */
    val reachedLimit: Int? = null,
)

/** Asks the service to cover the app. */
data class Interruption(
    val packageName: String,
    val type: InterruptionType,
    /** How long the distraction has lasted. */
    val distractedMillis: Long = 0,
    val rules: ActiveRules = ActiveRules(),
)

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
        rules: ActiveRules = ActiveRules(),
    ): Interruption? {
        if (time < settings.pausedUntil) return null
        if (rules.focusUntil != null && (settings.focusBlocksWholeApps || isDistracting(kind, verdict))) {
            return Interruption(packageName, InterruptionType.Focus, rules = rules)
        }
        if (rules.reachedLimit != null) return Interruption(packageName, InterruptionType.Limit, rules = rules)

        val type = interruptionFor(kind, verdict, settings) ?: return null
        val state = states.getOrPut(packageName) { AppState() }

        val away = time - state.lastSeen
        if (away > BREAK) state.distracted = 0
        if (away > VISIT_ENDS_AFTER) state.isUseful = false
        if (away in 0..MAX_GAP) state.distracted += away
        state.lastSeen = time

        val leftAlone = state.isUseful || time < state.quietUntil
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

    private fun isDistracting(kind: DetectionKind?, verdict: Verdict?) =
        verdict == Verdict.Entertainment || kind != null && verdict != Verdict.Learning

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

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/blocking`

```kotlin
package com.smartfocus.ai.blocking

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.formatDuration
import java.util.Date
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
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
        InterruptionType.Focus -> {
            val until = Date(interruption.rules.focusUntil ?: 0)
            val time = DateFormat.getTimeFormat(LocalContext.current).format(until)
            stringResource(R.string.focus_block_title) to stringResource(R.string.focus_block_message, time)
        }
        InterruptionType.Limit -> {
            val limit = formatDuration((interruption.rules.reachedLimit ?: 0).minutes)
            stringResource(R.string.limit_block_title) to stringResource(R.string.limit_block_message, limit)
        }
    }

    Surface(Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding() // Keeps the buttons clear of the status and navigation bars
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            Text(message, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 12.dp))
            Button(onClick = { onChoice(Choice.Leave) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.choice_leave))
            }
            if (interruption.type == InterruptionType.Warning || interruption.type == InterruptionType.Question) {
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

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data`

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
            database.focusDao().deleteSessions()
        }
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

    @Query(
        """
        SELECT COALESCE(SUM(endMillis - startMillis), 0) FROM detections
        WHERE date = :date AND kind = 'ShortVideos'
        """,
    )
    suspend fun shortVideoMillis(date: LocalDate): Long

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

### `FocusDao.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/db`

```kotlin
package com.smartfocus.ai.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "focus_sessions", indices = [Index("date")])
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val start: Long,
    val focusMinutes: Int,
    val breakMinutes: Int,
    val rounds: Int,
    /** When you ended it early, or null. */
    val endedAt: Long? = null,
)

/** [days] has one bit per weekday, starting with Monday. */
@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val days: Int,
    val startMinute: Int,
    val endMinute: Int,
    val enabled: Boolean,
)

/** The most time you allow yourself in one app per day. */
@Entity(tableName = "app_limits")
data class AppLimitEntity(@PrimaryKey val packageName: String, val minutes: Int)

@Dao
interface FocusDao {
    @Insert
    suspend fun addSession(session: FocusSessionEntity)

    @Query("SELECT * FROM focus_sessions ORDER BY start DESC LIMIT 1")
    fun latestSession(): Flow<FocusSessionEntity?>

    @Query("UPDATE focus_sessions SET endedAt = :time WHERE id = :id")
    suspend fun endSession(id: Long, time: Long)

    @Query("SELECT * FROM focus_sessions WHERE date BETWEEN :first AND :last")
    fun sessions(first: LocalDate, last: LocalDate): Flow<List<FocusSessionEntity>>

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteSessions()

    @Query("SELECT * FROM schedules ORDER BY startMinute")
    fun schedules(): Flow<List<ScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSchedule(schedule: ScheduleEntity)

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun deleteSchedule(id: Long)

    @Query("SELECT * FROM app_limits")
    fun limits(): Flow<List<AppLimitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setLimit(limit: AppLimitEntity)

    @Query("DELETE FROM app_limits WHERE packageName = :packageName")
    suspend fun removeLimit(packageName: String)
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
        FocusSessionEntity::class,
        ScheduleEntity::class,
        AppLimitEntity::class,
    ],
    version = 5,
    // Room adds the new tables and columns of each phase by itself and keeps your history.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
@TypeConverters(DateConverter::class)
abstract class SmartFocusDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao
    abstract fun detectionDao(): DetectionDao
    abstract fun interruptionDao(): InterruptionDao
    abstract fun focusDao(): FocusDao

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

    @Query(
        """
        SELECT COALESCE(SUM(endMillis - startMillis), 0) FROM sessions
        WHERE date = :date AND packageName = :packageName
        """,
    )
    suspend fun appTimeOn(date: LocalDate, packageName: String): Long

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

### `DetectionRepository.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/detection`

```kotlin
package com.smartfocus.ai.data.detection

import com.smartfocus.ai.data.db.DetectionDao
import com.smartfocus.ai.data.db.DetectionEntity
import com.smartfocus.ai.data.db.MonitoredDayEntity
import com.smartfocus.ai.data.db.WatchedAppEntity
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Stores what screen detection found, and which apps you allowed it to look at. */
class DetectionRepository(
    private val dao: DetectionDao,
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    fun watchedApps(): Flow<Set<String>> = dao.watchedApps().map { it.toSet() }

    suspend fun setWatched(packageName: String, watched: Boolean) {
        require(packageName in watchableApps)
        if (watched) dao.watch(WatchedAppEntity(packageName)) else dao.unwatch(packageName)
    }

    /** Remembers that detection was working today, so "0 found" can be told apart from "not measured". */
    suspend fun markMonitoredToday() = dao.addMonitoredDay(MonitoredDayEntity(LocalDate.now(clock())))

    suspend fun save(detection: Detection) = dao.add(
        DetectionEntity(
            date = Instant.ofEpochMilli(detection.start).atZone(clock().zone).toLocalDate(),
            packageName = detection.packageName,
            kind = detection.kind,
            startMillis = detection.start,
            endMillis = detection.end,
            swipes = detection.swipes,
            verdict = detection.verdict,
        ),
    )

    suspend fun addContentTime(packageName: String, learning: Long, entertainment: Long) =
        dao.addContentTime(LocalDate.now(clock()), packageName, learning, entertainment)

    suspend fun shortVideoMillisToday(): Long = dao.shortVideoMillis(LocalDate.now(clock()))

    /** What was found on one day, latest first. */
    fun detections(date: LocalDate): Flow<List<Detection>> = dao.detections(date).map { rows ->
        rows.map { Detection(it.packageName, it.kind, it.startMillis, it.endMillis, it.swipes, it.verdict) }
    }
}
```

### `FocusPlan.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/focus`

```kotlin
package com.smartfocus.ai.data.focus

import java.time.DayOfWeek
import java.time.LocalDateTime

/** One part of a focus session. */
data class FocusPhase(val isBreak: Boolean, val round: Int, val endsAt: Long)

/** A focus session: some rounds of focus, with a break between them. Times are in milliseconds. */
data class FocusPlan(val start: Long, val focusMinutes: Int, val breakMinutes: Int, val rounds: Int) {
    private val focus = focusMinutes * 60_000L
    private val pause = breakMinutes * 60_000L

    /** There is no break after the last round. */
    val end: Long = start + focus * rounds + pause * (rounds - 1)

    /** Returns null before the start and after the end. */
    fun phaseAt(time: Long): FocusPhase? {
        if (time !in start until end) return null
        val index = ((time - start) / (focus + pause)).toInt()
        val roundStart = start + index * (focus + pause)
        val focusEnd = roundStart + focus
        return if (time < focusEnd) FocusPhase(false, index + 1, focusEnd) else FocusPhase(true, index + 1, focusEnd + pause)
    }

    /** Focus time up to [time], without the breaks. */
    fun focusedUntil(time: Long): Long = (0 until rounds).sumOf { index ->
        val roundStart = start + index * (focus + pause)
        (time - roundStart).coerceIn(0, focus)
    }
}

/** A focus time that repeats every week. It may run past midnight. */
data class Schedule(
    val id: Long,
    val days: Set<DayOfWeek>,
    val startMinute: Int,
    val endMinute: Int,
    val enabled: Boolean,
) {
    /** When the focus time that is running at [now] ends, or null when none is running. */
    fun runningUntil(now: LocalDateTime): LocalDateTime? {
        if (!enabled || startMinute == endMinute) return null
        return listOf(now.toLocalDate(), now.toLocalDate().minusDays(1))
            .filter { it.dayOfWeek in days }
            .firstNotNullOfOrNull { date ->
                val start = date.atStartOfDay().plusMinutes(startMinute.toLong())
                val endDate = if (endMinute > startMinute) date else date.plusDays(1)
                val end = endDate.atStartOfDay().plusMinutes(endMinute.toLong())
                end.takeIf { now >= start && now < end }
            }
    }
}
```

### `FocusRepository.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/focus`

```kotlin
package com.smartfocus.ai.data.focus

import com.smartfocus.ai.data.db.AppLimitEntity
import com.smartfocus.ai.data.db.FocusDao
import com.smartfocus.ai.data.db.FocusSessionEntity
import com.smartfocus.ai.data.db.ScheduleEntity
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val FocusSessionEntity.plan: FocusPlan get() = FocusPlan(start, focusMinutes, breakMinutes, rounds)

/** Your focus sessions, weekly focus times and daily limits. */
class FocusRepository(
    private val dao: FocusDao,
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    /** The session that was started last, unless you ended it. It can be over: ask the plan. */
    fun currentPlan(): Flow<FocusPlan?> = dao.latestSession().map { it?.takeIf { it.endedAt == null }?.plan }

    suspend fun start(focusMinutes: Int, breakMinutes: Int, rounds: Int): FocusPlan {
        endNow()
        val clock = clock()
        val session = FocusSessionEntity(
            date = LocalDate.now(clock),
            start = clock.millis(),
            focusMinutes = focusMinutes,
            breakMinutes = breakMinutes,
            rounds = rounds,
        )
        dao.addSession(session)
        return session.plan
    }

    suspend fun endNow() {
        val latest = dao.latestSession().first() ?: return
        val now = clock().millis()
        if (latest.endedAt == null && now < latest.plan.end) dao.endSession(latest.id, now)
    }

    fun schedules(): Flow<List<Schedule>> = dao.schedules().map { rows ->
        rows.map { row ->
            val days = DayOfWeek.entries.filter { row.days and (1 shl it.ordinal) != 0 }.toSet()
            Schedule(row.id, days, row.startMinute, row.endMinute, row.enabled)
        }
    }

    /** An id of 0 adds a new one. */
    suspend fun saveSchedule(schedule: Schedule) = dao.saveSchedule(
        ScheduleEntity(
            id = schedule.id,
            days = schedule.days.sumOf { 1 shl it.ordinal },
            startMinute = schedule.startMinute,
            endMinute = schedule.endMinute,
            enabled = schedule.enabled,
        ),
    )

    suspend fun deleteSchedule(id: Long) = dao.deleteSchedule(id)

    /** Minutes per day, by app. */
    fun limits(): Flow<Map<String, Int>> = dao.limits().map { rows -> rows.associate { it.packageName to it.minutes } }

    /** Null removes the limit. */
    suspend fun setLimit(packageName: String, minutes: Int?) =
        if (minutes == null) dao.removeLimit(packageName) else dao.setLimit(AppLimitEntity(packageName, minutes))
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
    /** During focus time: true blocks the chosen apps completely, false only distracting content. */
    val focusBlocksWholeApps: Boolean = true,
    /** The most short-video time per day in all apps together, or null for no limit. */
    val shortVideoLimitMinutes: Int? = null,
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
            saved[FOCUS_BLOCKS_WHOLE_APPS] = new.focusBlocksWholeApps
            val limit = new.shortVideoLimitMinutes
            if (limit == null) saved.remove(SHORT_VIDEO_LIMIT) else saved[SHORT_VIDEO_LIMIT] = limit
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
            focusBlocksWholeApps = saved[FOCUS_BLOCKS_WHOLE_APPS] ?: default.focusBlocksWholeApps,
            shortVideoLimitMinutes = saved[SHORT_VIDEO_LIMIT],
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
        val FOCUS_BLOCKS_WHOLE_APPS = booleanPreferencesKey("focus_blocks_whole_apps")
        val SHORT_VIDEO_LIMIT = intPreferencesKey("short_video_limit")
    }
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
import com.smartfocus.ai.data.db.FocusDao
import com.smartfocus.ai.data.db.InterruptionDao
import com.smartfocus.ai.data.db.SessionEntity
import com.smartfocus.ai.data.db.UsageDao
import com.smartfocus.ai.data.focus.plan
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
    private val focusDao: FocusDao,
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
            focusDao.sessions(first, today),
        ) { rows, content, monitoredDays, interruptions, focusSessions ->
            val now = clock().millis()
            val focused = focusSessions.groupBy { it.date }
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
                    focusTime = focused[date]?.sumOf { it.plan.focusedUntil(it.endedAt ?: now) }?.milliseconds,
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

    /** Time spent in one app today, up to the last [sync]. */
    suspend fun timeToday(packageName: String): Duration =
        dao.appTimeOn(today(), packageName).milliseconds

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

### `FocusScreen.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/focus`

```kotlin
package com.smartfocus.ai.ui.focus

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.focus.Schedule
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.ui.components.SectionCard
import kotlinx.coroutines.delay

/** What the Focus screen can ask for. Kept together, because there are many. */
data class FocusActions(
    val start: (focusMinutes: Int, breakMinutes: Int, rounds: Int) -> Unit = { _, _, _ -> },
    val end: () -> Unit = {},
    val saveSchedule: (Schedule) -> Unit = {},
    val deleteSchedule: (Long) -> Unit = {},
    val setLimit: (packageName: String, minutes: Int?) -> Unit = { _, _ -> },
    val changeSettings: ((AppSettings) -> AppSettings) -> Unit = {},
    val openSettings: () -> Unit = {},
)

@Composable
fun FocusScreen(
    onOpenSettings: () -> Unit,
    viewModel: FocusViewModel = viewModel(factory = FocusViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    // The session starts whatever you answer. Without permission it just ends silently.
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val actions = FocusActions(
        start = { focus, pause, rounds ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            viewModel.start(focus, pause, rounds)
        },
        end = viewModel::end,
        saveSchedule = viewModel::saveSchedule,
        deleteSchedule = viewModel::deleteSchedule,
        setLimit = viewModel::setLimit,
        changeSettings = viewModel::changeSettings,
        openSettings = onOpenSettings,
    )

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state?.plan) {
        now = System.currentTimeMillis()
        // The clock only runs while there is something to count.
        while (state?.plan?.let { now < it.end } == true) {
            delay(1_000 - now % 1_000)
            now = System.currentTimeMillis()
        }
    }
    state?.let { FocusContent(it, now, actions) }
}

@Composable
internal fun FocusContent(state: FocusUiState, now: Long, actions: FocusActions) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (!state.canBlock) CannotBlockCard(actions.openSettings, Modifier.fillMaxWidth())
        val phase = state.plan?.phaseAt(now)
        if (state.plan != null && phase != null) {
            RunningSessionCard(state.plan, phase, now, actions.end, Modifier.fillMaxWidth())
        } else {
            NewSessionCard(actions.start, Modifier.fillMaxWidth())
        }
        FocusRulesCard(state.settings, actions.changeSettings, Modifier.fillMaxWidth())
        SchedulesCard(state.schedules, actions.saveSchedule, actions.deleteSchedule, Modifier.fillMaxWidth())
        LimitsCard(state, actions.setLimit, actions.changeSettings, Modifier.fillMaxWidth())
    }
}

@Composable
private fun CannotBlockCard(onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Text(stringResource(R.string.focus_cannot_block), style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text(stringResource(R.string.focus_open_settings))
        }
    }
}
```

### `FocusViewModel.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/focus`

```kotlin
package com.smartfocus.ai.ui.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.focus.FocusPlan
import com.smartfocus.ai.data.focus.FocusRepository
import com.smartfocus.ai.data.focus.Schedule
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.SettingsStore
import com.smartfocus.ai.data.usage.AppCatalog
import com.smartfocus.ai.work.FocusNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** An app that can have a daily limit. [limitMinutes] is null when it has none. */
data class LimitedApp(val packageName: String, val label: String, val limitMinutes: Int?)

data class FocusUiState(
    /** The session that was started last. It may already be over. */
    val plan: FocusPlan?,
    val schedules: List<Schedule>,
    val apps: List<LimitedApp>,
    val settings: AppSettings,
    /** False when nothing can be blocked, because detection is off or no app is chosen. */
    val canBlock: Boolean,
)

/** Prepares the Focus screen and carries out what you choose there. */
class FocusViewModel(
    private val repository: FocusRepository,
    detectionRepository: DetectionRepository,
    private val screenAccess: ScreenAccess,
    catalog: AppCatalog,
    private val settingsStore: SettingsStore,
    private val onSessionStarted: (FocusPlan) -> Unit,
    private val onSessionEnded: () -> Unit,
) : ViewModel() {
    private val detectionIsOn = MutableStateFlow(screenAccess.isGranted())

    private val apps = combine(detectionRepository.watchedApps(), repository.limits()) { watched, limits ->
        watched.mapNotNull(catalog::find)
            .map { LimitedApp(it.packageName, it.label, limits[it.packageName]) }
            .sortedBy { it.label.lowercase() }
    }

    val uiState: StateFlow<FocusUiState?> = combine(
        repository.currentPlan(),
        repository.schedules(),
        apps,
        settingsStore.settings,
        detectionIsOn,
    ) { plan, schedules, apps, settings, isOn ->
        FocusUiState(plan, schedules, apps, settings, canBlock = isOn && apps.isNotEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    fun refresh() {
        detectionIsOn.value = screenAccess.isGranted()
    }

    fun start(focusMinutes: Int, breakMinutes: Int, rounds: Int) {
        viewModelScope.launch { onSessionStarted(repository.start(focusMinutes, breakMinutes, rounds)) }
    }

    fun end() {
        viewModelScope.launch {
            repository.endNow()
            onSessionEnded()
        }
    }

    fun saveSchedule(schedule: Schedule) {
        viewModelScope.launch { repository.saveSchedule(schedule) }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch { repository.deleteSchedule(id) }
    }

    fun setLimit(packageName: String, minutes: Int?) {
        viewModelScope.launch { repository.setLimit(packageName, minutes) }
    }

    fun changeSettings(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.update(change) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                FocusViewModel(
                    repository = app.focusRepository,
                    detectionRepository = app.detectionRepository,
                    screenAccess = app.screenAccess,
                    catalog = app.appCatalog,
                    settingsStore = app.settingsStore,
                    onSessionStarted = {
                        FocusNotifier.cancel(app)
                        FocusNotifier.scheduleNext(app, it)
                    },
                    onSessionEnded = { FocusNotifier.cancel(app) },
                )
            }
        }
    }
}
```

### `LimitsCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/focus`

```kotlin
package com.smartfocus.ai.ui.focus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.ui.components.OptionChips
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import kotlin.time.Duration.Companion.minutes

private val limitOptions = listOf(null, 10, 15, 30, 45, 60, 90, 120)

/** The limit that is being changed. */
private class Editing(val label: String, val minutes: Int?, val onSave: (Int?) -> Unit)

/** The most time per day for short videos and for each chosen app. */
@Composable
fun LimitsCard(
    state: FocusUiState,
    onSetLimit: (packageName: String, minutes: Int?) -> Unit,
    onChangeSettings: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<Editing?>(null) }
    val shortVideos = stringResource(R.string.kind_short_videos)

    SectionCard(modifier) {
        Text(stringResource(R.string.limits_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.limits_help),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        LimitRow(shortVideos, state.settings.shortVideoLimitMinutes) {
            editing = Editing(shortVideos, state.settings.shortVideoLimitMinutes) { minutes ->
                onChangeSettings { it.copy(shortVideoLimitMinutes = minutes) }
            }
        }
        state.apps.forEach { app ->
            LimitRow(app.label, app.limitMinutes) {
                editing = Editing(app.label, app.limitMinutes) { onSetLimit(app.packageName, it) }
            }
        }
    }
    editing?.let { current ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.limit_for, current.label)) },
            text = {
                OptionChips(
                    title = stringResource(R.string.limit_per_day),
                    options = limitOptions,
                    selected = current.minutes,
                    label = { limitText(it) },
                    onSelect = {
                        current.onSave(it)
                        editing = null
                    },
                )
            },
            confirmButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun LimitRow(label: String, minutes: Int?, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(limitText(minutes), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun limitText(minutes: Int?): String =
    minutes?.let { formatDuration(it.minutes) } ?: stringResource(R.string.limit_none)
```

### `SchedulesCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/focus`

```kotlin
package com.smartfocus.ai.ui.focus

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.focus.Schedule
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.SettingSwitch
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** Focus times that repeat every week, for example study time on school days. */
@Composable
fun SchedulesCard(
    schedules: List<Schedule>,
    onSave: (Schedule) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var adding by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]

    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.schedules_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.schedules_help), style = MaterialTheme.typography.bodyMedium)
            schedules.forEach { schedule ->
                SettingSwitch(
                    title = stringResource(
                        R.string.session_times,
                        minuteText(schedule.startMinute),
                        minuteText(schedule.endMinute),
                    ),
                    description = DayOfWeek.entries.filter { it in schedule.days }
                        .joinToString { it.getDisplayName(TextStyle.SHORT, locale) },
                    checked = schedule.enabled,
                    onChange = { onSave(schedule.copy(enabled = it)) },
                )
                TextButton(onClick = { onDelete(schedule.id) }) { Text(stringResource(R.string.schedule_delete)) }
            }
            OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.schedule_add))
            }
        }
    }
    if (adding) {
        ScheduleDialog(
            onSave = {
                onSave(it)
                adding = false
            },
            onCancel = { adding = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleDialog(onSave: (Schedule) -> Unit, onCancel: () -> Unit) {
    val weekdays = DayOfWeek.entries.filter { it < DayOfWeek.SATURDAY }.toSet()
    var days by remember { mutableStateOf(weekdays) }
    val start = rememberTimePickerState(initialHour = 17, initialMinute = 0)
    val end = rememberTimePickerState(initialHour = 19, initialMinute = 0)
    val startMinute = start.hour * 60 + start.minute
    val endMinute = end.hour * 60 + end.minute
    val locale = LocalConfiguration.current.locales[0]

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.schedule_add)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            selected = day in days,
                            onClick = { days = if (day in days) days - day else days + day },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
                        )
                    }
                }
                Text(stringResource(R.string.schedule_from), style = MaterialTheme.typography.bodyLarge)
                TimeInput(start)
                Text(stringResource(R.string.schedule_to), style = MaterialTheme.typography.bodyLarge)
                TimeInput(end)
                if (endMinute < startMinute) {
                    Text(stringResource(R.string.schedule_overnight), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = days.isNotEmpty() && startMinute != endMinute,
                onClick = { onSave(Schedule(0, days, startMinute, endMinute, enabled = true)) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } },
    )
}

/** For example "5:00 PM" or "17:00", as set on the phone. */
@Composable
private fun minuteText(minuteOfDay: Int): String {
    val pattern = if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm a"
    val locale = LocalConfiguration.current.locales[0]
    return LocalTime.of(minuteOfDay / 60, minuteOfDay % 60).format(DateTimeFormatter.ofPattern(pattern, locale))
}
```

### `SessionCards.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/focus`

```kotlin
package com.smartfocus.ai.ui.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.focus.FocusPhase
import com.smartfocus.ai.data.focus.FocusPlan
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.ui.components.OptionChips
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import kotlin.time.Duration.Companion.minutes

@Composable
fun NewSessionCard(onStart: (focusMinutes: Int, breakMinutes: Int, rounds: Int) -> Unit, modifier: Modifier = Modifier) {
    var focus by rememberSaveable { mutableIntStateOf(25) }
    var pause by rememberSaveable { mutableIntStateOf(5) }
    var rounds by rememberSaveable { mutableIntStateOf(1) }

    SectionCard(modifier) {
        Text(stringResource(R.string.focus_new), style = MaterialTheme.typography.titleMedium)
        OptionChips(
            title = stringResource(R.string.focus_length),
            options = listOf(15, 25, 45, 60, 90),
            selected = focus,
            label = { formatDuration(it.minutes) },
            onSelect = { focus = it },
        )
        OptionChips(
            title = stringResource(R.string.focus_rounds),
            options = listOf(1, 2, 3, 4),
            selected = rounds,
            label = { it.toString() },
            onSelect = { rounds = it },
        )
        if (rounds > 1) {
            OptionChips(
                title = stringResource(R.string.focus_break),
                options = listOf(5, 10, 15),
                selected = pause,
                label = { formatDuration(it.minutes) },
                onSelect = { pause = it },
            )
        }
        Button(onClick = { onStart(focus, pause, rounds) }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text(stringResource(R.string.focus_start))
        }
    }
}

@Composable
fun RunningSessionCard(plan: FocusPlan, phase: FocusPhase, now: Long, onEnd: () -> Unit, modifier: Modifier = Modifier) {
    var asking by rememberSaveable { mutableStateOf(false) }
    val length = (if (phase.isBreak) plan.breakMinutes else plan.focusMinutes) * 60_000L
    val left = phase.endsAt - now

    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(if (phase.isBreak) R.string.focus_on_break else R.string.focus_running),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(clockText(left), style = MaterialTheme.typography.displayLarge)
            LinearProgressIndicator(progress = { 1f - left.toFloat() / length }, modifier = Modifier.fillMaxWidth())
            if (plan.rounds > 1) {
                Text(
                    text = stringResource(R.string.focus_round, phase.round, plan.rounds),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            OutlinedButton(onClick = { asking = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.focus_end))
            }
        }
    }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.focus_end_question)) },
            text = { Text(stringResource(R.string.focus_end_note)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        asking = false
                        onEnd()
                    },
                ) { Text(stringResource(R.string.focus_end)) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text(stringResource(R.string.focus_keep_going)) }
            },
        )
    }
}

/** For example "24:05". */
private fun clockText(millis: Long): String {
    val seconds = (millis + 999) / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
fun FocusRulesCard(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(modifier) {
        Text(stringResource(R.string.focus_rules), style = MaterialTheme.typography.titleMedium)
        OptionChips(
            title = stringResource(R.string.focus_rules_help),
            options = listOf(true, false),
            selected = settings.focusBlocksWholeApps,
            label = { stringResource(if (it) R.string.focus_blocks_apps else R.string.focus_blocks_content) },
            onSelect = { whole -> onChange { it.copy(focusBlocksWholeApps = whole) } },
        )
    }
}
```

### `SmartFocusNavHost.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/navigation`

```kotlin
package com.smartfocus.ai.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.smartfocus.ai.ui.assistant.AssistantScreen
import com.smartfocus.ai.ui.dashboard.DashboardScreen
import com.smartfocus.ai.ui.focus.FocusScreen
import com.smartfocus.ai.ui.monitoring.MonitoringScreen
import com.smartfocus.ai.ui.reports.ReportsScreen
import com.smartfocus.ai.ui.settings.SettingsScreen

/** Connects each route to the screen it opens. */
@Composable
fun SmartFocusNavHost(
    navController: NavHostController,
    onReviewApps: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.Dashboard.route,
        modifier = modifier,
    ) {
        composable(TopLevelDestination.Dashboard.route) { DashboardScreen(onReviewApps, onOpenSettings) }
        composable(TopLevelDestination.Assistant.route) { AssistantScreen() }
        composable(TopLevelDestination.Monitoring.route) { MonitoringScreen() }
        composable(TopLevelDestination.Focus.route) { FocusScreen(onOpenSettings) }
        composable(TopLevelDestination.Reports.route) { ReportsScreen() }
        composable(TopLevelDestination.Settings.route) { SettingsScreen() }
    }
}
```

### `FocusNotifier.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/work`

```kotlin
package com.smartfocus.ai.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smartfocus.ai.MainActivity
import com.smartfocus.ai.R
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.data.focus.FocusPlan
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

private const val WORK_NAME = "focus-phase-end"
private const val FOCUS_CHANNEL = "focus"
private const val FOCUS_NOTIFICATION = 1

/** Tells you when a focus round or break ends. Android may deliver it a little late. */
class FocusEndWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as SmartFocusApplication
        val plan = app.focusRepository.currentPlan().first() ?: return Result.success()
        val phase = plan.phaseAt(System.currentTimeMillis())
        val text = when {
            phase == null -> R.string.focus_done
            phase.isBreak -> R.string.focus_break_started
            else -> R.string.focus_round_started
        }
        notify(app, FOCUS_CHANNEL, R.string.channel_focus, FOCUS_NOTIFICATION, app.getString(text))
        if (phase != null) FocusNotifier.scheduleNext(app, plan)
        return Result.success()
    }
}

object FocusNotifier {
    fun scheduleNext(context: Context, plan: FocusPlan) {
        val now = System.currentTimeMillis()
        val phase = plan.phaseAt(now) ?: return
        val request = OneTimeWorkRequestBuilder<FocusEndWorker>()
            .setInitialDelay(phase.endsAt - now + 500, TimeUnit.MILLISECONDS)
            .build()
        // Called from the worker itself too, so the new request must not cancel the running one.
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}

/** Shows a notification that opens the app, if you allowed notifications. */
internal fun notify(context: Context, channel: String, channelName: Int, id: Int, text: String) {
    val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    if (!allowed) return

    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(channel, context.getString(channelName), NotificationManager.IMPORTANCE_DEFAULT),
    )
    val open = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_nav_focus)
        .setContentTitle(context.getString(R.string.app_name))
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    manager.notify(id, notification)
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
    <string name="save">Save</string>
    <string name="focus_cannot_block">Focus sessions are timed, but nothing can be blocked yet. Choose apps and turn on detection first.</string>
    <string name="focus_open_settings">Open SmartFocus settings</string>
    <string name="focus_new">Start a focus session</string>
    <string name="focus_length">Focus for</string>
    <string name="focus_rounds">Rounds</string>
    <string name="focus_break">Break between rounds</string>
    <string name="focus_start">Start focusing</string>
    <string name="focus_running">Focus time</string>
    <string name="focus_on_break">Break</string>
    <string name="focus_round">Round %1$d of %2$d</string>
    <string name="focus_end">End session</string>
    <string name="focus_end_question">End this session?</string>
    <string name="focus_end_note">The time until now still counts.</string>
    <string name="focus_keep_going">Keep going</string>
    <string name="focus_rules">During focus time</string>
    <string name="focus_rules_help">What SmartFocus blocks</string>
    <string name="focus_blocks_apps">All chosen apps</string>
    <string name="focus_blocks_content">Only distracting content</string>
    <string name="focus_done">Focus session finished. Well done!</string>
    <string name="focus_break_started">Round finished. Take a break.</string>
    <string name="focus_round_started">The break is over. Time to focus.</string>
    <string name="channel_focus">Focus sessions</string>
    <string name="schedules_title">Weekly focus times</string>
    <string name="schedules_help">In these hours SmartFocus blocks by itself, for example during study time.</string>
    <string name="schedule_add">Add a focus time</string>
    <string name="schedule_delete">Delete this time</string>
    <string name="schedule_from">From</string>
    <string name="schedule_to">To</string>
    <string name="schedule_overnight">This ends the next morning.</string>
    <string name="limits_title">Daily limits</string>
    <string name="limits_help">When a limit is used up, SmartFocus covers the app until midnight. App limits need Usage Access.</string>
    <string name="limit_for">Limit for %1$s</string>
    <string name="limit_per_day">Most time per day</string>
    <string name="limit_none">No limit</string>
    <string name="focus_block_title">It is focus time</string>
    <string name="focus_block_message">You planned to focus until %1$s. This can wait.</string>
    <string name="limit_block_title">That was enough for today</string>
    <string name="limit_block_message">You have used up your limit of %1$s. It starts again at midnight.</string>
</resources>
```

### `accessibility_service.xml`

**Changed** · Folder: `app/src/main/res/xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- packageNames starts with SmartFocus itself. The service replaces it with the apps you choose. -->
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowStateChanged|typeWindowContentChanged|typeViewScrolled"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagReportViewIds|flagRetrieveInteractiveWindows"
    android:canRetrieveWindowContent="true"
    android:description="@string/accessibility_description"
    android:notificationTimeout="200"
    android:packageNames="com.smartfocus.ai"
    android:summary="@string/accessibility_summary" />
```

### `NavigationTest.kt`

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai`

```kotlin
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
        TopLevelDestination.Assistant to R.string.placeholder_assistant,
        TopLevelDestination.Monitoring to R.string.title_monitoring,
        TopLevelDestination.Focus to R.string.title_focus,
        TopLevelDestination.Reports to R.string.placeholder_reports,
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
```

### `InterruptionPolicyTest.kt`

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai/blocking`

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
    fun anEmergencyPausesEverythingAndTheWaitStartsAfterIt() {
        assertEquals(360, firstInterruption(Verdict.Entertainment, 0..900, block.copy(pausedUntil = 300_000))?.first)
    }

    @Test
    fun interruptionsCanBeTurnedOff() {
        assertNull(firstInterruption(Verdict.Entertainment, 0..900, AppSettings(distractionResponse = DistractionResponse.Nothing)))
    }

    private fun withRules(rules: ActiveRules, verdict: Verdict?, settings: AppSettings = block, isVideo: Boolean = true) =
        policy.check("app", ShortVideos.takeIf { isVideo }, verdict, 0, settings, rules)?.type

    @Test
    fun focusTimeBlocksAtOnce() {
        val focus = ActiveRules(focusUntil = 1_000)
        assertEquals(InterruptionType.Focus, withRules(focus, Verdict.Learning, isVideo = false))
        assertNull(withRules(focus, null, block.copy(pausedUntil = 1)))

        val contentOnly = AppSettings(focusBlocksWholeApps = false)
        assertNull(withRules(focus, Verdict.Learning, contentOnly))
        assertNull(withRules(focus, null, contentOnly, isVideo = false))
        assertEquals(InterruptionType.Focus, withRules(focus, Verdict.Unsure, contentOnly))
    }

    @Test
    fun aUsedUpLimitBlocksAtOnce() {
        assertEquals(InterruptionType.Limit, withRules(ActiveRules(reachedLimit = 30), Verdict.Learning))
    }
}
```

### `FocusPlanTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/data/focus`

```kotlin
package com.smartfocus.ai.data.focus

import java.time.DayOfWeek
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusPlanTest {
    private val minute = 60_000L
    private val plan = FocusPlan(start = 0, focusMinutes = 25, breakMinutes = 5, rounds = 2)

    @Test
    fun roundsAndBreaksFollowEachOther() {
        assertEquals(FocusPhase(false, 1, 25 * minute), plan.phaseAt(0))
        assertEquals(FocusPhase(true, 1, 30 * minute), plan.phaseAt(25 * minute))
        assertEquals(FocusPhase(false, 2, 55 * minute), plan.phaseAt(30 * minute))
        assertNull(plan.phaseAt(55 * minute))
        assertNull(plan.phaseAt(-1))
    }

    @Test
    fun breaksAreNotFocusTime() {
        assertEquals(25 * minute, plan.focusedUntil(28 * minute))
        assertEquals(35 * minute, plan.focusedUntil(40 * minute))
        assertEquals(50 * minute, plan.focusedUntil(900 * minute))
    }

    @Test
    fun aWeeklyTimeRunsOnlyOnItsDays() {
        val study = Schedule(1, setOf(DayOfWeek.MONDAY), 17 * 60, 19 * 60, enabled = true)
        val monday = LocalDateTime.of(2026, 1, 5, 18, 0)
        assertEquals(monday.withHour(19), study.runningUntil(monday))
        assertNull(study.runningUntil(monday.withHour(19)))
        assertNull(study.runningUntil(monday.plusDays(1)))
        assertNull(study.copy(enabled = false).runningUntil(monday))
    }

    @Test
    fun aWeeklyTimeCanRunPastMidnight() {
        val night = Schedule(1, setOf(DayOfWeek.MONDAY), 22 * 60, 6 * 60, enabled = true)
        val tuesdayMorning = LocalDateTime.of(2026, 1, 6, 6, 0)
        assertEquals(tuesdayMorning, night.runningUntil(LocalDateTime.of(2026, 1, 5, 23, 0)))
        assertEquals(tuesdayMorning, night.runningUntil(LocalDateTime.of(2026, 1, 6, 2, 0)))
        assertNull(night.runningUntil(LocalDateTime.of(2026, 1, 5, 2, 0)))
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
import com.smartfocus.ai.data.focus.FocusRepository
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
        focusDao = database.focusDao(),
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

    @Test
    fun focusTimeStopsWhenASessionIsEndedEarly() = runBlocking {
        val focus = FocusRepository(database.focusDao()) { Clock.fixed(Instant.ofEpochMilli(now), zone) }
        focus.start(focusMinutes = 25, breakMinutes = 5, rounds = 2)
        now += 10.minutes.inWholeMilliseconds
        focus.endNow()
        now += 60.minutes.inWholeMilliseconds
        assertEquals(null, focus.currentPlan().first())
        assertEquals(10.minutes, repository.lastSevenDays().first().last().focusTime)

        focus.start(focusMinutes = 15, breakMinutes = 5, rounds = 1)
        now += 60.minutes.inWholeMilliseconds
        assertEquals(25.minutes, repository.lastSevenDays().first().last().focusTime)
    }
}
```

### `FocusScreenTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/ui/focus`

```kotlin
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
```
