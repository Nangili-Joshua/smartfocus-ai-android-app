package com.smartfocus.ai.classifier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContentClassifierTest {
    private var score = 0.5f
    private val classifier = ContentClassifier { score }

    private fun judge(title: String, useful: String = "", distracting: String = "") =
        classifier.judge(title, listOf(useful), listOf(distracting))

    @Test
    fun onlyConfidentScoresAreUsed() {
        val results = listOf(0.05f, 0.2f, 0.3f, 0.6f, 0.7f, 0.95f).map {
            score = it
            judge("some video title")
        }
        val (entertainment, unsure, learning) = Triple(Verdict.Entertainment, Verdict.Unsure, Verdict.Learning)
        assertEquals(listOf(entertainment, entertainment, unsure, unsure, learning, learning), results)
    }

    @Test
    fun yourWordsOverruleTheModel() {
        score = 0f
        assertEquals(Verdict.Learning, judge("Class 12 PHYSICS, part 1", useful = "physics"))
        assertEquals(Verdict.Learning, judge("Funny physics", useful = "physics", distracting = "funny"))
        score = 1f
        assertEquals(Verdict.Entertainment, judge("Learn this movie trailer", distracting = "movie trailer"))
        // "art" is not part of "start".
        score = 0f
        assertEquals(Verdict.Entertainment, judge("start the party", useful = "art"))
    }

    @Test
    fun otherScriptsAndFailuresAreNeverGuessed() {
        score = 0f
        assertEquals(Verdict.Unsure, judge("भौतिकी कक्षा बारह"))
        assertEquals(Verdict.Learning, judge("भौतिकी कक्षा बारह", useful = "भौतिकी"))
        val broken = ContentClassifier { error("no model") }
        assertEquals(Verdict.Unsure, broken.judge("some video title", emptyList(), emptyList()))
    }

    @Test
    fun theTitleIsFoundBetweenButtons() {
        val screen = listOf(
            "Search", "@physicswallah", "Subscribe", "Why the sky is blue explained #physics",
            "like this video along with 12K other people", "View 340 comments", "Share this video", "1.2M views",
        )
        assertEquals("Why the sky is blue explained #physics", findTitle(screen))
        assertNull(findTitle(listOf("Home", "Shorts", "12K", "Subscribe", "Dislike this video")))
    }
}
