# Phase 8: Reports and assistant

## 1. What was built

| Part | What it does |
|---|---|
| **Reports** | Today, yesterday, 7 days or 30 days: averages, score chart, top apps, good days in a row, and how often you stopped in time |
| Comparison | Each number is compared with the same length of time before. Today is not compared, because it is not over. |
| **Save as PDF / CSV** | You choose the place in Android's own file picker, so no storage permission is needed |
| **Assistant** | Answers questions such as "How long did I use YouTube yesterday?" and gives tips from your own numbers |
| **Evening review** | An optional notification at about 20:30. Off until you turn it on in Settings. |

### What the assistant is, and what it is not

It works completely offline. It finds the subject of your question by its words, looks up your numbers and writes an answer. It is **not** a large language model like ChatGPT: such a model would need internet access, or a download of several gigabytes. The benefit is that it never makes up a number, and that nothing leaves your phone. The only trained AI model in the app is the title classifier from Phase 5. Questions must be in English.

## 2. Run and test

1. Open **Reports** and tap **7 days**. A new installation has at most a few days of history.
2. Tap a column in the score chart, then **All days**.
3. Tap **Save as PDF**, choose a folder and open the file.
4. Open **Assistant** and tap the suggested questions. Then type your own.
5. **Settings** > **Evening review**: turn it on and allow notifications.

## 3. Dependencies and permissions

Nothing new. PDF files are made with Android's own `PdfDocument`.

## 4. Common errors

| Problem | Solution |
|---|---|
| "No phone use was recorded" | Allow Usage Access, then use the phone for a while. |
| No "less than before" text | There is no earlier history to compare with yet. |
| "I did not understand that" | Use words such as score, time, apps, focus, shorts, yesterday, week, or the exact name of an app. |
| The evening review comes late | Android delays background work. Set the battery use of SmartFocus to **Unrestricted**. |

## 5. New and changed files

Paths start from the `SmartFocusAI` folder.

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
        versionCode = 8
        versionName = "0.8.0"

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
import com.smartfocus.ai.data.DataEraser
import com.smartfocus.ai.data.blocking.InterruptionRepository
import com.smartfocus.ai.data.db.SmartFocusDatabase
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.focus.FocusRepository
import com.smartfocus.ai.data.report.ReportRepository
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

    val reportRepository by lazy {
        ReportRepository(usageRepository, database.usageDao(), database.detectionDao())
    }

    /** Lets WorkManager start when it is first used, instead of before the app is ready. */
    override val workManagerConfiguration = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        UsageSyncWorker.schedule(this)
    }
}
```

### `AnswerWriter.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/assistant`

```kotlin
package com.smartfocus.ai.assistant

import android.content.Context
import android.text.format.DateFormat
import com.smartfocus.ai.R
import com.smartfocus.ai.data.report.Period
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.report.Summary
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.usage.disciplineScore
import com.smartfocus.ai.ui.components.dateText
import com.smartfocus.ai.ui.components.durationText
import com.smartfocus.ai.ui.components.inSentence
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** An answer, and the place in the app that helps you act on it. */
data class Answer(val text: String, val place: Place? = null)

/** Writes answers from your own numbers. Nothing is made up: a missing number is left out. */
class AnswerWriter(private val context: Context) {
    private val resources get() = context.resources

    fun answer(question: Question, report: Report, settings: AppSettings): Answer {
        val now = report.current
        val period = text(report.period.inSentence)
        if (question.topic == Topic.Unknown) return Answer(text(R.string.answer_unknown))
        if (!now.hasUsage && question.topic != Topic.Focus) return Answer(text(R.string.answer_no_data, period))
        return when (question.topic) {
            Topic.Review -> Answer(review(report))
            Topic.Time -> Answer(lines(time(report), change(report) { it.screenTime }))
            Topic.App -> Answer(app(question.app, report))
            Topic.TopApps -> Answer(topApps(report))
            Topic.Score -> Answer(score(report))
            Topic.Distractions -> distractions(report)
            Topic.Focus -> focus(report)
            Topic.PeakTime -> peak(report)
            Topic.Compare -> Answer(compare(report))
            Topic.Tips -> tips(report, settings)
            Topic.Unknown -> error("Answered above")
        }
    }

    /** Also used for the daily notification. */
    fun review(report: Report): String = lines(
        time(report),
        report.current.score?.let { text(R.string.answer_score, it) },
        report.current.detected?.let { text(R.string.answer_detected, it) },
        interruptions(report.current),
        report.apps.firstOrNull()?.let { text(R.string.answer_top_app, it.label, duration(it.time)) },
        focusTime(report),
    )

    private fun time(report: Report): String {
        val now = report.current
        val sentence = if (report.period.days == 1) R.string.answer_time else R.string.answer_time_average
        return text(
            sentence,
            text(report.period.inSentence),
            duration(now.screenTime),
            duration(now.productive),
            duration(now.unproductive),
        )
    }

    private fun change(report: Report, value: (Summary) -> Duration): String? {
        val previous = report.previous ?: return null
        val change = value(report.current) - value(previous)
        return when {
            change.absoluteValue < 1.minutes -> text(R.string.change_same)
            change > Duration.ZERO -> text(R.string.change_more, duration(change))
            else -> text(R.string.change_less, duration(-change))
        }
    }

    private fun app(name: String?, report: Report): String {
        val period = text(report.period.inSentence)
        val app = report.apps.find { it.label == name } ?: return text(R.string.answer_app_unused, name.orEmpty(), period)
        val opened = resources.getQuantityString(R.plurals.opened_times, app.opens, app.opens)
        return text(R.string.answer_app, app.label, duration(app.time), period, opened)
    }

    private fun topApps(report: Report): String = lines(
        text(R.string.answer_top_apps, text(report.period.inSentence)),
        *report.apps.take(5).map { text(R.string.answer_list_item, it.label, duration(it.time)) }.toTypedArray(),
    )

    private fun score(report: Report): String {
        val now = report.current
        val score = now.score ?: return text(R.string.answer_no_score, text(report.period.inSentence))
        val best = now.bestDay?.takeIf { report.period.days > 1 }
        return lines(
            text(R.string.answer_score_period, text(report.period.inSentence), score),
            best?.let { text(R.string.answer_best_day, context.dateText(it.date), it.disciplineScore() ?: 0) },
            if (report.streak > 1) text(R.string.answer_streak, report.streak) else null,
        )
    }

    private fun distractions(report: Report): Answer {
        val now = report.current
        val detected = now.detected ?: return Answer(text(R.string.answer_detection_off), Place.Settings)
        val shortVideos = now.shortVideos ?: Duration.ZERO
        val sentence = if (report.period.days == 1) R.string.answer_short_videos else R.string.answer_short_videos_average
        return Answer(
            lines(
                text(sentence, text(report.period.inSentence), duration(shortVideos)),
                text(R.string.answer_detected, detected),
                interruptions(now),
            ),
        )
    }

    private fun interruptions(now: Summary): String? =
        if (now.interruptionsShown == 0) null
        else text(R.string.answer_interruptions, now.interruptionsLeft, now.interruptionsShown)

    private fun focusTime(report: Report): String? {
        val time = report.current.focusTime
        return if (time == Duration.ZERO) null else text(R.string.answer_focus, duration(time))
    }

    private fun focus(report: Report) = Answer(
        focusTime(report) ?: text(R.string.answer_no_focus, text(report.period.inSentence)),
        Place.Focus,
    )

    private fun peak(report: Report): Answer {
        val hour = report.peakHour ?: return Answer(text(R.string.answer_no_peak))
        return Answer(text(R.string.answer_peak, text(report.period.inSentence), hour(hour), hour(hour + 1)), Place.Focus)
    }

    private fun compare(report: Report): String {
        val previous = report.previous ?: return text(R.string.answer_no_comparison)
        val now = report.current
        return lines(
            text(R.string.answer_compare, text(report.period.inSentence)),
            text(R.string.answer_list_item, text(R.string.stat_screen_time), change(report) { it.screenTime }.orEmpty()),
            text(R.string.answer_list_item, text(R.string.stat_productive), change(report) { it.productive }.orEmpty()),
            text(R.string.answer_list_item, text(R.string.stat_unproductive), change(report) { it.unproductive }.orEmpty()),
            if (now.score != null && previous.score != null) {
                text(R.string.answer_score_change, previous.score, now.score)
            } else {
                null
            },
        )
    }

    private fun tips(report: Report, settings: AppSettings): Answer {
        val tips = tipsFor(report, settings)
        return Answer(tips.joinToString("\n\n", transform = ::tipText), tips.firstNotNullOfOrNull { it.place })
    }

    private fun tipText(tip: Tip): String = when (tip) {
        is Tip.PlanFocusAt -> text(R.string.tip_peak, hour(tip.hour), hour(tip.hour + 1))
        is Tip.LimitApp -> text(R.string.tip_limit_app, tip.app, duration(tip.perDay), duration(tip.limitMinutes.minutes))
        is Tip.LimitShortVideos -> text(R.string.tip_limit_videos, duration(tip.perDay), duration(tip.limitMinutes.minutes))
        is Tip.BlockInsteadOfWarn -> text(R.string.tip_block, tip.left, tip.shown)
        is Tip.SortApps -> text(R.string.tip_sort, duration(tip.perDay))
        Tip.TryFocusSession -> text(R.string.tip_focus)
        Tip.KeepGoing -> text(R.string.tip_keep_going)
    }

