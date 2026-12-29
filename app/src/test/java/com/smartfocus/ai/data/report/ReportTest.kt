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
