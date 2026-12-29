# Phase 4: Screen detection

SmartFocus can now recognise short videos, such as Shorts and Reels, and scrolling without a break. It records them. It does not interrupt you yet; that comes in Phase 6.

## 1. What was built

| Part | What it does |
|---|---|
| Settings screen | Explains screen detection, lets you choose apps, and opens the Android setting |
| Accessibility service | Checks the screen every two seconds while a chosen app is open |
| **Test it** card | Shows what was recognised and why, so you can check it on your phone |
| Dashboard | Two new tiles: short-video time and distractions detected |
| App Monitoring, **History** | Lists each distraction with its times |

### How short videos are recognised

Any one of these is enough:

1. **The video player.** YouTube and Instagram use internal names for the parts of their Shorts and Reels players.
2. **The selected tab.** A tab named Shorts, Reels or Spotlight is selected, and one item fills the screen.
3. **Your swipes.** One item fills the screen and you swiped up at least three times in a minute. This works even when the names are unknown.

**Continuous scrolling** means at least 10 swipes over at least one minute, with no rest longer than 20 seconds.

A distraction shorter than 10 seconds is ignored, and leaving for less than 10 seconds does not split one into two.

### What it cannot do

- **YouTube, Instagram and the others change their apps often.** An update can break the first method. The player names come from open-source projects and were not tested with the real apps, so please use the test in section 4.
- **It cannot tell a useful Short from a useless one.** That is Phase 5. For the same reason, short videos do not change your discipline score yet.
- **The second method needs English tab names.** The other two work in any language.
- **Full-screen photos or stories** that you swipe up through can be mistaken for short videos.

## 2. Privacy

The accessibility permission is powerful, so SmartFocus limits itself:

| Limit | How it is done |
|---|---|
| Only apps you choose | Android is told to send events from those apps only. No app is chosen for you. |
| No banking or messaging apps | Only the 13 apps in `WatchableApps.kt` can be chosen. |
| No passwords or typing | Password fields and text boxes are skipped. |
| No text is saved | Tab names are compared with a short list and forgotten. The database has no column for screen text. |
| No screenshots | The service does not ask Android for that ability. |
| Nothing leaves the phone | The app has no internet permission. |

While a chosen app is open, the service also asks Android which app is in front, to notice when you leave.

## 3. Set it up

First update the project. You do not need to paste any code. If you have not changed the Phase 3 code, close the project, rename the old folder as a backup, extract `SmartFocusAI-Phase4.zip` in the same place, open it and press **Run**. Your history is kept. If you did change the code, use the files in section 7.

Then, on the phone:

1. In SmartFocus, tap the gear icon.
2. Under **Choose apps**, turn on the apps to watch.
3. Tap **Open accessibility settings**.
4. Open **Installed apps** or **Downloaded apps**, choose **SmartFocus AI** and turn it on.
5. Android warns that the app can see the screen. Read it, and allow it if you agree.

**If the switch is grey or Android says "Restricted setting":** open **Settings > Apps > SmartFocus AI**, tap **⋮**, choose **Allow restricted settings**, and try again. This happens when you install from the APK file.

**If your phone uses Android's Advanced Protection,** it may refuse this permission to apps like SmartFocus.

## 4. Test it on your phone

This matters more than in earlier phases, because only your phone has the real apps.

- [ ] Watch four or five Shorts for at least 20 seconds, then open SmartFocus > gear icon > **Test it**. It should say **Short videos**.
- [ ] Do the same with Reels.
- [ ] Watch a normal YouTube video. It should say **Nothing distracting found**.
- [ ] Look through Instagram Stories and your profile. They should not count as short videos.
- [ ] Scroll a feed for over a minute. It should say **Continuous scrolling**.
- [ ] Open **Apps > History**: the distractions are listed. The dashboard shows the two new tiles.

If a result is wrong, go back to **Test it** straight away, tap **Copy technical details** and paste them into our chat. They contain app versions and names of screen parts, not your content.

## 5. Dependencies and permissions

There are no new libraries.

| Permission | Who grants it | Why |
|---|---|---|
| Accessibility service | You, in Android settings | To see the layout of the screen in the apps you choose |

`BIND_ACCESSIBILITY_SERVICE` in the manifest is not a request. It makes sure that only Android can start the service.

If you ever want to publish on Google Play, this permission needs a special declaration and Google may refuse it. For personal use this does not matter.

## 6. Common errors

| Problem | Solution |
|---|---|
| **Open accessibility settings** is grey | Choose at least one app first. |
| None of the supported apps is listed | They are not installed, or are in a separate work profile. |
| Detection turns itself off | Set SmartFocus to **Unrestricted** in the phone's battery settings. Force-stopping the app also turns it off. |
| It is on in Android but finds nothing | Turn it off and on again in accessibility settings. This is often needed after installing a new version. |
| Detection is off just after restarting the phone | Android reconnects it by itself. Wait a minute. |
| The new dashboard tiles are missing | They appear on days when a chosen app was open while detection was on. |
| `A migration from 1 to 2 was required but not found` | Keep `app/schemas/`, including `1.json`, from the ZIP. |

## 7. New and changed files

Paths start from the `SmartFocusAI` folder. Also copy `app/schemas/` from the ZIP: Room needs it to upgrade the database.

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
        versionCode = 4
        versionName = "0.4.0"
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

