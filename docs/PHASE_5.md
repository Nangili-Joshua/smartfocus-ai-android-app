# Phase 5: AI content classification

SmartFocus can now read the title of the video you are watching and judge whether it is learning or entertainment. This happens on the phone, without internet.

## 1. What was built

| Part | What it does |
|---|---|
| Title classifier | A small LiteRT (TensorFlow Lite) model, 200 KB, trained for this app |
| Your own words | Lists of always useful and always distracting words, which overrule the AI |
| Dashboard and score | Judged time counts as learning or entertainment, whatever the app is |
| Guided setup | A card on Home that names the next step and opens the right Android screen |

### How a title is judged

1. The app looks for a title only while a short-video feed or a normal YouTube video is open.
2. If the title contains one of your words, your word decides.
3. Otherwise the model gives a score. Only a confident score counts as learning or entertainment.
4. Everything else is **Not sure**. Titles that are not in Latin letters are always "not sure" unless they contain one of your words.

### How good it is

On 2,492 real YouTube titles from channels it had never seen, it called 1% of learning titles entertainment, and 1% of entertainment titles learning. But it was **not sure about 72%** of them. Add your own subjects as useful words to get much more out of it. `training/README.md` has the details and the training program.

## 2. Privacy

Judging titles is **off until you turn it on**. When it is on, the text around the video is read to find the title. The text stays in memory and is never saved: the database stores only minutes per app, and one word (learning, entertainment or unsure) per distraction. The **Test it** card shows the latest titles so you can check them. They are gone when the app stops, and **Copy technical details** leaves them out.

## 3. Run and test

1. Gear icon > **3. Tell learning from entertainment** > turn on **Judge video titles**.
2. Type a few useful words, for example your subjects.
3. Watch a lesson and a music video for 20 seconds each, then look at **Test it**.

## 4. Dependencies and permissions

| Library | Why |
|---|---|
| `com.google.ai.edge.litert:litert` 1.4.2 | Runs the model |
| `androidx.datastore:datastore-preferences` 1.3.0 | Saves your settings |

There are no new permissions.

## 5. Common errors

| Problem | Solution |
|---|---|
| Always "Not sure" | Normal for many titles. Add your own words. |
| Test it shows no title | The app hid its text, or changed its screen. Use **Copy technical details**. |
| A wrong text is taken as the title | Same as above. Your words still work on it. |
| `UnsatisfiedLinkError` in Logcat | The device has an unsupported processor. Titles are then never judged, and the rest works. |

## 6. New and changed files

Paths start from the `SmartFocusAI` folder. Also copy these from the ZIP, because they cannot be pasted as text: `app/src/main/assets/title_classifier.tflite`, `app/src/test/resources/title_cases.json` and the folder `app/schemas/`.

### `libs.versions.toml`

**Changed** · Folder: `gradle`

```toml
# Version catalog: every library version used by the project is listed in this one file.
[versions]
agp = "9.4.1"
kotlin = "2.4.21"
coreKtx = "1.20.0"
activityCompose = "1.13.1"
lifecycle = "2.11.1"
composeBom = "2026.12.00"
navigationCompose = "2.10.2"
room = "2.8.5"
work = "2.12.0"
ksp = "2.3.16"
datastore = "1.3.0"
litert = "1.4.2"
junit = "4.13.2"
robolectric = "4.18.1"

[libraries]
kotlin-gradle-plugin = { module = "org.jetbrains.kotlin:kotlin-gradle-plugin", version.ref = "kotlin" }
androidx-core-ktx = { module = "androidx.core:core-ktx", version.ref = "coreKtx" }
androidx-activity-compose = { module = "androidx.activity:activity-compose", version.ref = "activityCompose" }
androidx-lifecycle-runtime-compose = { module = "androidx.lifecycle:lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { module = "androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-compose-bom = { module = "androidx.compose:compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { module = "androidx.compose.ui:ui" }
androidx-compose-ui-tooling = { module = "androidx.compose.ui:ui-tooling" }
androidx-compose-ui-tooling-preview = { module = "androidx.compose.ui:ui-tooling-preview" }
androidx-compose-ui-test-junit4 = { module = "androidx.compose.ui:ui-test-junit4" }
androidx-compose-ui-test-manifest = { module = "androidx.compose.ui:ui-test-manifest" }
androidx-compose-material3 = { module = "androidx.compose.material3:material3" }
androidx-navigation-compose = { module = "androidx.navigation:navigation-compose", version.ref = "navigationCompose" }
androidx-room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
androidx-room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
androidx-work-runtime = { module = "androidx.work:work-runtime", version.ref = "work" }
androidx-datastore-preferences = { module = "androidx.datastore:datastore-preferences", version.ref = "datastore" }
litert = { module = "com.google.ai.edge.litert:litert", version.ref = "litert" }
junit = { module = "junit:junit", version.ref = "junit" }
robolectric = { module = "org.robolectric:robolectric", version.ref = "robolectric" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
room = { id = "androidx.room", version.ref = "room" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
```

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
        versionCode = 5
        versionName = "0.5.0"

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

### `ContentTimer.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import com.smartfocus.ai.classifier.Verdict

/** A longer gap between two checks means the phone was asleep or another app was open. */
private const val MAX_GAP = 5_000L

/** Saves this often, so that little is lost if Android stops the app. */
private const val SAVE_EVERY = 30_000L

/** Adds up how long you watched learning and entertainment. Unsure time is not counted as either. */
class ContentTimer(private val onSave: suspend (packageName: String, learning: Long, entertainment: Long) -> Unit) {
    private var packageName: String? = null
    private var learning = 0L
    private var entertainment = 0L
    private var lastTime = 0L

