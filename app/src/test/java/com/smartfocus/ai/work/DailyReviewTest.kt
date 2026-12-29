package com.smartfocus.ai.work

import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyReviewTest {
    private val evening = ZonedDateTime.of(2026, 3, 28, 20, 30, 0, 0, ZoneId.of("Europe/Berlin"))

    @Test
    fun theReviewComesAtTheNextHalfPastEight() {
        assertEquals(Duration.ofHours(1), untilReview(evening.minusHours(1)))
        assertEquals(Duration.ofHours(23), untilReview(evening)) // The clocks go forward that night
    }
}