### `SmartFocusApplication.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai`

```kotlin
package com.smartfocus.ai

import android.app.Application
import androidx.work.Configuration
import com.smartfocus.ai.accessibility.DetectionLog
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.data.db.SmartFocusDatabase
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.usage.AndroidAppCatalog
import com.smartfocus.ai.data.usage.AndroidUsageEventSource
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import com.smartfocus.ai.work.UsageSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Created once when the app starts. Holds the objects that several screens share. */
class SmartFocusApplication : Application(), Configuration.Provider {
    val usageAccess by lazy { UsageAccess(this) }

    val appCatalog by lazy { AndroidAppCatalog(this) }
    val screenAccess by lazy { ScreenAccess(this) }
    val detectionLog = DetectionLog()

    /** For short tasks that must finish even when the screen or service that began them closes. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database by lazy { SmartFocusDatabase.create(this) }

    val detectionRepository by lazy { DetectionRepository(database.detectionDao()) }

    val usageRepository by lazy {
        UsageRepository(
            dao = database.usageDao(),
            detectionDao = database.detectionDao(),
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

### `DetectionLog.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import com.smartfocus.ai.data.detection.DetectionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One result shown in the "Test it" part of Settings. */
data class ScreenCheck(
    val time: Long,
    val snapshot: ScreenSnapshot,
    val kind: DetectionKind?,
    val evidence: Evidence?,
)

/** The latest results, so you can test detection. Kept in memory only, and gone when the app stops. */
class DetectionLog {
    private val _checks = MutableStateFlow<List<ScreenCheck>>(emptyList())

    /** Latest first. */
    val checks: StateFlow<List<ScreenCheck>> = _checks.asStateFlow()

    fun add(check: ScreenCheck) = _checks.update { earlier ->
        val last = earlier.firstOrNull()
        val sameResult = last != null && last.kind == check.kind && last.evidence == check.evidence &&
            last.snapshot.packageName == check.snapshot.packageName
        // A repeated result replaces the last one, but keeps the time at which it began.
        if (sameResult) listOf(check.copy(time = last.time)) + earlier.drop(1) else (listOf(check) + earlier).take(SIZE)
    }

    private companion object {
        const val SIZE = 8
    }
}
```

### `DetectionTracker.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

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
    }

    private var ongoing: Ongoing? = null

    /** The current run of swipes in one app, without long rests. */
    private val run = ArrayDeque<Long>()
    private var runPackage: String? = null
    private var lastMovement = 0L

    val isTracking: Boolean get() = ongoing != null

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
    fun observe(packageName: String?, kind: DetectionKind?, time: Long): Detection? {
        val current = ongoing
        val continues = current != null && current.packageName == packageName && current.kind == kind
        if (continues) {
            current.lastSeen = time
            return null
        }
        if (kind == null && current != null && time - current.lastSeen <= LEAVE_GRACE) return null

        val finished = finish()
        if (packageName != null && kind != null) {
            // Scrolling is only recognised after a while, so its start lies in the past.
            val isScrolling = kind == DetectionKind.ContinuousScrolling
            ongoing = Ongoing(packageName, kind, if (isScrolling) run.first() else time).apply {
                lastSeen = time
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
        return Detection(ended.packageName, ended.kind, ended.start, ended.lastSeen, ended.swipes)
    }
}
```

### `ScreenAccess.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/** Checks and opens the Accessibility setting, which only you can turn on. */
class ScreenAccess(private val context: Context) {

    fun isGranted(): Boolean =
        context.getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo?.serviceInfo?.packageName == context.packageName }

    companion object {
        fun openSettings(context: Context) =
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }
}
```

### `ScreenReader.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

/** Limits that keep reading fast, even on very complicated screens. */
private const val MAX_PARTS = 400
private const val MAX_DEPTH = 40

/** A part this tall, compared with the screen, counts as large. */
private const val LARGE = 0.5f
private const val FULL = 0.9f

/**
 * Looks through the visible parts of a screen and notes only what [ScreenSnapshot] describes.
 * Password fields and other text boxes are skipped completely.
 */
class ScreenReader {

    fun read(packageName: String, root: AccessibilityNodeInfo): ScreenSnapshot {
        val screenHeight = root.height()
        val largeParts = mutableSetOf<String>()
        var tabSelected = false
        var fullScreenPages = false
        var visited = 0

        fun visit(node: AccessibilityNodeInfo, depth: Int) {
            if (++visited > MAX_PARTS || depth > MAX_DEPTH) return
            if (!node.isVisibleToUser || node.isPassword || node.isEditable) return

            if (node.isSelected && (isShortVideoTab(node.text) || isShortVideoTab(node.contentDescription))) {
                tabSelected = true
            }
            if (node.height() >= screenHeight * LARGE) {
                node.viewIdResourceName?.let { largeParts += it.substringAfter(":id/") }
                if (node.showsFullScreenPages()) fullScreenPages = true
            }
            for (index in 0 until node.childCount) {
                node.getChild(index)?.let { visit(it, depth + 1) }
            }
        }

        visit(root, depth = 0)
        return ScreenSnapshot(packageName, largeParts, tabSelected, fullScreenPages)
    }