    /** For example "9 PM" or "21:00", as set on the phone. */
    private fun hour(hour: Int): String {
        val locale = resources.configuration.locales[0]
        val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h a"
        return LocalTime.of(hour % 24, 0).format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    private fun duration(value: Duration) = resources.durationText(value)

    private fun text(id: Int, vararg values: Any) = context.getString(id, *values)

    private fun lines(vararg lines: String?) = lines.filterNotNull().joinToString("\n")
}
```

### `Question.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/assistant`

```kotlin
package com.smartfocus.ai.assistant

import com.smartfocus.ai.data.report.Period

/** What a question is about. */
enum class Topic { Review, Time, App, TopApps, Score, Distractions, Focus, PeakTime, Compare, Tips, Unknown }

/** A question the assistant can look up. [app] is the name of the app for [Topic.App]. */
data class Question(val topic: Topic, val period: Period, val app: String? = null)

/** Words that point to a topic. The first topic with a match wins, so special ones come first. */
private val topicWords = listOf(
    Topic.PeakTime to setOf("when", "hour"),
    Topic.Compare to setOf("compare", "compared", "progress", "improving", "improved", "difference", "trend"),
    Topic.Tips to setOf("tip", "tips", "advice", "improve", "reduce", "habit", "habits", "suggest", "should", "plan"),
    Topic.Focus to setOf("focus", "focused", "session", "sessions", "pomodoro"),
    Topic.Score to setOf("score", "discipline", "streak", "points"),
    Topic.Distractions to setOf(
        "short", "shorts", "reel", "reels", "video", "videos", "scroll", "scrolling",
        "distraction", "distractions", "distracted", "distracting", "blocked", "interrupted",
    ),
    Topic.TopApps to setOf("app", "apps", "most", "top"),
    Topic.Time to setOf("time", "long", "much", "hours", "minutes", "screen", "spent", "spend"),
    Topic.Review to setOf("review", "summary", "summarise", "summarize", "day", "report", "doing"),
)

private val periodWords = listOf(
    Period.Yesterday to setOf("yesterday"),
    Period.Month to setOf("month", "monthly", "30"),
    Period.Week to setOf("week", "weekly", "7"),
    Period.Today to setOf("today", "now"),
)

/** One day says little about habits and trends, so these topics look at a week. */
private val weeklyTopics = setOf(Topic.PeakTime, Topic.Compare, Topic.Tips)

/** Finds out what a typed question is about, by its words. [apps] are the names of your apps. */
fun understand(text: String, apps: Collection<String>): Question {
    val words = text.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
    val sentence = words.joinToString(" ", " ", " ")
    val period = periodWords.firstOrNull { (_, names) -> words.any { it in names } }?.first

    // The longest name first, so that "YouTube Music" is not mistaken for "YouTube".
    val app = apps.sortedByDescending { it.length }.find { name ->
        val nameWords = name.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        nameWords.isNotEmpty() && sentence.contains(nameWords.joinToString(" ", " ", " "))
    }
    val topic = topicWords.firstOrNull { (_, names) -> words.any { it in names } }?.first
    return when {
        app != null && topic !in setOf(Topic.PeakTime, Topic.Tips, Topic.Compare) ->
            Question(Topic.App, period ?: Period.Today, app)
        topic != null -> question(topic, period)
        period != null -> Question(Topic.Review, period)
        else -> Question(Topic.Unknown, Period.Today)
    }
}

/** Comparing and habits need more than one day, even if you asked about today. */
private fun question(topic: Topic, period: Period?) = Question(
    topic = topic,
    period = when {
        topic !in weeklyTopics -> period ?: Period.Today
        period == Period.Month -> Period.Month
        else -> Period.Week
    },
)
```

### `Tips.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/assistant`

```kotlin
package com.smartfocus.ai.assistant

import com.smartfocus.ai.data.report.GOOD_SCORE
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.data.usage.UsageKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** Where in SmartFocus you can follow a tip. */
enum class Place { Focus, Settings, Apps }

/** Advice that follows from your own numbers. */
sealed interface Tip {
    val place: Place?

    data class PlanFocusAt(val hour: Int) : Tip {
        override val place = Place.Focus
    }

    data class LimitApp(val app: String, val perDay: Duration, val limitMinutes: Int) : Tip {
        override val place = Place.Focus
    }

    data class LimitShortVideos(val perDay: Duration, val limitMinutes: Int) : Tip {
        override val place = Place.Focus
    }

    data class BlockInsteadOfWarn(val shown: Int, val left: Int) : Tip {
        override val place = Place.Settings
    }

    data class SortApps(val perDay: Duration) : Tip {
        override val place = Place.Apps
    }

    data object TryFocusSession : Tip {
        override val place = Place.Focus
    }

