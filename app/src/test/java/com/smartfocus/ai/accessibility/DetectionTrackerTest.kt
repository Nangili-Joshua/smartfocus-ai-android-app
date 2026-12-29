package com.smartfocus.ai.accessibility

import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.detection.DetectionKind.ContinuousScrolling
import com.smartfocus.ai.data.detection.DetectionKind.ShortVideos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class DetectionTrackerTest {
    private val tracker = DetectionTracker()

    /** Looks at the screen every two seconds and returns every distraction that ended. */
    private fun watch(kind: DetectionKind?, seconds: IntRange, app: String = "app"): List<Detection> =
        seconds.step(2).mapNotNull { tracker.observe(app, kind, it * 1_000L) }

    @Test
    fun aVisitBecomesOneDistraction() {
        assertEquals(emptyList<Detection>(), watch(ShortVideos, 0..60))
        assertEquals(listOf(Detection("app", ShortVideos, 0, 60_000, 0)), watch(null, 62..80))
        assertFalse(tracker.isTracking)
    }

    @Test
    fun aShortInterruptionDoesNotSplitIt() {
        watch(ShortVideos, 0..30)
        assertEquals(emptyList<Detection>(), watch(null, 32..38))
        watch(ShortVideos, 40..60)
        assertEquals(listOf(Detection("app", ShortVideos, 0, 60_000, 0)), watch(null, 62..80))
    }

    @Test
    fun openingAFeedByAccidentIsIgnored() {
        watch(ShortVideos, 0..6)
        assertEquals(emptyList<Detection>(), watch(null, 8..40))
    }

    @Test
    fun switchingAppsEndsTheFirstDistraction() {
        watch(ShortVideos, 0..20, app = "one")
        assertEquals(
            listOf(Detection("one", ShortVideos, 0, 20_000, 0)),
            watch(ShortVideos, 22..40, app = "two"),
        )
        assertEquals(Detection("two", ShortVideos, 22_000, 40_000, 0), tracker.finish())
    }

    @Test
    fun oneSwipeSendsManyEventsButCountsOnce() {
        for (time in 0L..900L step 100) tracker.movement("app", time)
        tracker.movement("app", 5_000)
        assertEquals(2, tracker.recentSwipes("app", 6_000))
        assertEquals(0, tracker.recentSwipes("other", 6_000))
        assertEquals(2, tracker.recentSwipes("app", 100_000))
        assertEquals(0, tracker.recentSwipes("app", 200_000))
    }

    @Test
    fun halfAMinuteOfSwipingIsContinuousScrolling() {
        for (second in 0L..65L step 5) {
            tracker.movement("app", second * 1_000)
            if (second < 30) assertNull(tracker.kindAt("app", second * 1_000, isShortVideo = false))
        }
        assertEquals(ContinuousScrolling, tracker.kindAt("app", 66_000, isShortVideo = false))
        assertEquals(ShortVideos, tracker.kindAt("app", 66_000, isShortVideo = true))

        // The distraction began with the first swipe, not when it was recognised.
        tracker.observe("app", ContinuousScrolling, 66_000)
        assertEquals(Detection("app", ContinuousScrolling, 0, 66_000, 14), tracker.finish())
    }

    @Test
    fun swipesBetweenLongVideosAreRemembered() {
        for (second in 0L..120L step 40) tracker.movement("app", second * 1_000)
        assertEquals(4, tracker.recentSwipes("app", 125_000))
    }

    @Test
    fun readingWithLongPausesIsNotContinuousScrolling() {
        for (second in 0L..600L step 30) {
            tracker.movement("app", second * 1_000)
            assertNull(tracker.kindAt("app", second * 1_000, isShortVideo = false))
        }
    }
}
