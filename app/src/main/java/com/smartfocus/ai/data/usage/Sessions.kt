package com.smartfocus.ai.data.usage

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One stretch of time during which an app was in front. */
data class Session(val packageName: String, val start: Long, val end: Long)

/** The part of a session that falls on one calendar day. */
data class DaySession(
    val date: LocalDate,
    val packageName: String,
    val start: Long,
    val end: Long,
    /** False for the part after midnight, so an app is not counted as opened twice. */
    val isOpening: Boolean,
)

/** Moving between two screens of one app leaves a tiny gap. Shorter gaps than this are ignored. */
private const val SAME_APP_GAP_MILLIS = 1_000L

/**
 * Turns "screen shown / hidden" events into sessions.
 *
 * Only one app counts at a time, so split screen is never counted twice: the app shown most
 * recently is the one in use. An app that is still open ends at [now].
 */
fun sessionsFrom(events: List<UsageEvent>, now: Long): List<Session> {
    val sessions = mutableListOf<Session>()
    val visible = LinkedHashSet<Pair<String, String>>() // package and activity, latest last
    var current: String? = null
    var startedAt = 0L

    fun switchTo(packageName: String?, time: Long) {
        if (packageName == current) return
        current?.let { sessions.addMerged(Session(it, startedAt, time)) }
        current = packageName
        startedAt = time
    }

    for (event in events) {
        when (event) {
            is UsageEvent.ScreenShown -> {
                val screen = event.packageName to event.activity
                visible.remove(screen)
                visible.add(screen)
            }
            is UsageEvent.ScreenHidden -> visible.remove(event.packageName to event.activity)
            is UsageEvent.PhoneIdle -> visible.clear()
        }
        switchTo(visible.lastOrNull()?.first, event.time)
    }
    switchTo(null, now)
    return sessions
}

private fun MutableList<Session>.addMerged(session: Session) {
    if (session.end <= session.start) return
    val previous = lastOrNull()
    if (previous?.packageName == session.packageName && session.start - previous.end <= SAME_APP_GAP_MILLIS) {
        this[lastIndex] = previous.copy(end = session.end)
    } else {
        add(session)
    }
}

/** Splits a session at every midnight it crosses. */
fun Session.splitByDay(zone: ZoneId): List<DaySession> = buildList {
    var partStart = start
    while (partStart < end) {
        val date = Instant.ofEpochMilli(partStart).atZone(zone).toLocalDate()
        val midnight = date.plusDays(1).startMillis(zone)
        val partEnd = minOf(end, midnight)
        add(DaySession(date, packageName, partStart, partEnd, isOpening = partStart == start))
        partStart = partEnd
    }
}

fun LocalDate.startMillis(zone: ZoneId): Long = atStartOfDay(zone).toInstant().toEpochMilli()