    data object KeepGoing : Tip {
        override val place = null
    }
}

private const val MAX_TIPS = 3
private val limits = listOf(10, 15, 30, 45, 60, 90, 120)

/** A limit a little below what you use now. A small step is easier to keep than a big one. */
private fun limitBelow(perDay: Duration): Int =
    limits.lastOrNull { it.minutes <= perDay * 0.8 } ?: limits.first()

/** The most useful tips first, at most three. */
fun tipsFor(report: Report, settings: AppSettings): List<Tip> {
    val now = report.current
    if (!now.hasUsage) return emptyList()
    val usedDays = now.days.count { it.screenTime > Duration.ZERO }

    val tips = buildList {
        report.peakHour?.let { add(Tip.PlanFocusAt(it)) }

        val shortVideos = now.shortVideos ?: Duration.ZERO
        if (shortVideos >= 15.minutes && settings.shortVideoLimitMinutes == null) {
            add(Tip.LimitShortVideos(shortVideos, limitBelow(shortVideos)))
        }
        report.apps.firstOrNull { it.category.kind == UsageKind.Unproductive }?.let { app ->
            val perDay = app.time / usedDays
            if (perDay >= 20.minutes) add(Tip.LimitApp(app.label, perDay, limitBelow(perDay)))
        }
        val oftenIgnored = now.interruptionsShown >= 5 && now.interruptionsLeft * 2 < now.interruptionsShown
        if (oftenIgnored && settings.distractionResponse == DistractionResponse.Warn) {
            add(Tip.BlockInsteadOfWarn(now.interruptionsShown, now.interruptionsLeft))
        }
        if (now.uncategorised >= 30.minutes) add(Tip.SortApps(now.uncategorised))
        if (now.focusTime == Duration.ZERO && (now.score ?: 0) < GOOD_SCORE) add(Tip.TryFocusSession)
    }
    return tips.take(MAX_TIPS).ifEmpty { listOf(Tip.KeepGoing) }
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

    /** Everything found in a period, except what was judged as learning. */
    @Query(
        """
        SELECT * FROM detections
        WHERE date BETWEEN :first AND :last AND (verdict IS NULL OR verdict != 'Learning')
        """,
    )
    fun between(first: LocalDate, last: LocalDate): Flow<List<DetectionEntity>>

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

data class AppTotalRow(val label: String, val category: AppCategory, val millis: Long, val opens: Int)

data class AppSessionRow(
    val packageName: String,
    val category: AppCategory,
    val startMillis: Long,
    val endMillis: Long,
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

    @Query(
        """
        SELECT a.label AS label, a.category AS category,
            SUM(s.endMillis - s.startMillis) AS millis, SUM(s.isOpening) AS opens
        FROM sessions s JOIN apps a ON a.packageName = s.packageName
        WHERE s.date BETWEEN :first AND :last
        GROUP BY a.packageName ORDER BY millis DESC
        """,
    )
    fun appTotals(first: LocalDate, last: LocalDate): Flow<List<AppTotalRow>>

    @Query(
        """
        SELECT s.packageName AS packageName, a.category AS category, s.startMillis AS startMillis,
            s.endMillis AS endMillis
        FROM sessions s JOIN apps a ON a.packageName = s.packageName
        WHERE s.date BETWEEN :first AND :last
        """,
    )
    fun appSessions(first: LocalDate, last: LocalDate): Flow<List<AppSessionRow>>

    @Query("SELECT label FROM apps")
    suspend fun appNames(): List<String>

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

### `Report.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/report`

```kotlin
package com.smartfocus.ai.data.report

import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.data.usage.disciplineScore
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/** The time a report is about. [daysAgo] says how many days ago it ended. */
enum class Period(val days: Int, val daysAgo: Int) {
    Today(1, 0),
    Yesterday(1, 1),
    Week(7, 0),
    Month(30, 0),
}

/** From this score a day counts as a good day. */
const val GOOD_SCORE = 75

/** Peak hours are only named when there is at least this much unproductive time to judge. */
private val ENOUGH_FOR_PEAK = 30.minutes

/** Totals and averages for some days. Averages leave out days on which the phone was not used. */
data class Summary(val days: List<DayUsage>) {
    private val usedDays = days.filter { it.screenTime > Duration.ZERO }
    private val monitoredDays = days.filter { it.shortVideoTime != null }

    val hasUsage: Boolean = usedDays.isNotEmpty()
    val screenTime: Duration = usedDays.averageOf { it.screenTime }
    val productive: Duration = usedDays.averageOf { it.timeFor(UsageKind.Productive) }
    val unproductive: Duration = usedDays.averageOf { it.timeFor(UsageKind.Unproductive) }
    val uncategorised: Duration = usedDays.averageOf { it.timeByCategory[AppCategory.Uncategorised] ?: Duration.ZERO }
    val score: Int? = days.mapNotNull { it.disciplineScore() }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()

    /** The next two are null when screen detection was not working. */
    val shortVideos: Duration? =
        monitoredDays.takeIf { it.isNotEmpty() }?.averageOf { it.shortVideoTime ?: Duration.ZERO }
    val detected: Int? = monitoredDays.takeIf { it.isNotEmpty() }?.sumOf { it.distractionsDetected ?: 0 }

    val interruptionsShown: Int = days.sumOf { it.interruptionsShown }
    val interruptionsLeft: Int = days.sumOf { it.distractionsInterrupted ?: 0 }

    /** The total, not an average. */
    val focusTime: Duration = days.fold(Duration.ZERO) { sum, day -> sum + (day.focusTime ?: Duration.ZERO) }

    val bestDay: DayUsage? = days.filter { it.disciplineScore() != null }.maxByOrNull { it.disciplineScore() ?: 0 }

    private fun List<DayUsage>.averageOf(value: (DayUsage) -> Duration): Duration =
        if (isEmpty()) Duration.ZERO else fold(Duration.ZERO) { sum, day -> sum + value(day) } / size
}

/** One app's total in a period. */
data class AppTotal(val label: String, val category: AppCategory, val time: Duration, val opens: Int)

data class Report(
    val period: Period,
    val current: Summary,
    /** The same number of days just before, or null when there is nothing fair to compare with. */
    val previous: Summary?,
    /** Every app used, longest first. */
    val apps: List<AppTotal>,
    /** The hour of the day, from 0 to 23, with the most unproductive time, or null. */
    val peakHour: Int?,
    /** Good days in a row up to today. */
    val streak: Int,
)

/** Today is not over, so it can add to the streak but cannot break it. */
fun streakOf(days: List<DayUsage>): Int {
    fun DayUsage.isGood() = (disciplineScore() ?: 0) >= GOOD_SCORE
    val today = days.lastOrNull() ?: return 0
    return days.dropLast(1).takeLastWhile { it.isGood() }.size + if (today.isGood()) 1 else 0
}

/** Adds up [times] per hour of the day and returns the hour with the most. */
fun peakHourOf(times: List<LongRange>, zone: ZoneId): Int? {
    val perHour = LongArray(24)
    times.forEach { time ->
        var start = Instant.ofEpochMilli(time.first).atZone(zone)
        val end = Instant.ofEpochMilli(time.last).atZone(zone)
        while (start < end) {
            val hourEnd = start.plusHours(1).withMinute(0).withSecond(0).withNano(0)
            val partEnd = minOf(hourEnd, end)
            perHour[start.hour] += partEnd.toInstant().toEpochMilli() - start.toInstant().toEpochMilli()
            start = partEnd
        }
    }
    return if (perHour.sum().milliseconds < ENOUGH_FOR_PEAK) null else perHour.indices.maxBy { perHour[it] }
}
```

### `ReportRepository.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/data/report`

```kotlin
package com.smartfocus.ai.data.report

import com.smartfocus.ai.data.db.DetectionDao
import com.smartfocus.ai.data.db.UsageDao
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.data.usage.UsageRepository
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Enough for the last month and the month before it. */
private const val HISTORY_DAYS = 60

/** Puts together reports from the history on this phone. */
class ReportRepository(
    private val usageRepository: UsageRepository,
    private val usageDao: UsageDao,
    private val detectionDao: DetectionDao,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    fun report(period: Period): Flow<Report> {
        val last = usageRepository.today().minusDays(period.daysAgo.toLong())
        val first = last.minusDays(period.days - 1L)
        return combine(
            usageRepository.lastDays(HISTORY_DAYS),
            usageDao.appTotals(first, last),
            usageDao.appSessions(first, last),
            detectionDao.between(first, last),
        ) { history, apps, sessions, detections ->
            val untilLast = history.dropLast(period.daysAgo)
            val previous = Summary(untilLast.dropLast(period.days).takeLast(period.days))
            // Short videos in apps that count as unproductive are already part of the app's own time.
            val unproductive = sessions.filter { it.category.kind == UsageKind.Unproductive }
            val unproductiveApps = unproductive.map { it.packageName }.toSet()
            val otherDistractions = detections.filter { it.packageName !in unproductiveApps }
            Report(
                period = period,
                current = Summary(untilLast.takeLast(period.days)),
                // Today is not over, so comparing it with a whole day would not be fair.
                previous = previous.takeIf { it.hasUsage && period != Period.Today },
                apps = apps.map { AppTotal(it.label, it.category, it.millis.milliseconds, it.opens) },
                peakHour = peakHourOf(
                    unproductive.map { it.startMillis..it.endMillis } +
                        otherDistractions.map { it.startMillis..it.endMillis },
                    zone(),
                ),
                streak = streakOf(history),
            )
        }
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
    /** During focus time: true blocks the chosen apps completely, false only distracting content. */
    val focusBlocksWholeApps: Boolean = true,
    /** The most short-video time per day in all apps together, or null for no limit. */
    val shortVideoLimitMinutes: Int? = null,
    /** Shows a review of your day in a notification each evening. */
    val dailyReview: Boolean = false,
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
            saved[DAILY_REVIEW] = new.dailyReview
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
            dailyReview = saved[DAILY_REVIEW] ?: default.dailyReview,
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
        val DAILY_REVIEW = booleanPreferencesKey("daily_review")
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
    val interruptionsShown: Int = 0,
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

    fun lastSevenDays(): Flow<List<DayUsage>> = lastDays(VISIBLE_DAYS.toInt())

    /** The last days, oldest first, ending today. Days without phone use are included. */
    fun lastDays(count: Int): Flow<List<DayUsage>> {
        val today = today()
        val first = today.minusDays(count - 1L)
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
            (0L until count).map { offset ->
                val date = first.plusDays(offset)
                DayUsage(
                    date = date,
                    timeByCategory = byDate[date].orEmpty().timeByCategory { judged[date to it.packageName] },
                    distractionsDetected = detections[date]?.count,
                    shortVideoTime = detections[date]?.shortVideoMillis?.milliseconds,
                    focusTime = focused[date]?.sumOf { it.plan.focusedUntil(it.endedAt ?: now) }?.milliseconds,
                    distractionsInterrupted = interruptedDays[date]?.left,
                    interruptionsShown = interruptedDays[date]?.shown ?: 0,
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

    /** The names of all apps that were ever used. */
    suspend fun appNames(): List<String> = dao.appNames()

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
            onOpenFocus = { navController.openTab(TopLevelDestination.Focus) },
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

### `AssistantScreen.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/assistant`

```kotlin
package com.smartfocus.ai.ui.assistant

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.assistant.Place
import com.smartfocus.ai.ui.components.SectionCard

private val suggestions = listOf(
    R.string.ask_review,
    R.string.ask_tips,
    R.string.ask_peak,
    R.string.ask_top_apps,
    R.string.ask_compare,
    R.string.ask_shorts,
)

@Composable
fun AssistantScreen(
    onOpen: (Place) -> Unit,
    viewModel: AssistantViewModel = viewModel(factory = AssistantViewModel.Factory),
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    AssistantContent(messages, viewModel::ask, onOpen)
}

@Composable
internal fun AssistantContent(messages: List<Message>, onAsk: (String) -> Unit, onOpen: (Place) -> Unit) {
    val list = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) list.animateScrollToItem(messages.size) // The introduction comes first
    }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)) {
        LazyColumn(
            state = list,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        ) {
            item { Introduction() }
            items(messages) { MessageBubble(it, onOpen) }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            suggestions.forEach { id ->
                val question = stringResource(id)
                SuggestionChip(onClick = { onAsk(question) }, label = { Text(question) })
            }
        }
        QuestionField(onAsk)
    }
}