    /** A vertical list whose single visible item is as tall as the list itself. */
    private fun AccessibilityNodeInfo.showsFullScreenPages(): Boolean {
        val type = className?.toString().orEmpty()
        if (!isScrollable || LIST_TYPES.none { it in type }) return false
        // Swiping sideways between tabs also shows full-screen pages. Android's older ViewPager is
        // always sideways and gives no row information, so without information only lists count.
        val isVertical = collectionInfo?.let { it.rowCount >= it.columnCount } ?: ("ViewPager" !in type)
        if (!isVertical) return false
        return (0 until childCount).mapNotNull(::getChild)
            .any { it.isVisibleToUser && it.height() >= height() * FULL }
    }

    private fun AccessibilityNodeInfo.height(): Int = Rect().also(::getBoundsInScreen).height()

    private companion object {
        val LIST_TYPES = listOf("RecyclerView", "ViewPager", "ListView")
    }
}
```

### `ScreenSnapshot.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

/** The little that is noted about a screen. It exists only in memory and holds no other text. */
data class ScreenSnapshot(
    val packageName: String,
    /** Technical names of the large parts of the screen, such as "reel_recycler". */
    val largeParts: Set<String> = emptySet(),
    /** True when a tab named Shorts, Reels or similar is selected. */
    val shortVideoTabSelected: Boolean = false,
    /** True when one item of a vertical list fills the whole list, as in a short-video feed. */
    val fullScreenPages: Boolean = false,
)

/** Why a screen was recognised as a short-video feed. */
enum class Evidence { KnownScreen, SelectedTab, SwipePattern }

/** Swipes within the last minute that make full-screen pages count as a short-video feed. */
private const val SWIPES_FOR_PATTERN = 3

/**
 * Names used by the short-video players. They are internal to each app and can change with any
 * update, which is why the tab name and the swipe pattern are checked as well.
 *
 * In Instagram, "reel_viewer" is the Stories viewer, not Reels, so it is not listed.
 */
private val playerParts = mapOf(
    "com.google.android.youtube" to setOf(
        "reel_recycler",
        "reel_watch_player",
        "reel_player_page_container",
        "reel_watch_fragment_root",
        "shorts_player_container",
    ),
    "com.instagram.android" to setOf("clips_viewer_view_pager", "clips_viewer_container"),
)

/** Apps in which full-screen pages are always short videos. */
private val shortVideoApps = setOf(
    "com.zhiliaoapp.musically",
    "com.ss.android.ugc.trill",
    "in.mohalla.video",
)

/** Returns the reason a screen counts as a short-video feed, or null when it does not. */
fun ScreenSnapshot.shortVideoEvidence(recentSwipes: Int): Evidence? = when {
    playerParts[packageName].orEmpty().any { it in largeParts } -> Evidence.KnownScreen
    packageName in shortVideoApps && fullScreenPages -> Evidence.KnownScreen
    // Both are needed: an Instagram profile also has a Reels tab, but it shows a grid.
    shortVideoTabSelected && fullScreenPages -> Evidence.SelectedTab
    fullScreenPages && recentSwipes >= SWIPES_FOR_PATTERN -> Evidence.SwipePattern
    else -> null
}

private val tabNames = listOf("shorts", "reels", "spotlight")

/** Matches "Reels" and "Reels, tab 2 of 6", but not "Reels you may like". */
fun isShortVideoTab(label: CharSequence?): Boolean {
    val text = label?.toString()?.trim()?.lowercase() ?: return false
    return tabNames.any { text == it || text.startsWith("$it,") }
}
```

### `SmartFocusAccessibilityService.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.data.detection.Detection
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

    override fun onServiceConnected() {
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
    }

    /** Checks the screen once. Returns false when none of the chosen apps is in front. */
    private suspend fun check(time: Long): Boolean {
        val screenIsOn = getSystemService(PowerManager::class.java).isInteractive
        val root = if (screenIsOn) rootInActiveWindow else null
        val openApp = root?.packageName?.toString()?.takeIf { it in watchedApps }
        if (root == null || openApp == null) {
            save(tracker.observe(packageName = null, kind = null, time))
            return false
        }

        val snapshot = reader.read(openApp, root)
        val evidence = snapshot.shortVideoEvidence(tracker.recentSwipes(openApp, time))
        val kind = tracker.kindAt(openApp, time, isShortVideo = evidence != null)
        app.detectionLog.add(ScreenCheck(time, snapshot, kind, evidence))
        save(tracker.observe(openApp, kind, time))
        return true
    }

    private suspend fun save(detection: Detection?) {
        if (detection != null) app.detectionRepository.save(detection)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        // Saved in the app's own scope, because this service's scope ends here.
        tracker.finish()?.let { last -> app.scope.launch { app.detectionRepository.save(last) } }
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val CHECK_INTERVAL = 2_000L
    }
}
```

### `DetectionDao.kt`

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
    ],
    version = 2,
    // Room adds the Phase 4 tables by itself and keeps the history from Phase 3.
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(DateConverter::class)
abstract class SmartFocusDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao
    abstract fun detectionDao(): DetectionDao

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

### `Detection.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/detection`

```kotlin
package com.smartfocus.ai.data.detection

/** The two potentially distracting activities that Phase 4 can recognise. */
enum class DetectionKind { ShortVideos, ContinuousScrolling }