    suspend fun add(packageName: String, verdict: Verdict?, time: Long) {
        if (packageName != this.packageName) save()
        this.packageName = packageName
        val passed = (time - lastTime).takeIf { it in 0..MAX_GAP } ?: 0
        lastTime = time
        when (verdict) {
            Verdict.Learning -> learning += passed
            Verdict.Entertainment -> entertainment += passed
            else -> Unit
        }
        if (learning + entertainment >= SAVE_EVERY) save()
    }

    suspend fun save() {
        val app = packageName
        if (app != null && learning + entertainment > 0) onSave(app, learning, entertainment)
        learning = 0
        entertainment = 0
    }
}
```

### `DetectionLog.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import com.smartfocus.ai.classifier.Verdict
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
    /** The title that was judged and the result. Only ever kept in memory. */
    val title: String? = null,
    val verdict: Verdict? = null,
)

/** The latest results, so you can test detection. Kept in memory only, and gone when the app stops. */
class DetectionLog {
    private val _checks = MutableStateFlow<List<ScreenCheck>>(emptyList())

    /** Latest first. */
    val checks: StateFlow<List<ScreenCheck>> = _checks.asStateFlow()

    fun add(check: ScreenCheck) = _checks.update { earlier ->
        val last = earlier.firstOrNull()
        val sameResult = last != null && last.kind == check.kind && last.evidence == check.evidence &&
            last.verdict == check.verdict &&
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

### `ScreenAccess.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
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

        /** The page with "Allow restricted settings" and the battery setting. */
        fun openAppInfo(context: Context) = context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }
}
```

### `ScreenReader.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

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

    /** [texts] receives the texts on screen, in order, but only when it is given. */
    fun read(packageName: String, root: AccessibilityNodeInfo, texts: MutableList<String>? = null): ScreenSnapshot {
        val screenHeight = root.height()
        val screenWidth = root.width()
        val largeParts = mutableSetOf<String>()
        var tabSelected = false
        var fullScreenPages = false
        var videoPlayer = false
        var visited = 0

        fun visit(node: AccessibilityNodeInfo, depth: Int) {
            if (++visited > MAX_PARTS || depth > MAX_DEPTH) return
            if (!node.isVisibleToUser || node.isPassword || node.isEditable) return

            texts?.addTextOf(node)
            if (node.isSelected && (isShortVideoTab(node.text) || isShortVideoTab(node.contentDescription))) {
                tabSelected = true
            }
            val name = node.viewIdResourceName?.substringAfter(":id/")
            // The small player in the corner has the same name, so the width matters too.
            if (name in videoPlayerParts && node.width() >= screenWidth * FULL) videoPlayer = true
            if (node.height() >= screenHeight * LARGE) {
                name?.let { largeParts += it }
                if (node.showsFullScreenPages()) fullScreenPages = true
            }
            for (index in 0 until node.childCount) {
                node.getChild(index)?.let { visit(it, depth + 1) }
            }
        }

        visit(root, depth = 0)
        return ScreenSnapshot(packageName, largeParts, tabSelected, fullScreenPages, videoPlayer)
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

    private fun MutableList<String>.addTextOf(node: AccessibilityNodeInfo) {
        val text = node.text ?: node.contentDescription ?: return
        if (text.isNotBlank()) this += text.toString()
    }

    private fun AccessibilityNodeInfo.width(): Int = Rect().also(::getBoundsInScreen).width()

    private fun AccessibilityNodeInfo.height(): Int = Rect().also(::getBoundsInScreen).height()

    private companion object {
        val LIST_TYPES = listOf("RecyclerView", "ViewPager", "ListView")
    }
}
```

### `ScreenSnapshot.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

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
    /** True when a normal video, not a short one, is open in its player. */
    val videoPlayer: Boolean = false,
)

/** The page of a normal YouTube video. Like the names below, these can change with any update. */
val videoPlayerParts = setOf("watch_player", "watch_panel", "watch_list", "player_fragment_container")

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

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import com.smartfocus.ai.SmartFocusApplication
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

### `ContentClassifier.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/classifier`

```kotlin
package com.smartfocus.ai.classifier

/** What a video or post seems to be about. */
enum class Verdict { Learning, Entertainment, Unsure }

/** At or below this the model may say "entertainment". Strict, because it can lead to blocking. */
private const val ENTERTAINMENT_LIMIT = 0.2f

/** At or above this it may say "learning". */
private const val LEARNING_LIMIT = 0.7f

/**
 * Judges a title. Your own words always win over the model. When the model is not confident, the
 * answer is [Verdict.Unsure], and the app asks you or stays quiet instead of guessing.
 */
class ContentClassifier(private val model: TitleModel) {

    fun judge(title: String, usefulWords: List<String>, distractingWords: List<String>): Verdict {
        val words = titleWords(title)
        // A useful word wins when both kinds appear, because interrupting study is the worse mistake.
        if (usefulWords.any { words.containsPhrase(it) }) return Verdict.Learning
        if (distractingWords.any { words.containsPhrase(it) }) return Verdict.Entertainment
        if (words.size < 2 || !isMostlyLatin(title)) return Verdict.Unsure

        val score = try {
            model.score(title)
        } catch (_: RuntimeException) {
            return Verdict.Unsure
        } catch (_: LinkageError) {
            return Verdict.Unsure // This phone's processor is not supported by LiteRT.
        }
        return when {
            score >= LEARNING_LIMIT -> Verdict.Learning
            score <= ENTERTAINMENT_LIMIT -> Verdict.Entertainment
            else -> Verdict.Unsure
        }
    }

    private fun List<String>.containsPhrase(phrase: String): Boolean {
        val wanted = titleWords(phrase)
        return wanted.isNotEmpty() && windowed(wanted.size).any { it == wanted }
    }

    /** The model learned from titles in Latin letters, so it must not guess about other scripts. */
    private fun isMostlyLatin(title: String): Boolean {
        val letters = title.filter(Char::isLetter)
        return letters.count { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.LATIN } * 2 > letters.length
    }
}
```