@Composable
private fun Introduction() {
    SectionCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.assistant_intro), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = stringResource(R.string.assistant_limits),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun MessageBubble(message: Message, onOpen: (Place) -> Unit) {
    Box(
        contentAlignment = if (message.fromYou) Alignment.CenterEnd else Alignment.CenterStart,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (message.fromYou) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    // Answers are read aloud by a screen reader as soon as they appear.
                    modifier = if (message.fromYou) {
                        Modifier
                    } else {
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    },
                )
                message.place?.let { place ->
                    TextButton(onClick = { onOpen(place) }) {
                        Text(
                            stringResource(
                                when (place) {
                                    Place.Focus -> R.string.open_focus
                                    Place.Settings -> R.string.open_settings
                                    Place.Apps -> R.string.review_apps
                                },
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionField(onAsk: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    fun send() {
        if (text.isBlank()) return
        onAsk(text)
        text = ""
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.assistant_question)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { send() }),
            modifier = Modifier.weight(1f),
        )
        Button(onClick = ::send, enabled = text.isNotBlank()) { Text(stringResource(R.string.assistant_ask)) }
    }
}
```

### `AssistantViewModel.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/assistant`

```kotlin
package com.smartfocus.ai.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.assistant.AnswerWriter
import com.smartfocus.ai.assistant.Place
import com.smartfocus.ai.assistant.understand
import com.smartfocus.ai.data.report.ReportRepository
import com.smartfocus.ai.data.settings.SettingsStore
import com.smartfocus.ai.data.usage.UsageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class Message(val text: String, val fromYou: Boolean, val place: Place? = null)

/** Keeps the conversation until the app closes. It is never saved. */
class AssistantViewModel(
    private val reports: ReportRepository,
    private val usageRepository: UsageRepository,
    private val settingsStore: SettingsStore,
    private val writer: AnswerWriter,
) : ViewModel() {
    val messages: StateFlow<List<Message>> field = MutableStateFlow(emptyList<Message>())

    /** Answers appear in the order of the questions, even when you ask quickly. */
    private val answering = Mutex()

    fun ask(text: String) {
        val asked = text.trim().ifEmpty { return }
        viewModelScope.launch {
            answering.withLock {
                messages.update { it + Message(asked, fromYou = true) }
                usageRepository.sync()
                val question = understand(asked, usageRepository.appNames())
                val report = reports.report(question.period).first()
                val answer = writer.answer(question, report, settingsStore.settings.first())
                messages.update { it + Message(answer.text, fromYou = false, answer.place) }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                AssistantViewModel(app.reportRepository, app.usageRepository, app.settingsStore, AnswerWriter(app))
            }
        }
    }
}
```

### `Formatting.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import android.content.Context
import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import com.smartfocus.ai.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration

/** For example "3h 25m", "2h", "40m" or "<1m". */
fun Resources.durationText(duration: Duration): String {
    val hours = duration.inWholeHours.toInt()
    val minutes = (duration.inWholeMinutes % 60).toInt()
    return when {
        duration > Duration.ZERO && duration.inWholeMinutes == 0L -> getString(R.string.duration_under_minute)
        hours == 0 -> getString(R.string.duration_minutes, minutes)
        minutes == 0 -> getString(R.string.duration_hours, hours)
        else -> getString(R.string.duration_hours_minutes, hours, minutes)
    }
}

@Composable
fun formatDuration(duration: Duration): String = LocalResources.current.durationText(duration)

/** For example "Tuesday, 29 December", in the order your language uses. */
@Composable
fun formatDate(date: LocalDate): String = date.format("EEEEdMMMM", LocalConfiguration.current.locales[0])

/** For example "29 Tue", in the order your language uses. */
@Composable
fun formatShortDate(date: LocalDate): String = date.format("EEEd", LocalConfiguration.current.locales[0])

/** For example "29 Dec". */
@Composable
fun formatDayMonth(date: LocalDate): String = date.format("dMMM", LocalConfiguration.current.locales[0])

/** The same as [formatDate], for text that is not shown by Compose. */
fun Context.dateText(date: LocalDate, parts: String = "EEEEdMMMM"): String =
    date.format(parts, resources.configuration.locales[0])

private fun LocalDate.format(parts: String, locale: Locale): String =
    format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, parts), locale))
```

### `PeriodLabels.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

import androidx.annotation.StringRes
import com.smartfocus.ai.R
import com.smartfocus.ai.data.report.Period

@get:StringRes
val Period.label: Int
    get() = when (this) {
        Period.Today -> R.string.today
        Period.Yesterday -> R.string.period_yesterday
        Period.Week -> R.string.period_week
        Period.Month -> R.string.period_month
    }

/** The period as the end of a sentence, for example "in the last 7 days". */
@get:StringRes
val Period.inSentence: Int
    get() = when (this) {
        Period.Today -> R.string.period_in_today
        Period.Yesterday -> R.string.period_in_yesterday
        Period.Week -> R.string.period_in_week
        Period.Month -> R.string.period_in_month
    }
```

### `TileGrid.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/components`

```kotlin
package com.smartfocus.ai.ui.components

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** One number with its name. [note] can say how it changed. */
data class Tile(val label: String, val value: String, val note: String? = null)

