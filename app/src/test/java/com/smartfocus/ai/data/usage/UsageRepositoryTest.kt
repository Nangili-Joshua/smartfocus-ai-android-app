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