### `TitleFeatures.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/classifier`

```kotlin
package com.smartfocus.ai.classifier

/** The number of inputs of the model. */
const val TITLE_SLOTS = 8192

/**
 * Turns a title into the numbers that the model understands. It must do exactly the same as
 * training/features.py, which was used to train the model; TitleFeaturesTest compares the two.
 */
fun titleSlots(title: String): Set<Int> {
    val words = titleWords(title)
    val parts = mutableListOf<String>()
    words.mapTo(parts) { "w:$it" }
    words.zipWithNext { first, second -> parts += "p:$first $second" }
    words.forEach { word ->
        val letters = "<$word>".codePoints().toArray()
        for (start in 0 until maxOf(1, letters.size - 3)) {
            parts += "c:" + String(letters, start, minOf(4, letters.size - start))
        }
    }
    return parts.mapTo(mutableSetOf(), ::slot)
}

/** Lower-case words, without punctuation and emoji. */
fun titleWords(title: String): List<String> {
    val kept = StringBuilder()
    title.lowercase().codePoints().forEach { if (isPartOfWord(it)) kept.appendCodePoint(it) else kept.append(' ') }
    return kept.split(' ').filter { it.isNotEmpty() }
}

private fun isPartOfWord(codePoint: Int): Boolean = when (Character.getType(codePoint).toByte()) {
    Character.NON_SPACING_MARK, Character.ENCLOSING_MARK, Character.COMBINING_SPACING_MARK,
    Character.DECIMAL_DIGIT_NUMBER,
    -> true
    else -> Character.isLetter(codePoint)
}

/** The 32-bit FNV-1a hash of the text, reduced to a position in the model's input. */
private fun slot(text: String): Int {
    var hash = 0x811C9DC5.toInt()
    for (byte in text.toByteArray()) hash = (hash xor (byte.toInt() and 0xFF)) * 0x01000193
    return Integer.remainderUnsigned(hash, TITLE_SLOTS)
}
```

### `TitleFinder.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/classifier`

```kotlin
package com.smartfocus.ai.classifier

/** Texts on buttons and counters, which are not titles. */
private val notTitles = listOf(
    Regex("^(subscribe|subscribed|follow|following|share|save|remix|comments?|add a comment|search|home|shorts|reels?|like|dislike|more|live|sponsored|suggested for you|original audio)\\b.{0,12}$"),
    Regex("^(like|dislike|share|save|remix|view|see|open|close|go to|double tap|tap|play|pause|mute|unmute|minimi[sz]e|more options|navigate|expand|collapse|add) .*(video|reel|comment|menu|channel|sound|audio|player|profile|description|options|caption).*"),
    Regex("^[@#]?[\\w.]+$"),
    Regex("^[\\d.,]+\\s?[kmb]?\\s?(views?|likes?|comments?|subscribers?|followers?|shares?)?\\b.{0,25}$"),
    Regex("^(video player|video progress|action menu|profile picture of).*"),
)

private const val MAX_LENGTH = 200

/**
 * Picks the text that is most likely the title or caption of what you are watching. [texts] are in
 * the order in which they appear. Returns null when nothing looks like a title.
 */
fun findTitle(texts: List<String>): String? = texts
    .map { it.trim().take(MAX_LENGTH) }
    .filter { text -> titleWords(text).size >= 2 && notTitles.none { it.matches(text.lowercase()) } }
    .take(5)
    // Captions are normally longer than names and labels.
    .maxByOrNull { titleWords(it).size.coerceAtMost(12) }
```

### `TitleModel.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/classifier`

```kotlin
package com.smartfocus.ai.classifier

import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt
import org.tensorflow.lite.Interpreter

/** Gives a title a number between 0 (entertainment) and 1 (learning). */
fun interface TitleModel {
    fun score(title: String): Float
}

/** Runs title_classifier.tflite with LiteRT (formerly TensorFlow Lite), entirely on the phone. */
class LiteRtTitleModel(private val context: Context) : TitleModel {
    private val input = ByteBuffer.allocateDirect(TITLE_SLOTS * Float.SIZE_BYTES).order(ByteOrder.nativeOrder())
    private val output = arrayOf(FloatArray(1))

    // Loaded when the first title arrives, so the app itself starts without delay.
    private val interpreter by lazy {
        val bytes = context.assets.open("title_classifier.tflite").use { it.readBytes() }
        val model = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).put(bytes)
        model.rewind()
        Interpreter(model, Interpreter.Options().setNumThreads(1))
    }

    @Synchronized
    override fun score(title: String): Float {
        val slots = titleSlots(title)
        for (position in 0 until TITLE_SLOTS) input.putFloat(position * Float.SIZE_BYTES, 0f)
        // Long titles must not count for more than short ones.
        val value = 1f / sqrt(slots.size.coerceAtLeast(1).toFloat())
        slots.forEach { input.putFloat(it * Float.SIZE_BYTES, value) }
        input.rewind()
        interpreter.run(input, output)
        return output[0][0]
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
        ContentTimeEntity::class,
    ],
    version = 3,
    // Room adds the new tables and columns of each phase by itself and keeps your history.
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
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

    /** Replaces everything from [first] onwards in one step, so screens never see half an update. */
    @Transaction
    suspend fun replaceFrom(first: LocalDate, newApps: List<AppEntity>, sessions: List<SessionEntity>) {
        addApps(newApps)
        deleteSessionsFrom(first)
        addSessions(sessions)
    }
}
```

### `Detection.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/detection`

