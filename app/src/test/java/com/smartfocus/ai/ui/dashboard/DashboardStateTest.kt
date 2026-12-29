package com.smartfocus.ai.ui.dashboard

import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import java.time.LocalDate
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardStateTest {
    private val today = LocalDate.of(2026, 1, 2)
    private val yesterdayUsage = day(today.minusDays(1), AppCategory.SocialMedia)
    private val todayUsage = day(today, AppCategory.Research)
    private val days = listOf(yesterdayUsage, todayUsage)

    private fun day(date: LocalDate, category: AppCategory) =
        DayUsage(date, mapOf(category to 120.minutes))

    @Test
    fun showsLatestDayFirstAndComparesWithDayBefore() {
        val state = dashboardState(days, selectedDate = null, hasAccess = true)!!
        assertEquals(todayUsage, state.selected)
        assertTrue(state.isLatestDay)
        assertEquals(100, state.score)
        assertEquals(100, state.scoreChange)
    }

    @Test
    fun oldestDayHasNoComparison() {
        val state = dashboardState(days, yesterdayUsage.date, hasAccess = true)!!
        assertEquals(yesterdayUsage, state.selected)
        assertFalse(state.isLatestDay)
        assertNull(state.scoreChange)
    }

    @Test
    fun selectionThatLeftTheWeekFallsBackToLatestDay() {
        assertEquals(todayUsage, dashboardState(days, today.minusDays(30), true)!!.selected)
    }

    @Test
    fun noDaysMeansNoState() = assertNull(dashboardState(emptyList(), null, true))

    @Test
    fun onlyNoticeableUncategorisedTimeIsPointedOut() {
        fun notice(minutes: Int) = dashboardState(
            listOf(DayUsage(today, mapOf(AppCategory.Uncategorised to minutes.minutes))),
            selectedDate = null,
            hasAccess = true,
        )!!.uncategorisedTime
        assertNull(notice(14))
        assertEquals(15.minutes, notice(15))
    }

    @Test
    fun axisCoversTheLongestDay() {
        assertEquals(1, axisStepHours(0.hours))
        assertEquals(1, axisStepHours(4.hours))
        assertEquals(2, axisStepHours(4.hours + 1.minutes))
        assertEquals(6, axisStepHours(24.hours))
    }
}
