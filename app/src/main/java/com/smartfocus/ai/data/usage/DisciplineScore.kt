package com.smartfocus.ai.data.usage

import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** Unproductive time at which the second part of the score reaches zero. */
private val UNPRODUCTIVE_CEILING = 2.hours

/**
 * The daily discipline score, from 0 to 100, or null when there was no productive or
 * unproductive use to judge.
 *
 * - Up to 60 points for balance: productive time as a share of productive + unproductive time.
 * - Up to 40 points for restraint: all 40 with no unproductive time, falling to 0 at two hours.
 *
 * Neutral time, such as messages and uncategorised apps, neither helps nor hurts.
 */
fun DayUsage.disciplineScore(): Int? {
    val productive = timeFor(UsageKind.Productive)
    val unproductive = timeFor(UsageKind.Unproductive)
    val judged = productive + unproductive
    if (judged == Duration.ZERO) return null

    val balance = productive / judged
    val restraint = (1.0 - unproductive / UNPRODUCTIVE_CEILING).coerceAtLeast(0.0)
    return (60 * balance + 40 * restraint).roundToInt()
}