```kotlin
package com.smartfocus.ai.data.detection

import com.smartfocus.ai.classifier.Verdict

/** The two potentially distracting activities that the app can recognise. */
enum class DetectionKind { ShortVideos, ContinuousScrolling }

/** One finished stretch of a distracting activity. It holds no text from the screen. */
data class Detection(
    val packageName: String,
    val kind: DetectionKind,
    val start: Long,
    val end: Long,
    val swipes: Int,
    val verdict: Verdict? = null,
)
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

    /** What was found on one day, latest first. */
    fun detections(date: LocalDate): Flow<List<Detection>> = dao.detections(date).map { rows ->
        rows.map { Detection(it.packageName, it.kind, it.startMillis, it.endMillis, it.swipes, it.verdict) }
    }
}
```

### `AppSettings.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/settings`

```kotlin
package com.smartfocus.ai.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Your choices. Everything that reads more of the screen is off until you turn it on. */
data class AppSettings(
    /** Allows reading the title of the video you are watching, to tell learning from entertainment. */
    val judgeContent: Boolean = false,
    /** Words you typed, separated by commas. */
    val usefulWords: String = "",
    val distractingWords: String = "",
    val setupHidden: Boolean = false,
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
        }
    }

    private fun read(saved: Preferences): AppSettings {
        val default = AppSettings()
        return AppSettings(
            judgeContent = saved[JUDGE_CONTENT] ?: default.judgeContent,
            usefulWords = saved[USEFUL_WORDS] ?: default.usefulWords,
            distractingWords = saved[DISTRACTING_WORDS] ?: default.distractingWords,
            setupHidden = saved[SETUP_HIDDEN] ?: default.setupHidden,
        )
    }

    private companion object {
        val JUDGE_CONTENT = booleanPreferencesKey("judge_content")
        val USEFUL_WORDS = stringPreferencesKey("useful_words")
        val DISTRACTING_WORDS = stringPreferencesKey("distracting_words")
        val SETUP_HIDDEN = booleanPreferencesKey("setup_hidden")
    }
}
```

### `DefaultCategories.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/data/usage`

```kotlin
package com.smartfocus.ai.data.usage

import android.content.pm.ApplicationInfo

/**
 * A first guess at an app's category, which you can change in App Monitoring.
 *
 * An app's name cannot tell learning from entertainment. YouTube, browsers and other apps with
 * mixed content are therefore left uncategorised, and judged by their content when you allow it.
 */
fun defaultCategory(packageName: String, androidCategory: Int): AppCategory =
    knownApps[packageName] ?: when (androidCategory) {
        ApplicationInfo.CATEGORY_GAME -> AppCategory.Entertainment
        ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SocialMedia
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.Productivity
        else -> AppCategory.Uncategorised
    }

private val knownApps: Map<String, AppCategory> = buildMap {
    fun put(category: AppCategory, vararg packages: String) = packages.forEach { put(it, category) }

    put(
        AppCategory.Educational,
        "org.khanacademy.android",
        "org.coursera.android",
        "org.edx.mobile",
        "com.udemy.android",
        "com.duolingo",
        "com.ichi2.anki",
        "com.google.android.apps.classroom",
        "com.sololearn",
    )
    put(
        AppCategory.Research,
        "com.mendeley",
        "org.zotero.android",
        "com.adobe.reader",
        "com.amazon.kindle",
        "org.wikipedia",
    )
    put(
        AppCategory.Productivity,
        "com.google.android.apps.docs",
        "com.google.android.apps.docs.editors.docs",
        "com.google.android.apps.docs.editors.sheets",
        "com.google.android.apps.docs.editors.slides",
        "com.google.android.calendar",
        "com.google.android.keep",
        "com.google.android.apps.tasks",
        "com.microsoft.office.word",
        "com.microsoft.office.excel",
        "com.microsoft.office.powerpoint",
        "com.microsoft.office.officehubrow",
        "com.microsoft.office.onenote",
        "com.microsoft.todos",
        "notion.id",
        "com.todoist",
        "com.github.android",
    )
    put(
        AppCategory.Communication,
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.thoughtcrime.securesms",
        "com.facebook.orca",
        "com.google.android.gm",
        "com.google.android.apps.messaging",
        "com.google.android.dialer",
        "com.google.android.apps.tachyon",
        "com.google.android.apps.meetings",
        "com.samsung.android.dialer",
        "com.samsung.android.messaging",
        "com.microsoft.office.outlook",
        "com.microsoft.teams",
        "com.Slack",
        "us.zoom.videomeetings",
    )
    put(
        AppCategory.SocialMedia,
        "com.instagram.android",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.twitter.android",
        "com.instagram.barcelona",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.pinterest",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "in.mohalla.sharechat",
        "in.mohalla.video",
    )
    put(
        AppCategory.Entertainment,
        "com.netflix.mediaclient",
        "com.amazon.avod.thirdpartyclient",
        "in.startv.hotstar",
        "com.disney.disneyplus",
        "com.spotify.music",
        "com.google.android.apps.youtube.music",
        "tv.twitch.android.app",
    )
    put(
        AppCategory.Uncategorised,
        "com.google.android.youtube",
        "com.linkedin.android",
    )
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
            dao.appTime(first, today),
            detectionDao.contentTime(first, today),
            detectionDao.monitoredDays(first, today),
        ) { rows, content, monitoredDays ->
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

### `SmartFocusApp.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui`

```kotlin
package com.smartfocus.ai.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.navigation.SmartFocusNavHost
import com.smartfocus.ai.ui.navigation.TopLevelDestination
import com.smartfocus.ai.ui.theme.SmartFocusTheme

