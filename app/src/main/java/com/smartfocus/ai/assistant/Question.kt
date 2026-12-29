package com.smartfocus.ai.assistant

import com.smartfocus.ai.data.report.Period

/** What a question is about. */
enum class Topic { Review, Time, App, TopApps, Score, Distractions, Focus, PeakTime, Compare, Tips, Unknown }

/** A question the assistant can look up. [app] is the name of the app for [Topic.App]. */
data class Question(val topic: Topic, val period: Period, val app: String? = null)

/** Words that point to a topic. The first topic with a match wins, so special ones come first. */
private val topicWords = listOf(
    Topic.PeakTime to setOf("when", "hour"),
    Topic.Compare to setOf("compare", "compared", "progress", "improving", "improved", "difference", "trend"),
    Topic.Tips to setOf("tip", "tips", "advice", "improve", "reduce", "habit", "habits", "suggest", "should", "plan"),
    Topic.Focus to setOf("focus", "focused", "session", "sessions", "pomodoro"),
    Topic.Score to setOf("score", "discipline", "streak", "points"),
    Topic.Distractions to setOf(
        "short", "shorts", "reel", "reels", "video", "videos", "scroll", "scrolling",
        "distraction", "distractions", "distracted", "distracting", "blocked", "interrupted",
    ),
    Topic.TopApps to setOf("app", "apps", "most", "top"),
    Topic.Time to setOf("time", "long", "much", "hours", "minutes", "screen", "spent", "spend"),
    Topic.Review to setOf("review", "summary", "summarise", "summarize", "day", "report", "doing"),
)

private val periodWords = listOf(
    Period.Yesterday to setOf("yesterday"),
    Period.Month to setOf("month", "monthly", "30"),
    Period.Week to setOf("week", "weekly", "7"),
    Period.Today to setOf("today", "now"),
)

/** One day says little about habits and trends, so these topics look at a week. */
private val weeklyTopics = setOf(Topic.PeakTime, Topic.Compare, Topic.Tips)

/** Finds out what a typed question is about, by its words. [apps] are the names of your apps. */
fun understand(text: String, apps: Collection<String>): Question {
    val words = text.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
    val sentence = words.joinToString(" ", " ", " ")
    val period = periodWords.firstOrNull { (_, names) -> words.any { it in names } }?.first

    // The longest name first, so that "YouTube Music" is not mistaken for "YouTube".
    val app = apps.sortedByDescending { it.length }.find { name ->
        val nameWords = name.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        nameWords.isNotEmpty() && sentence.contains(nameWords.joinToString(" ", " ", " "))
    }
    val topic = topicWords.firstOrNull { (_, names) -> words.any { it in names } }?.first
    return when {
        app != null && topic !in setOf(Topic.PeakTime, Topic.Tips, Topic.Compare) ->
            Question(Topic.App, period ?: Period.Today, app)
        topic != null -> question(topic, period)
        period != null -> Question(Topic.Review, period)
        else -> Question(Topic.Unknown, Period.Today)
    }
}

/** Comparing and habits need more than one day, even if you asked about today. */
private fun question(topic: Topic, period: Period?) = Question(
    topic = topic,
    period = when {
        topic !in weeklyTopics -> period ?: Period.Today
        period == Period.Month -> Period.Month
        else -> Period.Week
    },
)
