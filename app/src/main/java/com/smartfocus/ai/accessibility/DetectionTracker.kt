package com.smartfocus.ai.accessibility

import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.detection.DetectionKind

/** Movement events closer together than this belong to the same swipe... */
private const val SWIPE_GAP = 400L

/** ...unless the swipe has already lasted this long, which means several quick swipes in a row. */
private const val SWIPE_LENGTH = 1_500L

/** A longer rest than this between swipes ends a run of scrolling. */
private const val SCROLL_REST = 20_000L
private const val SCROLL_MIN_SWIPES = 6
private const val SCROLL_MIN_TIME = 30_000L

/** Swipes are remembered this long to recognise a video feed, where you swipe only between videos. */
private const val SWIPE_MEMORY = 180_000L

/** Leaving for less than this, for example to read a notification, does not end a distraction. */
private const val LEAVE_GRACE = 10_000L

/** Shorter visits are ignored, because you may have opened the feed by accident. */
private const val MIN_DURATION = 10_000L

/**
 * Turns separate looks at the screen into distractions with a beginning and an end.
 * All times are in milliseconds. It uses no Android code, so it can be tested on a computer.
 */
class DetectionTracker {
    private class Ongoing(val packageName: String, val kind: DetectionKind, val start: Long) {
        var lastSeen = start
        var swipes = 0
        private val verdicts = mutableListOf<Verdict>()

        fun note(verdict: Verdict?) {
            if (verdict != null) verdicts += verdict
        }

        /** The verdict that was given most often. */
        fun verdict(): Verdict? = verdicts.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
    }

    private var ongoing: Ongoing? = null

    /** The current run of swipes in one app, without long rests. */
    private val run = ArrayDeque<Long>()
    private var runPackage: String? = null
    private val recent = ArrayDeque<Long>()
    private var lastMovement = 0L

    val isTracking: Boolean get() = ongoing != null

    /** How long the current short-video visit has lasted, which is not saved until it ends. */
    val ongoingShortVideoMillis: Long
        get() = ongoing?.takeIf { it.kind == DetectionKind.ShortVideos }?.let { it.lastSeen - it.start } ?: 0

    fun movement(packageName: String, time: Long) {
        val sameSwipe = packageName == runPackage && run.isNotEmpty() &&
            time - lastMovement <= SWIPE_GAP && time - run.last() <= SWIPE_LENGTH
        lastMovement = time
        if (sameSwipe) return

        if (packageName != runPackage) recent.clear()
        recent.addLast(time)
        while (time - recent.first() > SWIPE_MEMORY) recent.removeFirst()
        if (packageName != runPackage || run.isNotEmpty() && time - run.last() > SCROLL_REST) run.clear()
        runPackage = packageName
        run.addLast(time)
        ongoing?.let { if (it.packageName == packageName) it.swipes++ }
    }

    /** Swipes in this app during the last three minutes. */
    fun recentSwipes(packageName: String, time: Long): Int =
        if (packageName == runPackage) recent.count { time - it <= SWIPE_MEMORY } else 0

    fun kindAt(packageName: String, time: Long, isShortVideo: Boolean): DetectionKind? = when {
        isShortVideo -> DetectionKind.ShortVideos
        isScrolling(packageName, time) -> DetectionKind.ContinuousScrolling
        else -> null
    }

    private fun isScrolling(packageName: String, time: Long) = packageName == runPackage &&
        run.size >= SCROLL_MIN_SWIPES &&
        run.last() - run.first() >= SCROLL_MIN_TIME &&
        time - run.last() <= SCROLL_REST

    /**
     * Reports what is on screen now. [packageName] and [kind] are null when nothing distracting
     * is visible. Returns a distraction when one has just ended.
     */
    fun observe(packageName: String?, kind: DetectionKind?, time: Long, verdict: Verdict? = null): Detection? {
        val current = ongoing
        val continues = current != null && current.packageName == packageName && current.kind == kind
        if (continues) {
            current.lastSeen = time
            current.note(verdict)
            return null
        }
        if (kind == null && current != null && time - current.lastSeen <= LEAVE_GRACE) return null

        val finished = finish()
        if (packageName != null && kind != null) {
            // Scrolling is only recognised after a while, so its start lies in the past.
            val isScrolling = kind == DetectionKind.ContinuousScrolling
            ongoing = Ongoing(packageName, kind, if (isScrolling) run.first() else time).apply {
                lastSeen = time
                note(verdict)
                if (isScrolling) swipes = run.size
            }
        }
        return finished
    }

    /** Ends the current distraction, for example when detection is turned off. */
    fun finish(): Detection? {
        val ended = ongoing ?: return null
        ongoing = null
        if (ended.lastSeen - ended.start < MIN_DURATION) return null
        return Detection(
            packageName = ended.packageName,
            kind = ended.kind,
            start = ended.start,
            end = ended.lastSeen,
            swipes = ended.swipes,
            verdict = ended.verdict(),
        )
    }
}
