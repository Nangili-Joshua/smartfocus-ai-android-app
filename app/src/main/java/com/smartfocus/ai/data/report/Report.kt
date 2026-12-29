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
