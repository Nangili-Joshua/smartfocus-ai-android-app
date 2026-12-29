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
