package com.smartfocus.ai.accessibility

import com.smartfocus.ai.data.detection.DetectionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortVideoRulesTest {
    private val youtube = "com.google.android.youtube"
    private val instagram = "com.instagram.android"

    @Test
    fun knownPlayersAreRecognisedAtOnce() {
        assertEquals(
            Evidence.KnownScreen,
            ScreenSnapshot(youtube, largeParts = setOf("reel_recycler")).shortVideoEvidence(0),
        )
        assertEquals(
            Evidence.KnownScreen,
            ScreenSnapshot(instagram, largeParts = setOf("clips_viewer_view_pager")).shortVideoEvidence(0),
        )
    }

    @Test
    fun normalVideosAndStoriesAreNotShortVideos() {
        assertNull(ScreenSnapshot(youtube, largeParts = setOf("watch_player")).shortVideoEvidence(20))
        assertNull(ScreenSnapshot(instagram, largeParts = setOf("reel_viewer_root")).shortVideoEvidence(20))
    }

    @Test
    fun aReelsTabOnAProfileIsNotEnough() {
        val profile = ScreenSnapshot(instagram, shortVideoTabSelected = true)
        assertNull(profile.shortVideoEvidence(20))
        assertEquals(Evidence.SelectedTab, profile.copy(fullScreenPages = true).shortVideoEvidence(0))
    }

    @Test
    fun unknownFeedsNeedSeveralSwipes() {
        val pages = ScreenSnapshot("com.facebook.katana", fullScreenPages = true)
        assertNull(pages.shortVideoEvidence(2))
        assertEquals(Evidence.SwipePattern, pages.shortVideoEvidence(3))
    }

    @Test
    fun scrollsWithoutADirectionCount() {
        assertTrue(countsAsVertical(0, 300))
        assertTrue(countsAsVertical(0, 0))
        assertTrue(countsAsVertical(-1, -1)) // Android's value for "not reported"
        assertFalse(countsAsVertical(300, 0))
    }

    @Test
    fun tabNamesMustMatchExactly() {
        assertTrue(isShortVideoTab("Shorts"))
        assertTrue(isShortVideoTab("Reels, tab 2 of 6"))
        assertFalse(isShortVideoTab("Reels you may like"))
        assertFalse(isShortVideoTab(null))
    }

    @Test
    fun repeatedResultsAreListedOnce() {
        val log = DetectionLog()
        val screen = ScreenSnapshot(youtube)
        log.add(ScreenCheck(1, screen, null, null))
        log.add(ScreenCheck(2, screen, null, null))
        log.add(ScreenCheck(3, screen, DetectionKind.ShortVideos, Evidence.KnownScreen))
        assertEquals(listOf(3L, 1L), log.checks.value.map { it.time })
    }
}