/** Numbers in small cards, two per row, or one per row when you use very large text. */
@Composable
fun TileGrid(tiles: List<Tile>, modifier: Modifier = Modifier) {
    val perRow = if (LocalDensity.current.fontScale >= 1.5f) 1 else 2
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(perRow).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(IntrinsicSize.Min),
            ) {
                row.forEach { TileCard(it, Modifier.weight(1f).fillMaxHeight()) }
                if (row.size < perRow) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TileCard(tile: Tile, modifier: Modifier = Modifier) {
    // Merged so a screen reader reads the label and value together.
    SectionCard(modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = tile.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(tile.value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        tile.note?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
```

### `StatTiles.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/dashboard`

```kotlin
package com.smartfocus.ai.ui.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.ui.components.Tile
import com.smartfocus.ai.ui.components.TileGrid
import com.smartfocus.ai.ui.components.formatDuration

/** The day's main numbers. Numbers that were not measured are left out. */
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
    TileGrid(tiles.map { (label, value) -> Tile(stringResource(label), value) }, modifier)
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
import com.smartfocus.ai.assistant.Place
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
    onOpenFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.Dashboard.route,
        modifier = modifier,
    ) {
        composable(TopLevelDestination.Dashboard.route) { DashboardScreen(onReviewApps, onOpenSettings) }
        composable(TopLevelDestination.Assistant.route) {
            AssistantScreen(
                onOpen = { place ->
                    when (place) {
                        Place.Focus -> onOpenFocus()
                        Place.Settings -> onOpenSettings()
                        Place.Apps -> onReviewApps()
                    }
                },
            )
        }
        composable(TopLevelDestination.Monitoring.route) { MonitoringScreen() }
        composable(TopLevelDestination.Focus.route) { FocusScreen(onOpenSettings) }
        composable(TopLevelDestination.Reports.route) { ReportsScreen() }
        composable(TopLevelDestination.Settings.route) { SettingsScreen() }
    }
}
```

### `ReportExporter.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/reports`

```kotlin
package com.smartfocus.ai.ui.reports

import android.content.Context
import android.net.Uri
import android.util.Log
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.data.usage.disciplineScore
import java.io.IOException
import kotlin.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ExportFormat { Pdf, Csv }

/** The number of apps that a report lists. */
internal const val TOP_APPS = 8

private const val CSV_HEADER = "date,discipline_score,screen_time_min,productive_min,neutral_min," +
    "unproductive_min,short_videos_min,distractions_detected,interruptions,interruptions_left,focus_min"

/**
 * One line per day, with times in minutes. An empty field means that it was not measured. The
 * names are fixed English words, so that a spreadsheet made once keeps working.
 */
fun Report.toCsv(): String = current.days.joinToString("\r\n", prefix = "$CSV_HEADER\r\n", postfix = "\r\n") { day ->
    listOf(
        day.date,
        day.disciplineScore(),
        day.screenTime.minutes(),
        day.timeFor(UsageKind.Productive).minutes(),
        day.timeFor(UsageKind.Neutral).minutes(),
        day.timeFor(UsageKind.Unproductive).minutes(),
        day.shortVideoTime?.minutes(),
        day.distractionsDetected,
        day.interruptionsShown,
        day.distractionsInterrupted ?: 0,
        (day.focusTime ?: Duration.ZERO).minutes(),
    ).joinToString(",") { it?.toString().orEmpty() }
}

private fun Duration.minutes() = inWholeMinutes

/** Writes a report to the file you chose. */
class ReportExporter(private val context: Context) {

    /** Returns false when the file could not be written, for example because the phone is full. */
    suspend fun export(report: Report, format: ExportFormat, file: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openOutputStream(file, "wt") ?: return@withContext false
            stream.use {
                when (format) {
                    ExportFormat.Pdf -> ReportPdf(context).write(report, it)
                    ExportFormat.Csv -> it.write(report.toCsv().toByteArray())
                }
            }
            true
        } catch (e: IOException) {
            failed(e)
        } catch (e: SecurityException) {
            failed(e)
        }
    }

    private fun failed(e: Exception): Boolean {
        Log.w("ReportExporter", "The report was not saved", e)
        return false
    }
}
```

### `ReportPdf.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/reports`

```kotlin
package com.smartfocus.ai.ui.reports

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import com.smartfocus.ai.R
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.data.usage.disciplineScore
import com.smartfocus.ai.ui.components.dateText
import com.smartfocus.ai.ui.components.durationText
import com.smartfocus.ai.ui.components.label
import java.io.OutputStream
import kotlin.time.Duration

// An A4 page in points, the unit of PDF files.
private const val WIDTH = 595
private const val HEIGHT = 842
private const val MARGIN = 48f
private const val CHART_HEIGHT = 110f

/** Draws a report on A4 pages: the main numbers, a score chart, the top apps and every day. */
class ReportPdf(private val context: Context) {
    private val title = paint(20f, bold = true)
    private val heading = paint(13f, bold = true)
    private val body = paint(10.5f)
    private val small = paint(9f, color = Color.rgb(0x3F, 0x49, 0x48))
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x0B, 0x5C, 0x5A) }
    private val line = Paint().apply {
        color = Color.rgb(0xBE, 0xC9, 0xC7)
        strokeWidth = 0.75f
    }

    private val document = PdfDocument()
    private var page: PdfDocument.Page? = null
    private var pageNumber = 0
    private var y = 0f

    /** Use a new object for each report. */
    fun write(report: Report, output: OutputStream) {
        try {
            startPage()
            header(report)
            numbers(report)
            if (report.period.days > 1) chart(report)
            apps(report)
            days(report)
            page?.let(document::finishPage)
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun header(report: Report) {
        val days = report.current.days
        text(context.getString(R.string.pdf_title), MARGIN, title, advance = 24f)
        val first = context.dateText(days.first().date, "dMMMMyyyy")
        val last = context.dateText(days.last().date, "dMMMMyyyy")
        val dates = if (first == last) first else context.getString(R.string.session_times, first, last)
        text(dates, MARGIN, body, advance = 26f)
    }

    private fun numbers(report: Report) {
        val now = report.current
        val numbers = listOfNotNull(
            R.string.score_title to (now.score?.toString() ?: "–"),
            R.string.stat_screen_time to duration(now.screenTime),
            R.string.stat_productive to duration(now.productive),
            R.string.stat_unproductive to duration(now.unproductive),
            now.shortVideos?.let { R.string.stat_short_videos to duration(it) },
        )
        val totals = listOfNotNull(
            now.detected?.let { R.string.stat_detected to it.toString() },
            now.interruptionsShown.takeIf { it > 0 }?.let {
                R.string.stat_success to context.getString(R.string.success_value, now.interruptionsLeft, it)
            },
            R.string.stat_focus to duration(now.focusTime),
        )
        if (report.period.days > 1) heading(R.string.report_average)
        numbers.forEach { (label, value) -> row(listOf(context.getString(label), value), numberColumns) }
        if (report.period.days > 1) {
            y += 8f
            heading(R.string.report_total)
        }
        totals.forEach { (label, value) -> row(listOf(context.getString(label), value), numberColumns) }
        y += 14f
    }

    private fun chart(report: Report) {
        val days = report.current.days
        heading(R.string.pdf_chart)
        need(CHART_HEIGHT + 34f)
        val left = MARGIN + 24f
        val right = WIDTH - MARGIN
        val bottom = y + CHART_HEIGHT
        listOf(0, 50, 100).forEach { score ->
            val lineY = bottom - CHART_HEIGHT * score / 100
            canvas.drawLine(left, lineY, right, lineY, line)
            canvas.drawText(score.toString(), left - 6f - small.measureText(score.toString()), lineY + 3f, small)
        }
        val slot = (right - left) / days.size
        val barWidth = minOf(24f, slot - 2f)
        days.forEachIndexed { index, day ->
            val score = day.disciplineScore() ?: return@forEachIndexed
            val x = left + slot * index + (slot - barWidth) / 2
            canvas.drawRect(x, bottom - CHART_HEIGHT * score / 100, x + barWidth, bottom, fill)
        }
        val last = context.dateText(days.last().date, "dMMM")
        canvas.drawText(context.dateText(days.first().date, "dMMM"), left, bottom + 14f, small)
        canvas.drawText(last, right - small.measureText(last), bottom + 14f, small)
        y = bottom + 34f
    }

    private fun apps(report: Report) {
        heading(R.string.report_top_apps)
        report.apps.take(TOP_APPS).forEach {
            row(listOf(it.label, duration(it.time), context.getString(it.category.label)), appColumns)
        }
        y += 14f
    }

    private fun days(report: Report) {
        if (report.period.days == 1) return
        heading(R.string.chart_show_days)
        val names = listOf(
            R.string.list_day,
            R.string.list_score,
            R.string.stat_screen_time,
            R.string.stat_productive,
            R.string.stat_unproductive,
        )
        row(names.map(context::getString), dayColumns, small)
        report.current.days.forEach { day ->
            val values = listOf(
                context.dateText(day.date, "EEEdMMM"),
                day.disciplineScore()?.toString() ?: "–",
                duration(day.screenTime),
                duration(day.timeFor(UsageKind.Productive)),
                duration(day.timeFor(UsageKind.Unproductive)),
            )
            row(values, dayColumns)
        }
    }

    private val canvas: Canvas get() = checkNotNull(page).canvas

    private fun startPage() {
        page?.let(document::finishPage)
        page = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, ++pageNumber).create())
        canvas.drawColor(Color.WHITE)
        y = MARGIN + 16f
    }

    /** Continues on a new page when less than [height] is left. */
    private fun need(height: Float) {
        if (y + height > HEIGHT - MARGIN) startPage()
    }

    private fun heading(id: Int) {
        need(60f) // A heading should not stand alone at the end of a page.
        text(context.getString(id), MARGIN, heading, advance = 19f)
    }

    private fun text(text: String, x: Float, paint: Paint, advance: Float) {
        canvas.drawText(text, x, y, paint)
        y += advance
    }

    /** Text that is too long for its column is cut off with an ellipsis. */
    private fun row(values: List<String>, columns: List<Float>, paint: TextPaint = body) {
        need(16f)
        values.forEachIndexed { index, value ->
            val end = columns.getOrNull(index + 1) ?: (WIDTH - MARGIN)
            val fitting = TextUtils.ellipsize(value, paint, end - columns[index] - 8f, TextUtils.TruncateAt.END)
            canvas.drawText(fitting.toString(), columns[index], y, paint)
        }
        y += 16f
    }

    private fun duration(value: Duration) = context.resources.durationText(value)

    private fun paint(size: Float, bold: Boolean = false, color: Int = Color.rgb(0x17, 0x1D, 0x1C)) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

    private companion object {
        val numberColumns = listOf(MARGIN, 260f)
        val appColumns = listOf(MARGIN, 260f, 350f)
        val dayColumns = listOf(MARGIN, 160f, 240f, 340f, 440f)
    }
}
```

### `ReportsScreen.kt`

**Changed** · Folder: `app/src/main/java/com/smartfocus/ai/ui/reports`

```kotlin
package com.smartfocus.ai.ui.reports

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.report.AppTotal
import com.smartfocus.ai.data.report.Period
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.report.Summary
import com.smartfocus.ai.ui.components.OptionChips
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.Tile
import com.smartfocus.ai.ui.components.TileGrid
import com.smartfocus.ai.ui.components.UsageAccessCard
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.label
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@Composable
fun ReportsScreen(viewModel: ReportsViewModel = viewModel(factory = ReportsViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val exported by viewModel.exported.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    // Android's own file picker decides where the file goes, so no storage permission is needed.
    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) {
        if (it != null) viewModel.export(it, ExportFormat.Pdf)
    }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) {
        if (it != null) viewModel.export(it, ExportFormat.Csv)
    }
    LaunchedEffect(exported) {
        val succeeded = exported ?: return@LaunchedEffect
        val message = if (succeeded) R.string.export_done else R.string.export_failed
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        viewModel.exportShown()
    }
    state?.let { current ->
        ReportsContent(current, viewModel::selectPeriod) { format ->
            val name = "smartfocus-${current.report.current.days.last().date}"
            when (format) {
                ExportFormat.Pdf -> savePdf.launch("$name.pdf")
                ExportFormat.Csv -> saveCsv.launch("$name.csv")
            }
        }
    }
}

@Composable
internal fun ReportsContent(
    state: ReportsUiState,
    onSelectPeriod: (Period) -> Unit,
    onExport: (ExportFormat) -> Unit,
) {
    val report = state.report
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (!state.hasAccess) UsageAccessCard(Modifier.fillMaxWidth())
        OptionChips(
            title = stringResource(R.string.report_period),
            options = Period.entries,
            selected = report.period,
            label = { stringResource(it.label) },
            onSelect = onSelectPeriod,
        )
        if (!report.current.hasUsage) {
            SectionCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.report_empty), style = MaterialTheme.typography.bodyLarge)
            }
            return@Column
        }
        if (report.period.days > 1) {
            Text(stringResource(R.string.report_average), style = MaterialTheme.typography.bodyMedium)
        }
        TileGrid(tiles(report))
        if (report.period.days > 1) ScoreChart(report.current.days, Modifier.fillMaxWidth())
        TopAppsCard(report.apps, Modifier.fillMaxWidth())
        ExportCard(onExport, Modifier.fillMaxWidth())
    }
}

@Composable
private fun tiles(report: Report): List<Tile> {
    val now = report.current
    val before = report.previous
    return listOfNotNull(
        now.score?.let { score ->
            Tile(stringResource(R.string.score_title), score.toString(), before?.score?.let { scoreNote(score - it) })
        },
        timeTile(R.string.stat_screen_time, now, before) { it.screenTime },
        timeTile(R.string.stat_productive, now, before) { it.productive },
        timeTile(R.string.stat_unproductive, now, before) { it.unproductive },
        now.shortVideos?.let { Tile(stringResource(R.string.stat_short_videos), formatDuration(it)) },
        now.focusTime.takeIf { it > Duration.ZERO }?.let {
            Tile(stringResource(R.string.stat_focus), formatDuration(it), totalNote(report))
        },
        now.detected?.let { Tile(stringResource(R.string.stat_detected), it.toString(), totalNote(report)) },
        now.interruptionsShown.takeIf { it > 0 }?.let {
            Tile(
                label = stringResource(R.string.stat_success),
                value = stringResource(R.string.success_value, now.interruptionsLeft, it),
                note = stringResource(R.string.success_note),
            )
        },
        report.streak.takeIf { it > 0 }?.let {
            Tile(stringResource(R.string.stat_streak), pluralStringResource(R.plurals.days, it, it))
        },
    )
}

@Composable
private fun totalNote(report: Report): String? =
    if (report.period.days > 1) stringResource(R.string.report_total) else null

@Composable
private fun timeTile(@StringRes label: Int, now: Summary, before: Summary?, time: (Summary) -> Duration): Tile {
    val change = before?.let { time(now) - time(it) }
    val note = when {
        change == null -> null
        change.absoluteValue < 1.minutes -> stringResource(R.string.change_same)
        change > Duration.ZERO -> stringResource(R.string.change_more, formatDuration(change))
        else -> stringResource(R.string.change_less, formatDuration(-change))
    }
    return Tile(stringResource(label), formatDuration(time(now)), note)
}