/** The app frame: title bar on top, current screen in the middle, navigation at the bottom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartFocusApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = TopLevelDestination.entries
        .find { it.route == backStackEntry?.destination?.route }
        ?: TopLevelDestination.Dashboard
    val inSettings = current == TopLevelDestination.Settings

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(current.title)) },
                navigationIcon = {
                    if (inSettings) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(painterResource(R.drawable.ic_back), stringResource(R.string.nav_back))
                        }
                    }
                },
                actions = {
                    if (!inSettings) {
                        IconButton(onClick = { navController.openSettings() }) {
                            Icon(
                                painterResource(TopLevelDestination.Settings.icon),
                                stringResource(TopLevelDestination.Settings.label),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!inSettings) {
                NavigationBar {
                    TopLevelDestination.bottomBarItems.forEach { destination ->
                        NavigationBarItem(
                            selected = destination == current,
                            onClick = { navController.openTab(destination) },
                            icon = {
                                // The label below already names the item for screen readers.
                                Icon(painterResource(destination.icon), contentDescription = null)
                            },
                            label = {
                                Text(
                                    text = stringResource(destination.label),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        SmartFocusNavHost(
            navController = navController,
            onReviewApps = { navController.openTab(TopLevelDestination.Monitoring) },
            onOpenSettings = { navController.openSettings() },
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}

/** Opens a bottom-bar section without stacking copies; Back always returns to the dashboard first. */
private fun NavHostController.openTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Opens Settings on top of the current section, so Back returns to where you were. */
private fun NavHostController.openSettings() {
    navigate(TopLevelDestination.Settings.route) { launchSingleTop = true }
}

