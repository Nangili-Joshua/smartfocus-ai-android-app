package com.smartfocus.ai.accessibility

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

/** Limits that keep reading fast, even on very complicated screens. */
private const val MAX_PARTS = 1_500
private const val MAX_DEPTH = 80

/** A part this tall, compared with the screen, counts as large. */
private const val LARGE = 0.5f
private const val FULL = 0.9f

/**
 * Looks through the visible parts of a screen and notes only what [ScreenSnapshot] describes.
 * Password fields and other text boxes are skipped completely.
 */
class ScreenReader {

    /** [texts] receives the texts on screen, in order, but only when it is given. */
    fun read(packageName: String, root: AccessibilityNodeInfo, texts: MutableList<String>? = null): ScreenSnapshot {
        val screenHeight = root.height()
        val screenWidth = root.width()
        val largeParts = mutableSetOf<String>()
        var tabSelected = false
        var fullScreenPages = false
        var videoPlayer = false
        var visited = 0

        fun visit(node: AccessibilityNodeInfo, depth: Int) {
            if (++visited > MAX_PARTS || depth > MAX_DEPTH) return
            if (!node.isVisibleToUser || node.isPassword || node.isEditable) return

            texts?.addTextOf(node)
            if (node.isSelected && (isShortVideoTab(node.text) || isShortVideoTab(node.contentDescription))) {
                tabSelected = true
            }
            val name = node.viewIdResourceName?.substringAfter(":id/")
            // The small player in the corner has the same name, so the width matters too.
            if (name in videoPlayerParts && node.width() >= screenWidth * FULL) videoPlayer = true
            if (node.height() >= screenHeight * LARGE) {
                name?.let { largeParts += it }
                if (node.showsFullScreenPages()) fullScreenPages = true
            }
            for (index in 0 until node.childCount) {
                node.getChild(index)?.let { visit(it, depth + 1) }
            }
        }

        // Asking Android for the known names finds them even on a screen with very many parts.
        shortVideoParts[packageName].orEmpty().forEach { name ->
            val found = root.findAccessibilityNodeInfosByViewId("$packageName:id/$name").orEmpty()
            if (found.any { it.isVisibleToUser && it.height() >= screenHeight * LARGE }) largeParts += name
        }
        visit(root, depth = 0)
        return ScreenSnapshot(packageName, largeParts, tabSelected, fullScreenPages, videoPlayer)
    }

    /** A vertical list whose single visible item is as tall as the list itself. */
    private fun AccessibilityNodeInfo.showsFullScreenPages(): Boolean {
        val type = className?.toString().orEmpty()
        if (!isScrollable || LIST_TYPES.none { it in type }) return false
        // Swiping sideways between tabs also shows full-screen pages. Android's older ViewPager is
        // always sideways and gives no row information, so without information only lists count.
        val isVertical = collectionInfo?.let { it.rowCount >= it.columnCount } ?: ("ViewPager" !in type)
        if (!isVertical) return false
        return (0 until childCount).mapNotNull(::getChild)
            .any { it.isVisibleToUser && it.height() >= height() * FULL }
    }

    private fun MutableList<String>.addTextOf(node: AccessibilityNodeInfo) {
        val text = node.text ?: node.contentDescription ?: return
        if (text.isNotBlank()) this += text.toString()
    }

    private fun AccessibilityNodeInfo.width(): Int = Rect().also(::getBoundsInScreen).width()

    private fun AccessibilityNodeInfo.height(): Int = Rect().also(::getBoundsInScreen).height()

    private companion object {
        val LIST_TYPES = listOf("RecyclerView", "ViewPager", "ListView")
    }
}
