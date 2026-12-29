package com.smartfocus.ai.ui.dashboard

import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.disciplineScore
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** Everything the dashboard needs in order to draw itself. */
data class DashboardUiState(
    val days: List<DayUsage>,
    val selected: DayUsage,
    val score: Int?,
    /** Points gained or lost since the day before, or null when there is nothing to compare. */
    val scoreChange: Int?,
    val hasAccess: Boolean,
) {
    val isLatestDay: Boolean = selected == days.last()

    val hasAnyUsage: Boolean = days.any { it.screenTime > Duration.ZERO }

    /** Time left out of the score because its apps are not categorised, or null when it is minor. */
    val uncategorisedTime: Duration? =
        selected.timeByCategory[AppCategory.Uncategorised]?.takeIf { it >= 15.minutes }
}

/** Shows [selectedDate], or the latest day when nothing is selected. Returns null without data. */
fun dashboardState(
    days: List<DayUsage>,
    selectedDate: LocalDate?,
    hasAccess: Boolean,
): DashboardUiState? {
    val selected = days.find { it.date == selectedDate } ?: days.lastOrNull() ?: return null
    val score = selected.disciplineScore()
    val previousScore = days.find { it.date == selected.date.minusDays(1) }?.disciplineScore()
    return DashboardUiState(
        days = days,
        selected = selected,
        score = score,
        scoreChange = if (score != null && previousScore != null) score - previousScore else null,
        hasAccess = hasAccess,
    )
}