@Preview
@Composable
private fun SmartFocusAppPreview() {
    SmartFocusTheme { SmartFocusApp() }
}
```

### `SettingSwitch.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** A row that can be switched on and off by tapping anywhere on it. */
@Composable
fun SettingSwitch(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: @Composable () -> Unit = {},
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 56.dp),
    ) {
        icon()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            description?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
```

### `UsageLabels.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import androidx.annotation.StringRes
import com.smartfocus.ai.R
import com.smartfocus.ai.classifier.Verdict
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

/** Null, when nothing was judged, reads the same as unsure. */
@get:StringRes
val Verdict?.label: Int
    get() = when (this) {
        Verdict.Learning -> R.string.verdict_learning
        Verdict.Entertainment -> R.string.verdict_entertainment
        Verdict.Unsure, null -> R.string.verdict_unsure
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

### `DashboardScreen.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.ui.components.UsageAccessCard
import com.smartfocus.ai.ui.components.formatDate
import com.smartfocus.ai.ui.theme.SmartFocusTheme
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes

@Composable
fun DashboardScreen(
    onReviewApps: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val setupStep by viewModel.setupStep.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state?.let {
        DashboardContent(it, viewModel::selectDay, onReviewApps) {
            setupStep?.let { step -> SetupCard(step, onOpenSettings, viewModel::hideSetup, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
internal fun DashboardContent(
    state: DashboardUiState,
    onSelectDay: (LocalDate) -> Unit,
    onReviewApps: () -> Unit,
    setup: @Composable () -> Unit = {},
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (!state.hasAccess) UsageAccessCard(Modifier.fillMaxWidth())
        // One thing at a time: the rest of the setup comes after Usage Access.
        if (state.hasAccess) setup()
        // Without access there may still be earlier history worth showing.
        if (!state.hasAccess && !state.hasAnyUsage) return@Column
        Text(
            text = if (state.isLatestDay) stringResource(R.string.today) else formatDate(state.selected.date),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        ScoreCard(state, Modifier.fillMaxWidth())
        state.uncategorisedTime?.let { UncategorisedCard(it, onReviewApps, Modifier.fillMaxWidth()) }
        WeekChart(state.days, state.selected.date, onSelectDay, Modifier.fillMaxWidth())
        StatTiles(state.selected)
        CategoryCard(state.selected, Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun DashboardPreview() {
    val today = LocalDate.of(2026, 1, 7)
    val days = (6L downTo 0L).map { daysAgo ->
        DayUsage(
            date = today.minusDays(daysAgo),
            timeByCategory = AppCategory.entries.associateWith { (20 + 5 * daysAgo).minutes },
        )
    }
    SmartFocusTheme {
        dashboardState(days, selectedDate = null, hasAccess = true)?.let { DashboardContent(it, {}, {}) }
    }
}
```

### `DashboardViewModel.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.settings.SettingsStore
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Prepares dashboard data and remembers the selected day, even when the phone is rotated. */
class DashboardViewModel(
    private val repository: UsageRepository,
    private val usageAccess: UsageAccess,
    private val screenAccess: ScreenAccess,
    detectionRepository: DetectionRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {
    private val hasAccess = MutableStateFlow(usageAccess.isGranted())
    private val detectionIsOn = MutableStateFlow(screenAccess.isGranted())
    private val selectedDate = MutableStateFlow<LocalDate?>(null)

    // Built again each time the screen is opened, so "today" is right after midnight.
    private val sevenDays = flow { emitAll(repository.lastSevenDays()) }

    /** Null until the first data arrives. */
    val uiState: StateFlow<DashboardUiState?> =
        combine(sevenDays, selectedDate, hasAccess, ::dashboardState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    /** The next step of the guided setup, or null when it is complete or hidden. */
    val setupStep: StateFlow<SetupStep?> =
        combine(detectionRepository.watchedApps(), detectionIsOn, settingsStore.settings) { watched, isOn, settings ->
            if (settings.setupHidden) null else nextSetupStep(watched.isNotEmpty(), isOn)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    fun hideSetup() {
        viewModelScope.launch { settingsStore.update { it.copy(setupHidden = true) } }
    }

    /** Called whenever the screen appears, including on return from Android settings. */
    fun refresh() {
        hasAccess.value = usageAccess.isGranted()
        detectionIsOn.value = screenAccess.isGranted()
        viewModelScope.launch { repository.sync() }
    }

    fun selectDay(date: LocalDate) {
        selectedDate.value = date
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                DashboardViewModel(
                    repository = app.usageRepository,
                    usageAccess = app.usageAccess,
                    screenAccess = app.screenAccess,
                    detectionRepository = app.detectionRepository,
                    settingsStore = app.settingsStore,
                )
            }
        }
    }
}
```

### `SetupCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.ui.components.SectionCard

/** The next thing to do before SmartFocus can recognise distractions. */
enum class SetupStep(@StringRes val title: Int, @StringRes val help: Int) {
    ChooseApps(R.string.setup_apps_title, R.string.setup_apps_help),
    TurnOnDetection(R.string.setup_detection_title, R.string.setup_detection_help),
}

/** Returns null when setup is complete. */
fun nextSetupStep(anyAppChosen: Boolean, detectionIsOn: Boolean): SetupStep? = when {
    !anyAppChosen -> SetupStep.ChooseApps
    !detectionIsOn -> SetupStep.TurnOnDetection
    else -> null
}

/** Leads you through the setup one step at a time, and opens the right Android screen for you. */
@Composable
fun SetupCard(step: SetupStep, onOpenSettings: () -> Unit, onHide: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(step.title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(step.help), style = MaterialTheme.typography.bodyMedium)
            when (step) {
                SetupStep.ChooseApps -> Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.setup_apps_button))
                }
                SetupStep.TurnOnDetection -> {
                    Button(onClick = { ScreenAccess.openSettings(context) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.detection_open_settings))
                    }
                    Text(stringResource(R.string.setup_restricted_help), style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { ScreenAccess.openAppInfo(context) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.setup_app_info))
                    }
                }
            }
            TextButton(onClick = onHide) { Text(stringResource(R.string.setup_hide)) }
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
    val verdict = detection.verdict?.let { stringResource(it.label) }
    TimeRow(detection.packageName, title, detection.start, detection.end, note = verdict)
}

/** A title with its start time, end time and length. */
@Composable
private fun TimeRow(packageName: String, title: String, start: Long, end: Long, note: String? = null) {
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
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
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
        composable(TopLevelDestination.Focus.route) { FocusScreen() }
        composable(TopLevelDestination.Reports.route) { ReportsScreen() }
        composable(TopLevelDestination.Settings.route) { SettingsScreen() }
    }
}
```

### `ContentCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/settings`

```kotlin
package com.smartfocus.ai.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.SettingSwitch

/** Turns content judgement on, after saying what it reads. Your own words overrule the AI. */
@Composable
fun ContentCard(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.content_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.content_what), style = MaterialTheme.typography.bodyMedium)
            SettingSwitch(
                title = stringResource(R.string.content_switch),
                checked = settings.judgeContent,
                onChange = { on -> onChange { it.copy(judgeContent = on) } },
            )
            if (settings.judgeContent) {
                WordField(R.string.content_useful, settings.usefulWords) { text ->
                    onChange { it.copy(usefulWords = text) }
                }
                WordField(R.string.content_distracting, settings.distractingWords) { text ->
                    onChange { it.copy(distractingWords = text) }
                }
                Text(
                    text = stringResource(R.string.content_words_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WordField(@StringRes label: Int, saved: String, onSave: (String) -> Unit) {
    // The field keeps its own text, so that saving in the background never moves the cursor.
    var text by rememberSaveable { mutableStateOf(saved) }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            onSave(it)
        },
        label = { Text(stringResource(label)) },
        modifier = Modifier.fillMaxWidth(),
    )
}
```

### `DetectionCards.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/settings`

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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.accessibility.Evidence
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.accessibility.ScreenCheck
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.ui.components.AppIcon
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.SettingSwitch
import com.smartfocus.ai.ui.components.label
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
            SettingSwitch(
                title = app.label,
                checked = app.watched,
                onChange = { onSetWatched(app.packageName, it) },
                icon = { AppIcon(app.packageName) },
            )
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
            if (!isOn) {
                Text(stringResource(R.string.setup_restricted_help), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = { ScreenAccess.openAppInfo(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.setup_app_info))
                }
            }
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
                        check.title?.let { title ->
                            Text(
                                text = stringResource(R.string.test_judged, title, stringResource(check.verdict.label)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
        tab: ${screen.shortVideoTabSelected}, pages: ${screen.fullScreenPages}, video: ${screen.videoPlayer}
        title found: ${check.title != null}, verdict: ${check.verdict}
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
import com.smartfocus.ai.data.settings.AppSettings

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state?.let { SettingsContent(it, viewModel::setWatched, viewModel::changeSettings) }
}

@Composable
internal fun SettingsContent(
    state: SettingsUiState,
    onSetWatched: (packageName: String, Boolean) -> Unit,
    onChangeSettings: ((AppSettings) -> AppSettings) -> Unit,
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
    <string name="settings_later">Blocking, limits and deleting your data come in Phase 6.</string>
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
</resources>
```

### `ContentTimerTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/accessibility`

```kotlin
package com.smartfocus.ai.accessibility

import com.smartfocus.ai.classifier.Verdict
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ContentTimerTest {
    @Test
    fun countsOnlyJudgedTimeWithoutGaps() = runBlocking {
        val saved = mutableListOf<Triple<String, Long, Long>>()
        val timer = ContentTimer { app, learning, entertainment -> saved += Triple(app, learning, entertainment) }
        timer.add("a", Verdict.Learning, 0)
        timer.add("a", Verdict.Learning, 2_000)
        timer.add("a", Verdict.Unsure, 4_000)
        timer.add("a", Verdict.Entertainment, 6_000)
        timer.add("a", Verdict.Entertainment, 600_000) // The phone was asleep.
        timer.add("b", Verdict.Learning, 602_000)
        timer.save()
        assertEquals(listOf(Triple("a", 2_000L, 2_000L), Triple("b", 2_000L, 0L)), saved)
    }
}
```

### `ContentClassifierTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/classifier`

```kotlin
package com.smartfocus.ai.classifier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContentClassifierTest {
    private var score = 0.5f
    private val classifier = ContentClassifier { score }

    private fun judge(title: String, useful: String = "", distracting: String = "") =
        classifier.judge(title, listOf(useful), listOf(distracting))

    @Test
    fun onlyConfidentScoresAreUsed() {
        val results = listOf(0.05f, 0.2f, 0.3f, 0.6f, 0.7f, 0.95f).map {
            score = it
            judge("some video title")
        }
        val (entertainment, unsure, learning) = Triple(Verdict.Entertainment, Verdict.Unsure, Verdict.Learning)
        assertEquals(listOf(entertainment, entertainment, unsure, unsure, learning, learning), results)
    }

    @Test
    fun yourWordsOverruleTheModel() {
        score = 0f
        assertEquals(Verdict.Learning, judge("Class 12 PHYSICS, part 1", useful = "physics"))
        assertEquals(Verdict.Learning, judge("Funny physics", useful = "physics", distracting = "funny"))
        score = 1f
        assertEquals(Verdict.Entertainment, judge("Learn this movie trailer", distracting = "movie trailer"))
        // "art" is not part of "start".
        score = 0f
        assertEquals(Verdict.Entertainment, judge("start the party", useful = "art"))
    }

    @Test
    fun otherScriptsAndFailuresAreNeverGuessed() {
        score = 0f
        assertEquals(Verdict.Unsure, judge("भौतिकी कक्षा बारह"))
        assertEquals(Verdict.Learning, judge("भौतिकी कक्षा बारह", useful = "भौतिकी"))
        val broken = ContentClassifier { error("no model") }
        assertEquals(Verdict.Unsure, broken.judge("some video title", emptyList(), emptyList()))
    }

    @Test
    fun theTitleIsFoundBetweenButtons() {
        val screen = listOf(
            "Search", "@physicswallah", "Subscribe", "Why the sky is blue explained #physics",
            "like this video along with 12K other people", "View 340 comments", "Share this video", "1.2M views",
        )
        assertEquals("Why the sky is blue explained #physics", findTitle(screen))
        assertNull(findTitle(listOf("Home", "Shorts", "12K", "Subscribe", "Dislike this video")))
    }
}
```

### `TitleFeaturesTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/classifier`

```kotlin
package com.smartfocus.ai.classifier

import android.app.Application
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The app must prepare titles exactly as the training program did, or the model would be useless. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TitleFeaturesTest {
    @Test
    fun matchesTheTrainingProgram() {
        val file = javaClass.getResource("/title_cases.json")!!.readText()
        val cases = JSONArray(file)
        assertEquals(50, cases.length())
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val expected = case.getJSONArray("slots").let { list -> List(list.length()) { list.getInt(it) } }
            assertEquals(case.getString("title"), expected, titleSlots(case.getString("title")).sorted())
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
    private val choices = mutableListOf<Pair<String, Boolean>>()

    private fun show(isOn: Boolean, app: WatchableApp, checks: List<ScreenCheck> = emptyList()) = rule.setContent {
        SettingsContent(
            state = SettingsUiState(isOn, listOf(app), checks),
            onSetWatched = { name, watched -> choices += name to watched },
            onChangeSettings = {},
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
    private val log = DetectionLog()
    private val viewModel = SettingsViewModel(
        repository = DetectionRepository(database.detectionDao()) { Clock.systemDefaultZone() },
        screenAccess = ScreenAccess(context),
        catalog = { if (it == youtube) InstalledApp(it, "YouTube", AppCategory.Uncategorised) else null },
        log = log,
        settingsStore = SettingsStore(context),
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

### `features.py`

**New** · Folder: `training`

```python
"""Turns a title into numbers. TitleFeatures.kt does exactly the same; a test compares the two."""
import unicodedata

SIZE = 8192


def words(title: str) -> list[str]:
    kept = (c if unicodedata.category(c)[0] in "LM" or unicodedata.category(c) == "Nd" else " " for c in title.lower())
    return "".join(kept).split()


def slot(text: str) -> int:
    """32-bit FNV-1a hash, reduced to a position in the input."""
    value = 0x811C9DC5
    for byte in text.encode("utf-8"):
        value = ((value ^ byte) * 0x01000193) & 0xFFFFFFFF
    return value % SIZE


def slots(title: str) -> set[int]:
    found = words(title)
    parts = ["w:" + w for w in found] + ["p:" + a + " " + b for a, b in zip(found, found[1:])]
    for word in found:
        padded = "<" + word + ">"
        parts += ["c:" + padded[i:i + 4] for i in range(max(1, len(padded) - 3))]
    return {slot(part) for part in parts}
```

### `train.py`

**New** · Folder: `training`

```python
"""Trains the title classifier and writes title_classifier.tflite.

Usage: python train.py titles.csv courses.csv output_folder
  titles.csv   columns: title, category_id (YouTube's own numbers), channel
  courses.csv  column:  title
"""
import json
import sys

import numpy as np
import pandas as pd
import tensorflow as tf
from sklearn.model_selection import GroupShuffleSplit

from features import SIZE, slots, words

LEARNING = {27, 28}  # Education, Science & Technology
ENTERTAINMENT = {10, 17, 20, 23, 24}  # Music, Sports, Gaming, Comedy, Entertainment
# Other categories, such as People & Blogs, Howto & Style and News, mix both kinds and are left out.

tf.keras.utils.set_random_seed(7)


def matrix(titles):
    x = np.zeros((len(titles), SIZE), dtype=np.float32)
    for row, title in enumerate(titles):
        x[row, list(slots(title))] = 1.0
    # Long titles must not count for more than short ones.
    return x / np.maximum(np.linalg.norm(x, axis=1, keepdims=True), 1e-6)


titles, courses, out = pd.read_csv(sys.argv[1]), pd.read_csv(sys.argv[2]), sys.argv[3]
titles = titles[titles.category_id.isin(LEARNING | ENTERTAINMENT)].copy()
titles["learning"] = titles.category_id.isin(LEARNING).astype(int)
titles["channel"] = titles.channel.fillna("").astype(str)
# A channel is never in two parts, so the test shows how well new channels are judged.
groups = np.where(titles.channel == "", titles.title, titles.channel)
rest, test = next(GroupShuffleSplit(1, test_size=0.2, random_state=1).split(titles, groups=groups))
train, tune = next(GroupShuffleSplit(1, test_size=0.2, random_state=2).split(rest, groups=groups[rest]))
train, tune = titles.iloc[rest[train]], titles.iloc[rest[tune]]
test = titles.iloc[test]
print({n: d.learning.value_counts().to_dict() for n, d in (("train", train), ("tune", tune), ("test", test))})

courses = courses[courses.title.map(lambda t: len(words(t)) >= 3)].sample(3000, random_state=1)
x = matrix(list(train.title) + list(courses.title))
y = np.array(list(train.learning) + [1] * len(courses), dtype=np.float32)
youtube_learning = train.learning.sum()
# Both sides weigh the same, and real video titles count for more than course titles.
weight = np.concatenate([
    np.where(train.learning == 1, 0.35 / youtube_learning, 0.5 / (train.learning == 0).sum()),
    np.full(len(courses), 0.15 / len(courses)),
])
weight = (weight / weight.mean()).astype(np.float32)

model = tf.keras.Sequential([
    tf.keras.Input((SIZE,)),
    tf.keras.layers.Dropout(0.3),
    tf.keras.layers.Dense(24, activation="relu", kernel_regularizer=tf.keras.regularizers.l2(1e-4)),
    tf.keras.layers.Dropout(0.4),
    tf.keras.layers.Dense(1, activation="sigmoid"),
])
model.compile("adam", "binary_crossentropy", weighted_metrics=[])
stop = tf.keras.callbacks.EarlyStopping("val_loss", patience=3, restore_best_weights=True)
tune_weight = np.where(tune.learning == 1, 0.5 / tune.learning.sum(), 0.5 / (tune.learning == 0).sum()) * len(tune)
model.fit(x, y, sample_weight=weight, epochs=30, batch_size=128, verbose=0, callbacks=[stop],
          validation_data=(matrix(tune.title), tune.learning.values.astype("float32"), tune_weight.astype("float32")))

converter = tf.lite.TFLiteConverter.from_keras_model(model)
converter.optimizations = [tf.lite.Optimize.DEFAULT]
data = converter.convert()
open(f"{out}/title_classifier.tflite", "wb").write(data)

# Everything below measures the finished file, not the training model.
runner = tf.lite.Interpreter(model_content=data)
runner.allocate_tensors()
inp, outp = runner.get_input_details()[0]["index"], runner.get_output_details()[0]["index"]


def predict(items):
    result = []
    for row in matrix(items):
        runner.set_tensor(inp, row[None])
        runner.invoke()
        result.append(float(runner.get_tensor(outp)[0, 0]))
    return np.array(result)


def report(name, data, low, high):
    p, real = predict(data.title), data.learning.values
    balanced = ((p >= 0.5)[real == 1].mean() + (p < 0.5)[real == 0].mean()) / 2
    print(f"{name}: balanced accuracy {balanced:.3f}")
    for label, chosen, truth in (("learning", p >= high, 1), ("entertainment", p <= low, 0)):
        share = [(chosen[real == k]).mean() for k in (0, 1)]
        # Precision as it would be if both kinds were equally common.
        precision = share[truth] / max(sum(share), 1e-9)
        print(f"  says {label}: {share[truth]:.2f} of real {label} titles, "
              f"{share[1 - truth]:.2f} of the others, balanced precision {precision:.3f}")
    print(f"  unsure: {((p > low) & (p < high)).mean():.2f}")
    return p


for low, high in ((0.5, 0.5), (0.4, 0.6), (0.3, 0.7), (0.25, 0.75), (0.2, 0.8)):
    print("limits", low, high)
    report("tune", tune, low, high)
low, high = 0.2, 0.7  # chosen on the tuning titles: strict before calling anything entertainment
print("FINAL"); p = report("test", test, low, high)
print("file size", len(data))
samples = ["Physics class 12 chapter 1 in one shot", "Learn Python in 10 minutes", "Photosynthesis explained",
           "How to solve quadratic equations", "Funny cat compilation #shorts", "Official music video", "GTA 5 funny moments",
           "Bigg Boss latest episode promo", "India vs Australia highlights", "UPSC current affairs lecture",
           "My morning routine", "Wait for the end 😂😂 #shorts #viral #trending", "History of the Roman Empire documentary",
           "Prank on my brother gone wrong", "IELTS speaking tips band 9"]
for s, v in zip(samples, predict(samples)): print(f"{v:.2f} {s}")
cases = samples + list(test.title.sample(35, random_state=4))
json.dump([{"title": t, "slots": sorted(slots(t)), "score": round(float(v), 4)} for t, v in zip(cases, predict(cases))],
          open(f"{out}/title_cases.json", "w"), ensure_ascii=True)
```