/** One finished stretch of a distracting activity. It holds no text from the screen. */
data class Detection(
    val packageName: String,
    val kind: DetectionKind,
    val start: Long,
    val end: Long,
    val swipes: Int,
)
```

### `DetectionRepository.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/detection`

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
        ),
    )

    /** What was found on one day, latest first. */
    fun detections(date: LocalDate): Flow<List<Detection>> = dao.detections(date).map { rows ->
        rows.map { Detection(it.packageName, it.kind, it.startMillis, it.endMillis, it.swipes) }
    }
}
```

### `WatchableApps.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/detection`

```kotlin
package com.smartfocus.ai.data.detection

/**
 * The only apps that screen detection can be turned on for. Banking, messaging and other private
 * apps are left out on purpose, so they cannot be chosen by mistake.
 */
val watchableApps: List<String> = listOf(
    "com.google.android.youtube",
    "com.instagram.android",
    "com.facebook.katana",
    "com.facebook.lite",
    "com.snapchat.android",
    "com.zhiliaoapp.musically", // TikTok
    "com.ss.android.ugc.trill", // TikTok in some countries
    "in.mohalla.video", // Moj
    "in.mohalla.sharechat",
    "com.twitter.android",
    "com.instagram.barcelona", // Threads
    "com.reddit.frontpage",
    "com.pinterest",
)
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
    /** The next two are null until the phase that measures them is built. */
    val focusTime: Duration? = null,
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
import com.smartfocus.ai.data.db.DetectionDao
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

/** Copies usage from Android into the app's own database, and gives it to the screens. */
class UsageRepository(
    private val dao: UsageDao,
    private val detectionDao: DetectionDao,
    private val eventSource: UsageEventSource,
    private val catalog: AppCatalog,
    private val hasAccess: () -> Boolean,
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    private val syncLock = Mutex()

    fun today(): LocalDate = LocalDate.now(clock())

    /** The last seven days, oldest first, ending today. Days without phone use are included. */
    fun lastSevenDays(): Flow<List<DayUsage>> {
        val today = today()
        val first = today.minusDays(VISIBLE_DAYS - 1)
        return combine(
            dao.timeByCategory(first, today),
            detectionDao.monitoredDays(first, today),
        ) { rows, monitoredDays ->
            val byDate = rows.groupBy { it.date }
            val detections = monitoredDays.associateBy { it.date }
            (0 until VISIBLE_DAYS).map { offset ->
                val date = first.plusDays(offset)
                DayUsage(
                    date = date,
                    timeByCategory = byDate[date].orEmpty().associate { it.category to it.millis.milliseconds },
                    distractionsDetected = detections[date]?.count,
                    shortVideoTime = detections[date]?.shortVideoMillis?.milliseconds,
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
            val from = first.startMillis(clock.zone) - LOOK_BACK.inWholeMilliseconds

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

### `UsageLabels.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import androidx.annotation.StringRes
import com.smartfocus.ai.R
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.UsageKind

@get:StringRes
val UsageKind.label: Int
    get() = when (this) {
        UsageKind.Productive -> R.string.kind_productive
        UsageKind.Neutral -> R.string.kind_neutral
        UsageKind.Unproductive -> R.string.kind_unproductive
    }

@get:StringRes
val DetectionKind.label: Int
    get() = when (this) {
        DetectionKind.ShortVideos -> R.string.kind_short_videos
        DetectionKind.ContinuousScrolling -> R.string.kind_continuous_scrolling
    }

@get:StringRes
val AppCategory.label: Int
    get() = when (this) {
        AppCategory.Educational -> R.string.category_educational
        AppCategory.Research -> R.string.category_research
        AppCategory.Productivity -> R.string.category_productivity
        AppCategory.Communication -> R.string.category_communication
        AppCategory.Entertainment -> R.string.category_entertainment
        AppCategory.SocialMedia -> R.string.category_social_media
        AppCategory.Unproductive -> R.string.category_unproductive
        AppCategory.Uncategorised -> R.string.category_uncategorised
    }
```

### `StatTiles.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration

/** The day's main numbers, two per row. Numbers that are not measured yet are left out. */
@Composable
fun StatTiles(day: DayUsage, modifier: Modifier = Modifier) {
    val tiles = listOfNotNull(
        R.string.stat_screen_time to formatDuration(day.screenTime),
        R.string.stat_productive to formatDuration(day.timeFor(UsageKind.Productive)),
        R.string.stat_unproductive to formatDuration(day.timeFor(UsageKind.Unproductive)),
        day.shortVideoTime?.let { R.string.stat_short_videos to formatDuration(it) },
        day.distractionsDetected?.let { R.string.stat_detected to it.toString() },
        day.focusTime?.let { R.string.stat_focus to formatDuration(it) },
        day.distractionsInterrupted?.let { R.string.stat_interrupted to it.toString() },
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(IntrinsicSize.Min),
            ) {
                row.forEach { (label, value) ->
                    // Merged so a screen reader reads the label and value together.
                    SectionCard(
                        Modifier.weight(1f).fillMaxHeight().semantics(mergeDescendants = true) {},
                    ) {
                        Text(
                            text = stringResource(label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
```

### `MonitoringScreen.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/monitoring`

```kotlin
package com.smartfocus.ai.ui.monitoring

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.AppUsage
import com.smartfocus.ai.ui.components.AppIcon
import com.smartfocus.ai.ui.components.UsageAccessCard
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.formatShortDate
import com.smartfocus.ai.ui.components.label
import java.time.LocalDate
import java.util.Date
import kotlin.time.Duration.Companion.milliseconds

/** The three ways to look at a day. */
enum class MonitoringView(@StringRes val label: Int) {
    Time(R.string.view_time),
    Opens(R.string.view_opens),
    History(R.string.view_history),
}

@Composable
fun MonitoringScreen(viewModel: MonitoringViewModel = viewModel(factory = MonitoringViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state?.let { MonitoringContent(it, viewModel::selectDay, viewModel::setCategory) }
}

@Composable
internal fun MonitoringContent(
    state: MonitoringUiState,
    onSelectDay: (LocalDate) -> Unit,
    onSetCategory: (packageName: String, AppCategory) -> Unit,
) {
    var view by rememberSaveable { mutableStateOf(MonitoringView.Time) }
    var editedPackage by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (!state.hasAccess) {
            item { UsageAccessCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) }
        }
        // Without access there may still be earlier history worth showing.
        if (state.hasAccess || state.apps.isNotEmpty()) {
            item { DayChips(state.days, state.selectedDate, onSelectDay) }
            item { ViewPicker(view, onSelect = { view = it }) }
            if (state.apps.isEmpty()) {
                item { Text(stringResource(R.string.no_usage), Modifier.padding(vertical = 24.dp)) }
            } else if (view == MonitoringView.History) {
                if (state.detections.isNotEmpty()) {
                    item { ListTitle(R.string.distractions_title) }
                    items(state.detections) { DetectionRow(it, labelOf(it.packageName, state.apps)) }
                    item { ListTitle(R.string.sessions_title) }
                }
                items(state.sessions) { TimeRow(it.packageName, it.label, it.start, it.end) }
            } else {
                item { Hint() }
                val apps = when (view) {
                    MonitoringView.Opens -> state.apps.sortedByDescending { it.opens }
                    else -> state.apps.sortedByDescending { it.time }
                }
                items(apps, key = { it.packageName }) { app ->
                    AppRow(app, onClick = { editedPackage = app.packageName })
                }
            }
        }
    }

    state.apps.find { it.packageName == editedPackage }?.let { app ->
        CategoryDialog(
            app = app,
            onSelect = { category ->
                onSetCategory(app.packageName, category)
                editedPackage = null
            },
            onDismiss = { editedPackage = null },
        )
    }
}

@Composable
private fun DayChips(days: List<LocalDate>, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(days) { day ->
            FilterChip(
                selected = day == selected,
                onClick = { onSelect(day) },
                label = { Text(if (day == days.first()) stringResource(R.string.today) else formatShortDate(day)) },
            )
        }
    }
}

@Composable
private fun ViewPicker(selected: MonitoringView, onSelect: (MonitoringView) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        MonitoringView.entries.forEachIndexed { index, view ->
            SegmentedButton(
                selected = view == selected,
                onClick = { onSelect(view) },
                shape = SegmentedButtonDefaults.itemShape(index, MonitoringView.entries.size),
                icon = {},
            ) {
                Text(stringResource(view.label))
            }
        }
    }
}

@Composable
private fun Hint() {
    Text(
        text = stringResource(R.string.category_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

@Composable
private fun AppRow(app: AppUsage, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.change_category), onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        AppIcon(app.packageName)
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(
                    R.string.app_details,
                    stringResource(app.category.label),
                    pluralStringResource(R.plurals.opened_times, app.opens, app.opens),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(formatDuration(app.time), style = MaterialTheme.typography.bodyLarge)
    }
}

/** The app may be missing from the list for a moment, until its use has been copied from Android. */
private fun labelOf(packageName: String, apps: List<AppUsage>): String =
    apps.find { it.packageName == packageName }?.label ?: packageName

@Composable
private fun ListTitle(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun DetectionRow(detection: Detection, appLabel: String) {
    val title = stringResource(R.string.app_details, stringResource(detection.kind.label), appLabel)
    TimeRow(detection.packageName, title, detection.start, detection.end)
}

/** A title with its start time, end time and length. */
@Composable
private fun TimeRow(packageName: String, title: String, start: Long, end: Long) {
    val timeFormat = DateFormat.getTimeFormat(LocalContext.current)
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        AppIcon(packageName)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(
                    R.string.session_times,
                    timeFormat.format(Date(start)),
                    timeFormat.format(Date(end)),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(formatDuration((end - start).milliseconds), style = MaterialTheme.typography.bodyLarge)
    }
}
```

### `MonitoringViewModel.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/monitoring`

```kotlin
package com.smartfocus.ai.ui.monitoring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.AppSession
import com.smartfocus.ai.data.usage.AppUsage
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import com.smartfocus.ai.data.usage.VISIBLE_DAYS
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MonitoringUiState(
    val hasAccess: Boolean,
    /** The days that can be chosen, latest first. */
    val days: List<LocalDate>,
    val selectedDate: LocalDate,
    val apps: List<AppUsage>,
    val sessions: List<AppSession>,
    val detections: List<Detection> = emptyList(),
)

class MonitoringViewModel(
    private val repository: UsageRepository,
    private val detectionRepository: DetectionRepository,
    private val usageAccess: UsageAccess,
) : ViewModel() {
    private val hasAccess = MutableStateFlow(usageAccess.isGranted())
    private val today = MutableStateFlow(repository.today())
    private val chosenDate = MutableStateFlow<LocalDate?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<MonitoringUiState?> =
        combine(hasAccess, today, chosenDate, ::Triple).flatMapLatest { (access, today, chosen) ->
            val days = (0 until VISIBLE_DAYS).map(today::minusDays)
            val date = chosen?.takeIf { it in days } ?: today
            combine(
                repository.appUsage(date),
                repository.sessions(date),
                detectionRepository.detections(date),
            ) { apps, sessions, detections ->
                MonitoringUiState(access, days, date, apps, sessions, detections)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    /** Called whenever the screen appears, including on return from Android settings. */
    fun refresh() {
        hasAccess.value = usageAccess.isGranted()
        today.value = repository.today()
        viewModelScope.launch { repository.sync() }
    }

    fun selectDay(date: LocalDate) {
        chosenDate.value = date
    }

    fun setCategory(packageName: String, category: AppCategory) {
        viewModelScope.launch { repository.setCategory(packageName, category) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                MonitoringViewModel(app.usageRepository, app.detectionRepository, app.usageAccess)
            }
        }
    }
}
```

### `DetectionCards.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/settings`

```kotlin
package com.smartfocus.ai.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.accessibility.Evidence
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.accessibility.ScreenCheck
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.ui.components.AppIcon
import com.smartfocus.ai.ui.components.SectionCard
import java.util.Date

/** Says what screen detection does and, just as clearly, what it does not do. */
@Composable
fun DetectionInfoCard(isOn: Boolean, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(if (isOn) R.string.detection_on else R.string.detection_off),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(stringResource(R.string.detection_what), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.detection_privacy), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun AppChoiceCard(
    apps: List<WatchableApp>,
    onSetWatched: (packageName: String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(modifier) {
        Text(stringResource(R.string.detection_step_apps), style = MaterialTheme.typography.titleMedium)
        if (apps.isEmpty()) {
            Text(stringResource(R.string.detection_no_apps), Modifier.padding(top = 8.dp))
        }
        apps.forEach { app ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(app.watched, role = Role.Switch) { onSetWatched(app.packageName, it) }
                    .heightIn(min = 56.dp),
            ) {
                AppIcon(app.packageName)
                Text(app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = app.watched, onCheckedChange = null)
            }
        }
    }
}

@Composable
fun TurnOnCard(isOn: Boolean, canTurnOn: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.detection_step_turn_on), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(if (isOn) R.string.detection_turn_off_help else R.string.detection_turn_on_help),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (isOn) {
                OutlinedButton(onClick = { ScreenAccess.openSettings(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.detection_open_settings))
                }
            } else {
                Button(
                    onClick = { ScreenAccess.openSettings(context) },
                    enabled = canTurnOn,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.detection_open_settings))
                }
            }
        }
    }
}

/** Lets you check on your own phone what was recognised, since these apps change often. */
@Composable
fun TestCard(state: SettingsUiState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val labels = state.apps.associate { it.packageName to it.label }

    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.test_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.test_help), style = MaterialTheme.typography.bodyMedium)
            state.checks.forEach { check ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = DateFormat.getTimeFormat(context).format(Date(check.time)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column {
                        val app = labels[check.snapshot.packageName] ?: check.snapshot.packageName
                        Text(app, style = MaterialTheme.typography.bodyMedium)
                        Text(resultText(check), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            if (state.checks.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.test_copy_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        val details = technicalDetails(state.checks) { packageName ->
                            runCatching { context.packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()
                        }
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("SmartFocus", details))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.test_copy))
                }
            }
        }
    }
}

