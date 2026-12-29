package com.smartfocus.ai.data.usage

import com.smartfocus.ai.data.usage.UsageEvent.PhoneIdle
import com.smartfocus.ai.data.usage.UsageEvent.ScreenHidden
import com.smartfocus.ai.data.usage.UsageEvent.ScreenShown
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionsTest {
    private val now = 1_000_000L

    @Test
    fun openingAndClosingMakesOneSession() = assertEquals(
        listOf(Session("a", 10, 5_000)),
        sessionsFrom(listOf(ScreenShown("a", "Main", 10), ScreenHidden("a", "Main", 5_000)), now),
    )

    @Test
    fun appThatIsStillOpenEndsNow() = assertEquals(
        listOf(Session("a", 10, now)),
        sessionsFrom(listOf(ScreenShown("a", "Main", 10)), now),
    )

    @Test
    fun movingBetweenScreensOfOneAppIsOneOpening() = assertEquals(
        listOf(Session("a", 10, 9_000)),
        sessionsFrom(
            listOf(
                ScreenShown("a", "List", 10),
                ScreenHidden("a", "List", 4_000),
                ScreenShown("a", "Detail", 4_050),
                ScreenHidden("a", "Detail", 9_000),
            ),
            now,
        ),
    )

    @Test
    fun returningLaterIsASecondOpening() = assertEquals(
        listOf(Session("a", 10, 4_000), Session("a", 60_000, 70_000)),
        sessionsFrom(
            listOf(
                ScreenShown("a", "Main", 10),
                ScreenHidden("a", "Main", 4_000),
                ScreenShown("a", "Main", 60_000),
                ScreenHidden("a", "Main", 70_000),
            ),
            now,
        ),
    )

    @Test
    fun splitScreenIsNeverCountedTwice() = assertEquals(
        listOf(Session("a", 0, 10_000), Session("b", 10_000, 20_000), Session("a", 20_000, 30_000)),
        sessionsFrom(
            listOf(
                ScreenShown("a", "Main", 0),
                ScreenShown("b", "Main", 10_000),
                ScreenHidden("b", "Main", 20_000),
                ScreenHidden("a", "Main", 30_000),
            ),
            now,
        ),
    )

    @Test
    fun turningTheScreenOffEndsTheSession() = assertEquals(
        listOf(Session("a", 0, 10_000)),
        sessionsFrom(listOf(ScreenShown("a", "Main", 0), PhoneIdle(10_000)), now),
    )

    @Test
    fun sessionAcrossMidnightIsSplitButOpenedOnce() {
        val zone = ZoneId.of("Asia/Kolkata")
        val second = LocalDate.of(2026, 1, 2)
        val midnight = second.startMillis(zone)
        assertEquals(
            listOf(
                DaySession(second.minusDays(1), "a", midnight - 5_000, midnight, isOpening = true),
                DaySession(second, "a", midnight, midnight + 7_000, isOpening = false),
            ),
            Session("a", midnight - 5_000, midnight + 7_000).splitByDay(zone),
        )
    }

    @Test
    fun mixedContentAppsAreNotJudgedByName() {
        assertEquals(AppCategory.Uncategorised, defaultCategory("com.google.android.youtube", 2))
        assertEquals(AppCategory.Uncategorised, defaultCategory("some.unknown.app", -1))
        assertEquals(AppCategory.SocialMedia, defaultCategory("com.instagram.android", -1))
    }
}