@Composable
private fun scoreNote(change: Int): String = when {
    change > 0 -> stringResource(R.string.change_more, change.toString())
    change < 0 -> stringResource(R.string.change_less, (-change).toString())
    else -> stringResource(R.string.change_same)
}

@Composable
private fun TopAppsCard(apps: List<AppTotal>, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Text(stringResource(R.string.report_top_apps), style = MaterialTheme.typography.titleMedium)
        apps.take(TOP_APPS).forEach { app ->
            Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(app.label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = stringResource(app.category.label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(formatDuration(app.time), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun ExportCard(onExport: (ExportFormat) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.export_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.export_help), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = { onExport(ExportFormat.Pdf) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.export_pdf))
            }
            OutlinedButton(onClick = { onExport(ExportFormat.Csv) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.export_csv))
            }
        }
    }
}
```

### `ReportsViewModel.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/reports`

```kotlin
package com.smartfocus.ai.ui.reports

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.data.report.Period
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.report.ReportRepository
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReportsUiState(val report: Report, val hasAccess: Boolean)

class ReportsViewModel(
    private val reports: ReportRepository,
    private val usageRepository: UsageRepository,
    private val usageAccess: UsageAccess,
    private val exporter: ReportExporter,
) : ViewModel() {
    private val period = MutableStateFlow(Period.Week)
    private val hasAccess = MutableStateFlow(usageAccess.isGranted())

    /** True or false after an export, until the message about it was shown. */
    val exported: StateFlow<Boolean?> field = MutableStateFlow<Boolean?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ReportsUiState?> =
        combine(period.flatMapLatest(reports::report), hasAccess, ::ReportsUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    fun refresh() {
        hasAccess.value = usageAccess.isGranted()
        viewModelScope.launch { usageRepository.sync() }
    }

    fun selectPeriod(selected: Period) {
        period.value = selected
    }

    fun export(file: Uri, format: ExportFormat) {
        val report = uiState.value?.report ?: return
        viewModelScope.launch { exported.value = exporter.export(report, format, file) }
    }

    fun exportShown() {
        exported.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                ReportsViewModel(app.reportRepository, app.usageRepository, app.usageAccess, ReportExporter(app))
            }
        }
    }
}
```

### `ScoreChart.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/reports`

```kotlin
package com.smartfocus.ai.ui.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.data.usage.disciplineScore
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDate
import com.smartfocus.ai.ui.components.formatDayMonth
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.formatShortDate

private val gridScores = listOf(0, 50, 100)

/** The discipline score of each day. Tap a column for its number, or open the list with all days. */
@Composable
fun ScoreChart(days: List<DayUsage>, modifier: Modifier = Modifier) {
    var selected by remember(days) { mutableStateOf<DayUsage?>(null) }
    var showList by rememberSaveable { mutableStateOf(false) }
    val scored = days.mapNotNull { day -> day.disciplineScore()?.let { day to it } }

    SectionCard(modifier) {
        Text(stringResource(R.string.score_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = selected?.let { stringResource(R.string.chart_selected, formatDate(it.date), scoreText(it)) }
                ?: stringResource(R.string.chart_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        val description = if (scored.isEmpty()) {
            stringResource(R.string.score_none)
        } else {
            stringResource(R.string.chart_description, scored.minOf { it.second }, scored.maxOf { it.second })
        }
        Columns(days, selected, onSelect = { selected = it }, Modifier.semantics { contentDescription = description })
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            Text(formatDayMonth(days.first().date), style = MaterialTheme.typography.labelMedium)
            Text("", Modifier.weight(1f))
            Text(formatDayMonth(days.last().date), style = MaterialTheme.typography.labelMedium)
        }
        TextButton(onClick = { showList = !showList }, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(if (showList) R.string.score_hide else R.string.chart_show_days))
        }
        if (showList) DayList(days)
    }
}

@Composable
private fun scoreText(day: DayUsage): String = day.disciplineScore()?.toString() ?: "–"

@Composable
private fun Columns(days: List<DayUsage>, selected: DayUsage?, onSelect: (DayUsage) -> Unit, modifier: Modifier) {
    val fill = MaterialTheme.colorScheme.primary
    val faded = fill.copy(alpha = 0.45f)
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val labels = gridScores.map { measurer.measure(it.toString(), labelStyle) }
    val labelWidth = labels.maxOf { it.size.width }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(150.dp)
            // The whole height above a day can be tapped, because a column can be very low or missing.
            .pointerInput(days) {
                detectTapGestures { tap ->
                    val left = labelWidth + 8.dp.toPx()
                    val index = ((tap.x - left) / (size.width - left) * days.size).toInt()
                    onSelect(days[index.coerceIn(days.indices)])
                }
            },
    ) {
        val top = 8.dp.toPx() // Room for half of the highest label
        val plotHeight = size.height - 2 * top
        val left = labelWidth + 8.dp.toPx()
        gridScores.forEachIndexed { index, score ->
            val y = top + plotHeight * (1 - score / 100f)
            drawLine(lineColor, Offset(left, y), Offset(size.width, y), 1.dp.toPx())
            val label = labels[index]
            drawText(label, topLeft = Offset((labelWidth - label.size.width).toFloat(), y - label.size.height / 2f))
        }
        val slot = (size.width - left) / days.size
        val barWidth = minOf(20.dp.toPx(), slot - 2.dp.toPx())
        val radius = CornerRadius(minOf(4.dp.toPx(), barWidth / 2))
        days.forEachIndexed { index, day ->
            val score = day.disciplineScore() ?: return@forEachIndexed
            val height = maxOf(plotHeight * score / 100f, 1.dp.toPx())
            val corner = Offset(left + slot * index + (slot - barWidth) / 2, top + plotHeight - height)
            val bar = RoundRect(Rect(corner, Size(barWidth, height)), topLeft = radius, topRight = radius)
            drawPath(Path().apply { addRoundRect(bar) }, if (selected == null || selected == day) fill else faded)
        }
    }
}

/** The same days as text, latest first. */
@Composable
private fun DayList(days: List<DayUsage>) {
    DayRow(
        stringResource(R.string.list_day),
        stringResource(R.string.list_score),
        stringResource(R.string.stat_screen_time),
        stringResource(R.string.stat_unproductive),
        FontWeight.SemiBold,
    )
    days.reversed().forEach { day ->
        DayRow(
            formatShortDate(day.date),
            scoreText(day),
            formatDuration(day.screenTime),
            formatDuration(day.timeFor(UsageKind.Unproductive)),
        )
    }
}

@Composable
private fun DayRow(day: String, score: String, screen: String, unproductive: String, weight: FontWeight? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) {}) {
        val style = MaterialTheme.typography.bodyMedium
        Text(day, Modifier.weight(1f), style = style, fontWeight = weight)
        Text(score, Modifier.weight(0.8f), style = style, fontWeight = weight)
        Text(screen, Modifier.weight(1.2f), style = style, fontWeight = weight)
        Text(unproductive, Modifier.weight(1.3f), style = style, fontWeight = weight)
    }
}
```

### `ReviewCard.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/ui/settings`

```kotlin
package com.smartfocus.ai.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smartfocus.ai.R
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.SettingSwitch

/** Turns the evening review on or off. */
@Composable
fun ReviewCard(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    SectionCard(modifier) {
        Text(stringResource(R.string.review_title), style = MaterialTheme.typography.titleMedium)
        SettingSwitch(
            title = stringResource(R.string.review_switch),
            description = stringResource(R.string.review_help),
            checked = settings.dailyReview,
            onChange = { on ->
                if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onChange { it.copy(dailyReview = on) }
            },
        )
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
        ReviewCard(state.settings, onChangeSettings, Modifier.fillMaxWidth())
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
import com.smartfocus.ai.work.DailyReviewWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    private val setDailyReview: (Boolean) -> Unit,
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
        viewModelScope.launch {
            val before = settingsStore.settings.first()
            settingsStore.update(change)
            val dailyReview = settingsStore.settings.first().dailyReview
            if (dailyReview != before.dailyReview) setDailyReview(dailyReview)
        }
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
                    setDailyReview = { DailyReviewWorker.setEnabled(app, it) },
                )
            }
        }
    }
}
```

### `DailyReviewWorker.kt`

**New** · Folder: `app/src/main/java/com/smartfocus/ai/work`

```kotlin
package com.smartfocus.ai.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smartfocus.ai.R
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.assistant.AnswerWriter
import com.smartfocus.ai.data.report.Period
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first

private const val WORK_NAME = "daily-review"
private const val CHANNEL = "review"
private const val NOTIFICATION = 2
private val REVIEW_TIME = LocalTime.of(20, 30)

/** The time from [now] until the next review. */
internal fun untilReview(now: ZonedDateTime): Duration {
    val today = now.with(REVIEW_TIME)
    return Duration.between(now, if (now < today) today else now.plusDays(1).with(REVIEW_TIME))
}