@Composable
private fun resultText(check: ScreenCheck): String = when (check.kind) {
    null -> stringResource(R.string.result_nothing)
    DetectionKind.ContinuousScrolling -> stringResource(R.string.kind_continuous_scrolling)
    DetectionKind.ShortVideos -> stringResource(
        R.string.result_short_videos,
        stringResource(
            when (check.evidence) {
                Evidence.SelectedTab -> R.string.evidence_tab
                Evidence.SwipePattern -> R.string.evidence_swipes
                else -> R.string.evidence_screen
            },
        ),
    )
}

/** App versions and technical names of screen parts. It contains no text from the screen. */
internal fun technicalDetails(checks: List<ScreenCheck>, versionOf: (String) -> String?): String =
    checks.joinToString(separator = "\n\n", prefix = "Android ${Build.VERSION.RELEASE}\n\n") { check ->
        val screen = check.snapshot
        """
        ${screen.packageName} ${versionOf(screen.packageName)}
        result: ${check.kind}, evidence: ${check.evidence}
        tab: ${screen.shortVideoTabSelected}, pages: ${screen.fullScreenPages}
        parts: ${screen.largeParts.joinToString()}
        """.trimIndent()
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state?.let { SettingsContent(it, viewModel::setWatched) }
}

@Composable
internal fun SettingsContent(state: SettingsUiState, onSetWatched: (packageName: String, Boolean) -> Unit) {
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
        if (state.detectionIsOn) TestCard(state, Modifier.fillMaxWidth())
        Text(
            text = stringResource(R.string.settings_later),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
```

### `SettingsViewModel.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/settings`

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
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.detection.watchableApps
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
)

class SettingsViewModel(
    private val repository: DetectionRepository,
    private val screenAccess: ScreenAccess,
    private val catalog: AppCatalog,
    log: DetectionLog,
) : ViewModel() {
    private val detectionIsOn = MutableStateFlow(screenAccess.isGranted())
    private val installed = MutableStateFlow(findInstalled())

    val uiState: StateFlow<SettingsUiState?> =
        combine(detectionIsOn, installed, repository.watchedApps(), log.checks) { isOn, installed, watched, checks ->
            SettingsUiState(
                detectionIsOn = isOn,
                apps = installed.map { (packageName, label) ->
                    WatchableApp(packageName, label, packageName in watched)
                },
                checks = checks,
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

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                SettingsViewModel(app.detectionRepository, app.screenAccess, app.appCatalog, app.detectionLog)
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
    <string name="accessibility_description">SmartFocus AI uses this to recognise short videos and endless scrolling, only in the apps you chose in its settings. It checks the layout of the screen and the names of tabs. It ignores text boxes and passwords, takes no screenshots, and never saves text from the screen. Nothing leaves your phone.</string>
    <string name="detection_on">Screen detection is on</string>
    <string name="detection_off">Screen detection is off</string>
    <string name="detection_what">Recognises short videos, such as Shorts and Reels, and scrolling without a break. For this, Android lets SmartFocus see the screen while you use the apps you choose below.</string>
    <string name="detection_privacy">It checks the layout of the screen and the names of tabs. It ignores text boxes and passwords, takes no screenshots, and never saves text from the screen. Nothing leaves your phone.</string>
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
    <string name="settings_later">Blocking, limits and deleting your data come in Phase 6.</string>
</resources>
```

### `accessibility_service.xml`

**New** · Folder: `app/src/main/res/xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- packageNames starts with SmartFocus itself. The service replaces it with the apps you choose. -->
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowStateChanged|typeWindowContentChanged|typeViewScrolled"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagReportViewIds"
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
        TopLevelDestination.Focus to R.string.placeholder_focus,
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

### `DetectionTrackerTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.detection.DetectionKind.ContinuousScrolling
import com.smartfocus.ai.data.detection.DetectionKind.ShortVideos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class DetectionTrackerTest {
    private val tracker = DetectionTracker()

    /** Looks at the screen every two seconds and returns every distraction that ended. */
    private fun watch(kind: DetectionKind?, seconds: IntRange, app: String = "app"): List<Detection> =
        seconds.step(2).mapNotNull { tracker.observe(app, kind, it * 1_000L) }

    @Test
    fun aVisitBecomesOneDistraction() {
        assertEquals(emptyList<Detection>(), watch(ShortVideos, 0..60))
        assertEquals(listOf(Detection("app", ShortVideos, 0, 60_000, 0)), watch(null, 62..80))
        assertFalse(tracker.isTracking)
    }

    @Test
    fun aShortInterruptionDoesNotSplitIt() {
        watch(ShortVideos, 0..30)
        assertEquals(emptyList<Detection>(), watch(null, 32..38))
        watch(ShortVideos, 40..60)
        assertEquals(listOf(Detection("app", ShortVideos, 0, 60_000, 0)), watch(null, 62..80))
    }

    @Test
    fun openingAFeedByAccidentIsIgnored() {
        watch(ShortVideos, 0..6)
        assertEquals(emptyList<Detection>(), watch(null, 8..40))
    }

    @Test
    fun switchingAppsEndsTheFirstDistraction() {
        watch(ShortVideos, 0..20, app = "one")
        assertEquals(
            listOf(Detection("one", ShortVideos, 0, 20_000, 0)),
            watch(ShortVideos, 22..40, app = "two"),
        )
        assertEquals(Detection("two", ShortVideos, 22_000, 40_000, 0), tracker.finish())
    }

    @Test
    fun oneSwipeSendsManyEventsButCountsOnce() {
        for (time in 0L..900L step 100) tracker.movement("app", time)
        tracker.movement("app", 5_000)
        assertEquals(2, tracker.recentSwipes("app", 6_000))
        assertEquals(0, tracker.recentSwipes("other", 6_000))
        assertEquals(0, tracker.recentSwipes("app", 100_000))
    }

    @Test
    fun aMinuteOfSwipingIsContinuousScrolling() {
        for (second in 0L..65L step 5) {
            tracker.movement("app", second * 1_000)
            if (second < 60) assertNull(tracker.kindAt("app", second * 1_000, isShortVideo = false))
        }
        assertEquals(ContinuousScrolling, tracker.kindAt("app", 66_000, isShortVideo = false))
        assertEquals(ShortVideos, tracker.kindAt("app", 66_000, isShortVideo = true))

        // The distraction began with the first swipe, not when it was recognised.
        tracker.observe("app", ContinuousScrolling, 66_000)
        assertEquals(Detection("app", ContinuousScrolling, 0, 66_000, 14), tracker.finish())
    }

    @Test
    fun readingWithLongPausesIsNotContinuousScrolling() {
        for (second in 0L..600L step 30) {
            tracker.movement("app", second * 1_000)
            assertNull(tracker.kindAt("app", second * 1_000, isShortVideo = false))
        }
    }
}
```

### `ShortVideoRulesTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import com.smartfocus.ai.data.detection.DetectionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortVideoRulesTest {
    private val youtube = "com.google.android.youtube"
    private val instagram = "com.instagram.android"

    @Test
    fun knownPlayersAreRecognisedAtOnce() {
        assertEquals(
            Evidence.KnownScreen,
            ScreenSnapshot(youtube, largeParts = setOf("reel_recycler")).shortVideoEvidence(0),
        )
        assertEquals(
            Evidence.KnownScreen,
            ScreenSnapshot(instagram, largeParts = setOf("clips_viewer_view_pager")).shortVideoEvidence(0),
        )
    }

    @Test
    fun normalVideosAndStoriesAreNotShortVideos() {
        assertNull(ScreenSnapshot(youtube, largeParts = setOf("watch_player")).shortVideoEvidence(20))
        assertNull(ScreenSnapshot(instagram, largeParts = setOf("reel_viewer_root")).shortVideoEvidence(20))
    }

    @Test
    fun aReelsTabOnAProfileIsNotEnough() {
        val profile = ScreenSnapshot(instagram, shortVideoTabSelected = true)
        assertNull(profile.shortVideoEvidence(20))
        assertEquals(Evidence.SelectedTab, profile.copy(fullScreenPages = true).shortVideoEvidence(0))
    }

    @Test
    fun unknownFeedsNeedSeveralSwipes() {
        val pages = ScreenSnapshot("com.facebook.katana", fullScreenPages = true)
        assertNull(pages.shortVideoEvidence(2))
        assertEquals(Evidence.SwipePattern, pages.shortVideoEvidence(3))
    }

    @Test
    fun tabNamesMustMatchExactly() {
        assertTrue(isShortVideoTab("Shorts"))
        assertTrue(isShortVideoTab("Reels, tab 2 of 6"))
        assertFalse(isShortVideoTab("Reels you may like"))
        assertFalse(isShortVideoTab(null))
    }

    @Test
    fun repeatedResultsAreListedOnce() {
        val log = DetectionLog()
        val screen = ScreenSnapshot(youtube)
        log.add(ScreenCheck(1, screen, null, null))
        log.add(ScreenCheck(2, screen, null, null))
        log.add(ScreenCheck(3, screen, DetectionKind.ShortVideos, Evidence.KnownScreen))
        assertEquals(listOf(3L, 1L), log.checks.value.map { it.time })
    }
}
```

### `DatabaseUpgradeTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/data/db`

```kotlin
package com.smartfocus.ai.data.db

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Makes sure that updating the app keeps the history saved by the first version. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DatabaseUpgradeTest {
    @Test
    fun historyFromVersionOneIsKept() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val date = LocalDate.of(2026, 1, 5)
        createVersionOne(context.getDatabasePath("smartfocus.db")).use { old ->
            old.execSQL("INSERT INTO apps VALUES ('a', 'App', 'Research')")
            old.execSQL("INSERT INTO sessions VALUES (1, ${date.toEpochDay()}, 'a', 1000, 61000, 1)")
        }

        val database = SmartFocusDatabase.create(context)
        val usage = database.usageDao().appUsage(date).first().single()
        assertEquals("App", usage.label)
        assertEquals(60_000, usage.millis)
        assertEquals(emptyList<String>(), database.detectionDao().watchedApps().first())
        database.close()
    }

    /** Builds the old database from the description that Room saved in app/schemas. */
    private fun createVersionOne(file: File): SQLiteDatabase {
        file.parentFile!!.mkdirs()
        val schema = JSONObject(File("schemas/${SmartFocusDatabase::class.java.name}/1.json").readText())
            .getJSONObject("database")
        return SQLiteDatabase.openOrCreateDatabase(file, null).apply {
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) execSQL(setup.getString(i))
            version = 1
        }
    }
}
```

### `UsageRepositoryTest.kt`

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import android.app.Application
import androidx.room.Room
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
    private var events = listOf<UsageEvent>()

    private val database = Room.inMemoryDatabaseBuilder(
        RuntimeEnvironment.getApplication(),
        SmartFocusDatabase::class.java,
    ).build()

    private val repository = UsageRepository(
        dao = database.usageDao(),
        detectionDao = database.detectionDao(),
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
}
```

