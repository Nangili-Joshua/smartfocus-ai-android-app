package com.smartfocus.ai.data.usage

import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DisciplineScoreTest {
    private fun score(vararg minutes: Pair<AppCategory, Int>) = DayUsage(
        date = LocalDate.of(2026, 1, 1),
        timeByCategory = minutes.associate { (category, value) -> category to value.minutes },
    ).disciplineScore()

    @Test
    fun noPhoneUseHasNoScore() = assertNull(score())

    @Test
    fun onlyProductiveTimeScoresFull() = assertEquals(100, score(AppCategory.Research to 90))

    @Test
    fun neutralTimeAloneHasNoScore() =
        assertNull(score(AppCategory.Communication to 90, AppCategory.Uncategorised to 90))

    @Test
    fun neutralTimeDoesNotChangeTheScore() = assertEquals(
        score(AppCategory.Educational to 60, AppCategory.SocialMedia to 60),
        score(AppCategory.Educational to 60, AppCategory.SocialMedia to 60, AppCategory.Communication to 90),
    )

    @Test
    fun onlyScrollingForTwoHoursScoresZero() = assertEquals(0, score(AppCategory.SocialMedia to 120))

    @Test
    fun scoreNeverGoesBelowZero() = assertEquals(0, score(AppCategory.Entertainment to 600))

    @Test
    fun mixedDayAddsBalanceAndRestraint() {
        // Balance: 60 x 60/120 = 30. Restraint: 40 x (1 - 60/120) = 20.
        assertEquals(50, score(AppCategory.Educational to 60, AppCategory.SocialMedia to 60))
    }
}
