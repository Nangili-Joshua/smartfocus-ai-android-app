package com.smartfocus.ai.accessibility

import kotlin.math.abs

/** The little that is noted about a screen. It exists only in memory and holds no other text. */
data class ScreenSnapshot(
    val packageName: String,
    /** Technical names of the large parts of the screen, such as "reel_recycler". */
    val largeParts: Set<String> = emptySet(),
    /** True when a tab named Shorts, Reels or similar is selected. */
    val shortVideoTabSelected: Boolean = false,
    /** True when one item of a vertical list fills the whole list, as in a short-video feed. */
    val fullScreenPages: Boolean = false,
    /** True when a normal video, not a short one, is open in its player. */
    val videoPlayer: Boolean = false,
)

/** The page of a normal YouTube video. Like the names below, these can change with any update. */
val videoPlayerParts = setOf("watch_player", "watch_panel", "watch_list", "player_fragment_container")

/**
 * Many apps, such as Facebook, do not say in which direction they scrolled. Both values are then the
 * same (0 or -1). Such a scroll counts, because only a scroll that is clearly sideways must be left out.
 */
fun countsAsVertical(deltaX: Int, deltaY: Int): Boolean = abs(deltaX) <= abs(deltaY)

/** Why a screen was recognised as a short-video feed. */
enum class Evidence { KnownScreen, SelectedTab, SwipePattern }

/** Swipes within the last three minutes that make full-screen pages count as a short-video feed. */
private const val SWIPES_FOR_PATTERN = 3

/**
 * Names used by the short-video players. They are internal to each app and can change with any
 * update, which is why the tab name and the swipe pattern are checked as well.
 *
 * In Instagram, "reel_viewer" is the Stories viewer, not Reels, so it is not listed.
 */
val shortVideoParts = mapOf(
    "com.google.android.youtube" to setOf(
        "reel_recycler",
        "reel_watch_player",
        "reel_player_page_container",
        "reel_watch_fragment_root",
        "shorts_player_container",
        "shorts_player",
    ),
    "com.instagram.android" to setOf(
        "clips_viewer_view_pager",
        "clips_viewer_container",
        "clips_video_container",
        "clips_swipe_refresh_container",
    ),
)

/** Apps in which full-screen pages are always short videos. */
private val shortVideoApps = setOf(
    "com.zhiliaoapp.musically",
    "com.ss.android.ugc.trill",
    "in.mohalla.video",
)

/** Returns the reason a screen counts as a short-video feed, or null when it does not. */
fun ScreenSnapshot.shortVideoEvidence(recentSwipes: Int): Evidence? = when {
    shortVideoParts[packageName].orEmpty().any { it in largeParts } -> Evidence.KnownScreen
    packageName in shortVideoApps && fullScreenPages -> Evidence.KnownScreen
    // Both are needed: an Instagram profile also has a Reels tab, but it shows a grid.
    shortVideoTabSelected && fullScreenPages -> Evidence.SelectedTab
    fullScreenPages && recentSwipes >= SWIPES_FOR_PATTERN -> Evidence.SwipePattern
    else -> null
}

private val tabNames = listOf("shorts", "reels", "spotlight")

/** Matches "Reels" and "Reels, tab 2 of 6", but not "Reels you may like". */
fun isShortVideoTab(label: CharSequence?): Boolean {
    val text = label?.toString()?.trim()?.lowercase() ?: return false
    return tabNames.any { text == it || text.startsWith("$it,") }
}
