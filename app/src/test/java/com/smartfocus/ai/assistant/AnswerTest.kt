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