/** Shows a short review of your day each evening, if you turned it on. */
class DailyReviewWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as SmartFocusApplication
        if (!app.settingsStore.settings.first().dailyReview) return Result.success()

        app.usageRepository.sync()
        val report = app.reportRepository.report(Period.Today).first()
        if (report.current.hasUsage) {
            notify(app, CHANNEL, R.string.channel_review, NOTIFICATION, AnswerWriter(app).review(report))
        }
        // Planned day by day, so that it stays at the same time when the clocks change.
        enqueue(app, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }

    companion object {
        fun setEnabled(context: Context, enabled: Boolean) {
            if (enabled) {
                enqueue(context, ExistingWorkPolicy.REPLACE)
            } else {
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            }
        }

        private fun enqueue(context: Context, policy: ExistingWorkPolicy) {
            val request = OneTimeWorkRequestBuilder<DailyReviewWorker>()
                .setInitialDelay(untilReview(ZonedDateTime.now()))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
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
    <string name="title_assistant">Assistant</string>
    <string name="title_monitoring">App Monitoring</string>
    <string name="title_focus">Focus Mode</string>
    <string name="title_reports">Reports</string>
    <string name="title_settings">Settings</string>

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
    <string name="data_stored">Stored on this phone: which apps you used and when, distractions and their times, how interruptions ended, your focus sessions, and your settings.</string>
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
    <string name="period_yesterday">Yesterday</string>
    <string name="period_week">7 days</string>
    <string name="period_month">30 days</string>
    <string name="period_in_today">today</string>
    <string name="period_in_yesterday">yesterday</string>
    <string name="period_in_week">in the last 7 days</string>
    <string name="period_in_month">in the last 30 days</string>
    <string name="report_period">Period</string>
    <string name="report_empty">No phone use was recorded in this period.</string>
    <string name="report_average">Averages per day</string>
    <string name="report_total">Total</string>
    <string name="report_top_apps">Most used apps</string>
    <string name="stat_success">You stopped in time</string>
    <string name="success_value">%1$d of %2$d</string>
    <string name="success_note">Interruptions after which you left</string>
    <string name="stat_streak">Good days in a row</string>
    <string name="change_same">Same as before</string>
    <string name="change_more">%1$s more than before</string>
    <string name="change_less">%1$s less than before</string>
    <string name="chart_hint">Tap a column to see its score</string>
    <string name="chart_selected">%1$s: %2$s</string>
    <string name="chart_description">Chart of your daily discipline scores, from %1$d to %2$d. The list of all days has every number.</string>
    <string name="chart_show_days">All days</string>
    <string name="list_day">Day</string>
    <string name="list_score">Score</string>
    <string name="export_title">Save a report</string>
    <string name="export_help">You choose where the file goes. Anyone who can open it can see your phone use.</string>
    <string name="export_pdf">Save as PDF</string>
    <string name="export_csv">Save as spreadsheet (CSV)</string>
    <string name="export_done">Report saved</string>
    <string name="export_failed">The report could not be saved. Check that the phone has free space, or choose another place.</string>
    <string name="pdf_title">SmartFocus AI report</string>
    <string name="pdf_chart">Discipline score per day</string>
    <string name="assistant_intro">Ask me about your phone use. I answer from the history on this phone.</string>
    <string name="assistant_limits">I work offline and recognise questions by their words, in English. I cannot chat about other subjects, and nothing you type is saved.</string>
    <string name="assistant_question">Your question</string>
    <string name="assistant_ask">Ask</string>
    <string name="ask_review">How was my day?</string>
    <string name="ask_tips">How can I improve?</string>
    <string name="ask_peak">When am I most distracted?</string>
    <string name="ask_top_apps">Which apps took the most time?</string>
    <string name="ask_compare">Compare my week</string>
    <string name="ask_shorts">How many short videos today?</string>
    <string name="open_focus">Open Focus</string>
    <string name="open_settings">Open Settings</string>
    <string name="answer_unknown">I did not understand that. Try a question like: How long did I use YouTube yesterday? When am I most distracted? How can I improve?</string>
    <string name="answer_no_data">No phone use was recorded %1$s.</string>
    <string name="answer_time">You used your phone for %2$s %1$s: %3$s productive and %4$s unproductive.</string>
    <string name="answer_time_average">You used your phone for %2$s a day %1$s: %3$s productive and %4$s unproductive.</string>
    <string name="answer_score">Discipline score: %1$d out of 100.</string>
    <string name="answer_score_period">Your discipline score %1$s: %2$d out of 100.</string>
    <string name="answer_no_score">There was no productive or unproductive use to score %1$s.</string>
    <string name="answer_best_day">Best day: %1$s, with %2$d.</string>
    <string name="answer_streak">You have had %1$d good days in a row.</string>
    <string name="answer_score_change">• Discipline score: from %1$d to %2$d</string>
    <string name="answer_detected">Distractions noticed: %1$d.</string>
    <string name="answer_interruptions">You left after %1$d of %2$d interruptions.</string>
    <string name="answer_detection_off">I do not know, because screen detection was not on. You can turn it on in Settings.</string>
    <string name="answer_short_videos">Short videos took %2$s %1$s.</string>
    <string name="answer_short_videos_average">Short videos took %2$s a day %1$s.</string>
    <string name="answer_top_app">Most used app: %1$s, %2$s.</string>
    <string name="answer_top_apps">Your most used apps %1$s:</string>
    <string name="answer_list_item">• %1$s: %2$s</string>
    <string name="answer_app">You used %1$s for %2$s %3$s (%4$s).</string>
    <string name="answer_app_unused">You did not use %1$s %2$s.</string>
    <string name="answer_focus">Focus sessions: %1$s.</string>
    <string name="answer_no_focus">You did not run a focus session %1$s.</string>
    <string name="answer_peak">Most of your unproductive time %1$s was between %2$s and %3$s. A weekly focus time then could help.</string>
    <string name="answer_no_peak">There is not enough unproductive time yet to see a pattern.</string>
    <string name="answer_compare">Per day %1$s, compared with the same time before:</string>
    <string name="answer_no_comparison">There is no earlier history to compare with yet. Ask me again in a few days.</string>
    <string name="tip_peak">You are most distracted between %1$s and %2$s. Plan a weekly focus time for that hour.</string>
    <string name="tip_limit_app">%1$s takes %2$s a day. Try a daily limit of %3$s.</string>
    <string name="tip_limit_videos">Short videos take %1$s a day. Try a daily limit of %2$s.</string>
    <string name="tip_block">You left after only %1$d of %2$d warnings. Try Block it instead of Warn me.</string>
    <string name="tip_sort">%1$s a day is in apps without a category. Sort them, so that your score becomes more accurate.</string>
    <string name="tip_focus">Try one focus session of 25 minutes a day. Short and regular works better than long and rare.</string>
    <string name="tip_keep_going">I see nothing that needs changing. Keep going!</string>
    <string name="review_title">Evening review</string>
    <string name="review_switch">Review my day at 20:30</string>
    <string name="review_help">A notification with your screen time, score and distractions. It can come a little later.</string>
    <string name="channel_review">Evening review</string>
    <plurals name="days">
        <item quantity="one">%d day</item>
        <item quantity="other">%d days</item>
    </plurals>
</resources>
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
        TopLevelDestination.Assistant to R.string.assistant_intro,
        TopLevelDestination.Monitoring to R.string.title_monitoring,
        TopLevelDestination.Focus to R.string.title_focus,
        TopLevelDestination.Reports to R.string.report_period,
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

### `AnswerTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/assistant`

```kotlin
package com.smartfocus.ai.assistant

import android.app.Application
import com.smartfocus.ai.data.report.AppTotal
import com.smartfocus.ai.data.report.Period
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.report.Summary
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS", application = Application::class)
class AnswerTest {
    private val writer = AnswerWriter(RuntimeEnvironment.getApplication())
    private val day = DayUsage(
        date = LocalDate.of(2026, 1, 5),
        timeByCategory = mapOf(AppCategory.Educational to 60.minutes, AppCategory.SocialMedia to 60.minutes),
        distractionsDetected = 4,
        shortVideoTime = 30.minutes,
        distractionsInterrupted = 1,
        interruptionsShown = 6,
    )
    private val apps = listOf(AppTotal("Insta", AppCategory.SocialMedia, 60.minutes, 1))
    private val today = Report(Period.Today, Summary(listOf(day)), null, apps, peakHour = 21, streak = 0)

    private fun ask(question: Question, report: Report = today) = writer.answer(question, report, AppSettings())

    @Test
    fun reviewUsesOnlyMeasuredNumbers() {
        assertEquals(
            """
            You used your phone for 2h today: 1h productive and 1h unproductive.
            Discipline score: 50 out of 100.
            Distractions noticed: 4.
            You left after 1 of 6 interruptions.
            Most used app: Insta, 1h.
            """.trimIndent(),
            ask(Question(Topic.Review, Period.Today)).text,
        )
        val unmeasured = today.copy(current = Summary(listOf(DayUsage(day.date, day.timeByCategory))), apps = emptyList())
        assertEquals(2, writer.review(unmeasured).lines().size)
    }

    @Test
    fun answersAboutOneApp() {
        assertEquals("You used Insta for 1h today (opened 1 time).", ask(Question(Topic.App, Period.Today, "Insta")).text)
        assertEquals("You did not use Chrome today.", ask(Question(Topic.App, Period.Today, "Chrome")).text)
    }

    @Test
    fun saysWhenThereIsNoHistory() {
        val empty = today.copy(current = Summary(listOf(DayUsage(day.date, emptyMap()))), apps = emptyList())
        assertEquals("No phone use was recorded today.", ask(Question(Topic.Review, Period.Today), empty).text)
        assertTrue(ask(Question(Topic.Compare, Period.Week)).text.startsWith("There is no earlier history"))
    }

    @Test
    fun comparesWithTheTimeBefore() {
        val better = day.copy(timeByCategory = mapOf(AppCategory.Educational to 60.minutes))
        val report = today.copy(period = Period.Week, current = Summary(listOf(better)), previous = Summary(listOf(day)))
        val answer = ask(Question(Topic.Compare, Period.Week), report).text
        assertTrue(answer, "Unproductive: 1h less than before" in answer)
        assertTrue(answer, "from 50 to 100" in answer)
    }

    @Test
    fun tipsFollowFromTheNumbers() {
        assertEquals(
            listOf(
                Tip.PlanFocusAt(21),
                Tip.LimitShortVideos(30.minutes, 15),
                Tip.LimitApp("Insta", 60.minutes, 45),
            ),
            tipsFor(today, AppSettings()),
        )
        val quiet = today.copy(apps = emptyList(), peakHour = null)
        assertEquals(
            listOf(Tip.BlockInsteadOfWarn(6, 1), Tip.TryFocusSession),
            tipsFor(quiet, AppSettings(shortVideoLimitMinutes = 10)),
        )
        assertEquals(
            listOf(Tip.TryFocusSession),
            tipsFor(quiet, AppSettings(shortVideoLimitMinutes = 10, distractionResponse = DistractionResponse.Block)),
        )
        assertEquals(Place.Focus, ask(Question(Topic.Tips, Period.Week)).place)
    }
}
```

### `QuestionTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/assistant`

```kotlin
package com.smartfocus.ai.assistant

import com.smartfocus.ai.data.report.Period
import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionTest {
    private val apps = listOf("YouTube", "YouTube Music", "X", "Chrome")

    private fun check(text: String, topic: Topic, period: Period, app: String? = null) =
        assertEquals(text, Question(topic, period, app), understand(text, apps))

    @Test
    fun understandsTheSuggestedQuestions() {
        check("How was my day?", Topic.Review, Period.Today)
        check("How can I improve?", Topic.Tips, Period.Week)
        check("When am I most distracted?", Topic.PeakTime, Period.Week)
        check("Which apps took the most time?", Topic.TopApps, Period.Today)
        check("Compare my week", Topic.Compare, Period.Week)
        check("How many short videos today?", Topic.Distractions, Period.Today)
    }

    @Test
    fun understandsPeriods() {
        check("screen time yesterday", Topic.Time, Period.Yesterday)
        check("What was my score this month?", Topic.Score, Period.Month)
        check("yesterday?", Topic.Review, Period.Yesterday)
        check("compare today", Topic.Compare, Period.Week)
    }

    @Test
    fun findsAppsByTheirWholeName() {
        check("How long did I use youtube music this week", Topic.App, Period.Week, "YouTube Music")
        check("youtube", Topic.App, Period.Today, "YouTube")
        check("time in X", Topic.App, Period.Today, "X")
        check("explain my screen time", Topic.Time, Period.Today)
    }

    @Test
    fun saysWhenItDoesNotUnderstand() {
        check("Write a poem", Topic.Unknown, Period.Today)
        check("", Topic.Unknown, Period.Today)
    }
}
```

### `ReportTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/data/report`

```kotlin
package com.smartfocus.ai.data.report

import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.ui.reports.toCsv
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReportTest {
    private val monday = LocalDate.of(2026, 1, 5)
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun day(offset: Long, good: Duration, bad: Duration) = DayUsage(
        monday.plusDays(offset),
        mapOf(AppCategory.Educational to good, AppCategory.SocialMedia to bad),
    )

    private val goodDay = day(0, 60.minutes, 0.minutes)
    private val badDay = day(1, 0.minutes, 180.minutes)
    private val emptyDay = DayUsage(monday, emptyMap())

    private fun time(hour: Int, minute: Int, length: Duration): LongRange {
        val start = monday.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
        return start..start + length.inWholeMilliseconds
    }

    @Test
    fun averagesLeaveOutDaysWithoutUse() {
        val summary = Summary(listOf(emptyDay, goodDay, badDay))
        assertEquals(2.hours, summary.screenTime)
        assertEquals(90.minutes, summary.unproductive)
        assertEquals(50, summary.score)
        assertEquals(goodDay, summary.bestDay)
        assertNull(summary.shortVideos)
        assertNull(summary.detected)
    }

    @Test
    fun todayCannotBreakAStreak() {
        assertEquals(2, streakOf(listOf(badDay, goodDay, goodDay, badDay)))
        assertEquals(3, streakOf(listOf(badDay, goodDay, goodDay, goodDay)))
        assertEquals(0, streakOf(listOf(goodDay, badDay, emptyDay)))
        assertEquals(0, streakOf(emptyList()))
    }

    @Test
    fun peakHourSplitsLongTimesByTheHour() {
        val times = listOf(time(20, 50, 65.minutes), time(9, 0, 20.minutes))
        assertEquals(21, peakHourOf(times, zone)) // 10 minutes from 20:50, then 55 from 21:00
        assertNull(peakHourOf(listOf(time(9, 0, 20.minutes)), zone))
    }

    @Test
    fun csvHasOneLinePerDayAndLeavesUnknownFieldsEmpty() {
        val monitored = goodDay.copy(
            shortVideoTime = 5.minutes,
            distractionsDetected = 2,
            distractionsInterrupted = 1,
            interruptionsShown = 3,
            focusTime = 25.minutes,
        )
        val report = Report(Period.Week, Summary(listOf(monitored, badDay)), null, emptyList(), null, 0)
        val lines = report.toCsv().trim().lines()
        assertEquals("2026-01-05,100,60,60,0,0,5,2,3,1,25", lines[1])
        assertEquals("2026-01-06,0,180,0,0,180,,,0,0,0", lines[2])
        assertEquals(lines[0].count { it == ',' }, lines[2].count { it == ',' })
        assertEquals(3, lines.size)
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
import com.smartfocus.ai.data.report.Period
import com.smartfocus.ai.data.report.ReportRepository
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

    @Test
    fun reportsCoverTheirPeriodAndCompareWithTheOneBefore() = runBlocking {
        val reports = ReportRepository(repository, database.usageDao(), database.detectionDao()) { zone }
        val yesterday = monday.minusDays(1)
        events = use("a", yesterday.minusDays(1), 8, 10) + use("a", yesterday, 21, 40) + use("b", monday, 8, 5)
        repository.sync()
        repository.setCategory("a", AppCategory.SocialMedia)

        val report = reports.report(Period.Yesterday).first()
        assertEquals(40.minutes, report.current.screenTime)
        assertEquals(10.minutes, report.previous?.screenTime)
        assertEquals(listOf("A"), report.apps.map { it.label })
        assertEquals(21, report.peakHour)

        assertEquals(null, reports.report(Period.Today).first().previous)
        assertEquals(listOf("A", "B"), reports.report(Period.Month).first().apps.map { it.label })
    }
}
```

### `AssistantScreenTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/ui/assistant`

```kotlin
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
```

### `ReportsScreenTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/ui/reports`

```kotlin
package com.smartfocus.ai.ui.reports

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.smartfocus.ai.data.report.AppTotal
import com.smartfocus.ai.data.report.Period
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.report.Summary
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS", application = Application::class)
class ReportsScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val monday = LocalDate.of(2026, 1, 5)
    private val calls = mutableListOf<Any>()

    private fun week(unproductive: Int) = Summary(
        List(7) { DayUsage(monday.plusDays(it.toLong()), mapOf(AppCategory.SocialMedia to unproductive.minutes)) },
    )

    private fun show(report: Report) = rule.setContent {
        ReportsContent(ReportsUiState(report, hasAccess = true), { calls += it }, { calls += it })
    }

    private val report =
        Report(Period.Week, week(60), week(90), listOf(AppTotal("Insta", AppCategory.SocialMedia, 420.minutes, 9)), null, 0)

    @Test
    fun comparesWithTheWeekBefore() {
        show(report)
        rule.onNodeWithText("Unproductive", substring = true).assertExists()
        rule.onNodeWithText("10 more than before", substring = true).assertExists()
        rule.onNodeWithText("Insta").assertExists()
    }

    @Test
    fun periodAndExportAreChosenWithATap() {
        show(report)
        rule.onNodeWithText("30 days").performClick()
        rule.onNodeWithText("Save as PDF").performScrollTo().performClick()
        assertEquals(listOf(Period.Month, ExportFormat.Pdf), calls)
    }

    @Test
    fun everyDayCanBeReadAsText() {
        show(report)
        rule.onNodeWithText("11 Sun").assertDoesNotExist()
        rule.onNodeWithText("All days").performScrollTo().performClick()
        rule.onNodeWithText("11 Sun", substring = true).assertExists()
    }

    @Test
    fun withoutHistoryThereIsNothingToExport() {
        show(report.copy(current = Summary(listOf(DayUsage(monday, emptyMap())))))
        rule.onNodeWithText("No phone use was recorded in this period.").assertExists()
        rule.onNodeWithText("Save as PDF").assertDoesNotExist()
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
```

### `DailyReviewTest.kt`

**New** · Folder: `app/src/test/java/com/smartfocus/ai/work`

```kotlin
package com.smartfocus.ai.work

import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyReviewTest {
    private val evening = ZonedDateTime.of(2026, 3, 28, 20, 30, 0, 0, ZoneId.of("Europe/Berlin"))

    @Test
    fun theReviewComesAtTheNextHalfPastEight() {
        assertEquals(Duration.ofHours(1), untilReview(evening.minusHours(1)))
        assertEquals(Duration.ofHours(23), untilReview(evening)) // The clocks go forward that night
    }
}
```

### Files to delete

- `app/src/main/java/com/smartfocus/ai/ui/components/PlaceholderScreen.kt`