### `MonitoringScreenTest.kt`

**Changed** · Folder: `app/src/test/java/com/smartfocus/ai/ui/monitoring`

```kotlin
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
```

### `SettingsScreenTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/ui/settings`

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
    private val choices = mutableListOf<Pair<String, Boolean>>()

    private fun show(isOn: Boolean, app: WatchableApp, checks: List<ScreenCheck> = emptyList()) = rule.setContent {
        SettingsContent(SettingsUiState(isOn, listOf(app), checks)) { name, watched -> choices += name to watched }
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
    fun testResultsSayWhatWasRecognisedAndWhy() {
        val check = ScreenCheck(0, ScreenSnapshot("video"), DetectionKind.ShortVideos, Evidence.SwipePattern)
        show(isOn = true, video.copy(watched = true), listOf(check))
        rule.onNodeWithText("Short videos, recognised by your swipes").assertExists()
    }
}
```

### `SettingsViewModelTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/ui/settings`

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
import com.smartfocus.ai.data.db.SmartFocusDatabase
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.detection.DetectionRepository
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
    private val log = DetectionLog()
    private val viewModel = SettingsViewModel(
        repository = DetectionRepository(database.detectionDao()) { Clock.systemDefaultZone() },
        screenAccess = ScreenAccess(context),
        catalog = { if (it == youtube) InstalledApp(it, "YouTube", AppCategory.Uncategorised) else null },
        log = log,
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
