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
