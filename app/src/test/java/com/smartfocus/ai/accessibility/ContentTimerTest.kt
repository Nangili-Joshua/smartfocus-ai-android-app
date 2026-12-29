package com.smartfocus.ai.accessibility

import com.smartfocus.ai.classifier.Verdict
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ContentTimerTest {
    @Test
    fun countsOnlyJudgedTimeWithoutGaps() = runBlocking {
        val saved = mutableListOf<Triple<String, Long, Long>>()
        val timer = ContentTimer { app, learning, entertainment -> saved += Triple(app, learning, entertainment) }
        timer.add("a", Verdict.Learning, 0)
        timer.add("a", Verdict.Learning, 2_000)
        timer.add("a", Verdict.Unsure, 4_000)
        timer.add("a", Verdict.Entertainment, 6_000)
        timer.add("a", Verdict.Entertainment, 600_000) // The phone was asleep.
        timer.add("b", Verdict.Learning, 602_000)
        timer.save()
        assertEquals(listOf(Triple("a", 2_000L, 2_000L), Triple("b", 2_000L, 0L)), saved)
    }
}
