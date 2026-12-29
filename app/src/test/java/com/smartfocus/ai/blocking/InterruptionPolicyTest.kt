package com.smartfocus.ai.blocking

import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.DetectionKind.ShortVideos
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.data.settings.UnsureResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InterruptionPolicyTest {
    private val policy = InterruptionPolicy()
    private val block = AppSettings(distractionResponse = DistractionResponse.Block, graceSeconds = 60)

    /** Checks every two seconds and returns the second at which it interrupts, or null. */
    private fun firstInterruption(
        verdict: Verdict?,
        seconds: IntRange,
        settings: AppSettings = block,
    ): Pair<Int, InterruptionType>? = seconds.step(2).firstNotNullOfOrNull { second ->
        policy.check("app", ShortVideos, verdict, second * 1_000L, settings)?.let { second to it.type }
    }

    @Test
    fun blocksOnlyAfterTheGracePeriod() {
        assertEquals(60 to InterruptionType.Block, firstInterruption(Verdict.Entertainment, 0..200))
    }

    @Test
    fun strictBlocksAtOnceButNeverLearning() {
        assertEquals(0 to InterruptionType.Block, firstInterruption(null, 0..20, AppSettings().strict()))
        assertNull(firstInterruption(Verdict.Learning, 22..200, AppSettings().strict()))
    }

    @Test
    fun learningIsNeverInterrupted() = assertNull(firstInterruption(Verdict.Learning, 0..2_000))

    @Test
    fun unsureContentIsAskedAboutAndNotBlocked() {
        assertEquals(60 to InterruptionType.Question, firstInterruption(Verdict.Unsure, 0..200))
        assertEquals(InterruptionType.Question, firstInterruption(null, 202..300)?.second)
        assertNull(firstInterruption(Verdict.Unsure, 302..900, block.copy(unsureResponse = UnsureResponse.Nothing)))
    }

    @Test
    fun youCanChooseToTreatUnsureContentAsDistracting() {
        val strict = block.copy(unsureResponse = UnsureResponse.Distracting)
        assertEquals(InterruptionType.Block, firstInterruption(Verdict.Unsure, 0..200, strict)?.second)
    }

    @Test
    fun fiveMoreMinutesLastFiveMinutes() {
        firstInterruption(Verdict.Entertainment, 0..200)
        policy.answered("app", Choice.Continue, 60_000)
        assertEquals(360, firstInterruption(Verdict.Entertainment, 62..900)?.first)
    }

    @Test
    fun usefulLastsUntilYouLeave() {
        firstInterruption(Verdict.Unsure, 0..200)
        policy.answered("app", Choice.Useful, 60_000)
        assertNull(firstInterruption(Verdict.Unsure, 62..1_800))
        assertEquals(1_900, firstInterruption(Verdict.Unsure, 1_900..2_000)?.first)
    }

    @Test
    fun comingStraightBackIsInterruptedAgainButARealBreakStartsOver() {
        firstInterruption(Verdict.Entertainment, 0..200)
        policy.answered("app", Choice.Leave, 60_000)
        assertEquals(90, firstInterruption(Verdict.Entertainment, 90..200)?.first)
        assertEquals(1_060, firstInterruption(Verdict.Entertainment, 1_000..1_200)?.first)
    }

    @Test
    fun anEmergencyPausesEverythingAndTheWaitStartsAfterIt() {
        assertEquals(360, firstInterruption(Verdict.Entertainment, 0..900, block.copy(pausedUntil = 300_000))?.first)
    }

    @Test
    fun interruptionsCanBeTurnedOff() {
        assertNull(firstInterruption(Verdict.Entertainment, 0..900, AppSettings(distractionResponse = DistractionResponse.Nothing)))
    }

    private fun withRules(rules: ActiveRules, verdict: Verdict?, settings: AppSettings = block, isVideo: Boolean = true) =
        policy.check("app", ShortVideos.takeIf { isVideo }, verdict, 0, settings, rules)?.type

    @Test
    fun focusTimeBlocksAtOnce() {
        val focus = ActiveRules(focusUntil = 1_000)
        assertEquals(InterruptionType.Focus, withRules(focus, Verdict.Learning, isVideo = false))
        assertNull(withRules(focus, null, block.copy(pausedUntil = 1)))

        val contentOnly = AppSettings(focusBlocksWholeApps = false)
        assertNull(withRules(focus, Verdict.Learning, contentOnly))
        assertNull(withRules(focus, null, contentOnly, isVideo = false))
        assertEquals(InterruptionType.Focus, withRules(focus, Verdict.Unsure, contentOnly))
    }

    @Test
    fun aUsedUpLimitBlocksAtOnce() {
        assertEquals(InterruptionType.Limit, withRules(ActiveRules(reachedLimit = 30), Verdict.Learning))
    }
}
