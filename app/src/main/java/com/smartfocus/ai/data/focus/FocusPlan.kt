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
