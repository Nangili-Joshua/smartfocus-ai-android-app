package com.smartfocus.ai.blocking

import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.data.settings.UnsureResponse

/**
 * The screens that can cover an app. The first three are about what you are watching. [Focus] and
 * [Limit] follow rules that you set yourself, so they need no judgement and no waiting time.
 */
enum class InterruptionType { Warning, Block, Question, Focus, Limit }

/** What you chose, or did, when you were interrupted. */
enum class Choice { Leave, Continue, Useful, Emergency }

/** The rules you set that are in force at this moment. */
data class ActiveRules(
    /** The end of the current focus time, in milliseconds, or null outside focus time. */
    val focusUntil: Long? = null,
    /** The daily limit in minutes that you have used up, or null. */
    val reachedLimit: Int? = null,
)

/** Asks the service to cover the app. */
data class Interruption(
    val packageName: String,
    val type: InterruptionType,
    /** How long the distraction has lasted. */
    val distractedMillis: Long = 0,
    val rules: ActiveRules = ActiveRules(),
)

/** After "a few more minutes" you are left alone for this long. */
const val CONTINUE_MINUTES = 5

/** Time counts as uninterrupted when two checks are at most this far apart. */
private const val MAX_GAP = 5_000L

/** After a real break of this length, the grace period starts again. */
private const val BREAK = 10 * 60_000L

/** "This is useful" is valid until you have been away from the content for this long. */
private const val VISIT_ENDS_AFTER = 60_000L

/**
 * Decides when to interrupt you. It uses no Android code, so it can be tested on a computer.
 *
 * Content that is judged as learning is never interrupted. When the judgement is unsure, the app
 * asks you or stays quiet, and only blocks if you chose to treat unsure content as distracting.
 */
class InterruptionPolicy {
    private class AppState {
        var distracted = 0L
        var lastSeen = Long.MIN_VALUE / 2
        var quietUntil = 0L
        var isUseful = false
    }

    private val states = mutableMapOf<String, AppState>()

    fun check(
        packageName: String,
        kind: DetectionKind?,
        verdict: Verdict?,
        time: Long,
        settings: AppSettings,
        rules: ActiveRules = ActiveRules(),
    ): Interruption? {
        if (time < settings.pausedUntil) return null
        if (rules.focusUntil != null && (settings.focusBlocksWholeApps || isDistracting(kind, verdict))) {
            return Interruption(packageName, InterruptionType.Focus, rules = rules)
        }
        if (rules.reachedLimit != null) return Interruption(packageName, InterruptionType.Limit, rules = rules)

        val type = interruptionFor(kind, verdict, settings) ?: return null
        val state = states.getOrPut(packageName) { AppState() }

        val away = time - state.lastSeen
        if (away > BREAK) state.distracted = 0
        if (away > VISIT_ENDS_AFTER) state.isUseful = false
        if (away in 0..MAX_GAP) state.distracted += away
        state.lastSeen = time

        val leftAlone = state.isUseful || time < state.quietUntil
        if (leftAlone || state.distracted < settings.graceSeconds * 1_000L) return null
        return Interruption(packageName, type, state.distracted)
    }

    fun answered(packageName: String, choice: Choice, time: Long) {
        val state = states[packageName] ?: return
        when (choice) {
            Choice.Continue -> state.quietUntil = time + CONTINUE_MINUTES * 60_000L
            Choice.Useful -> state.isUseful = true
            // Coming straight back is interrupted again. An emergency pauses every app in settings.
            Choice.Leave, Choice.Emergency -> Unit
        }
    }

    private fun isDistracting(kind: DetectionKind?, verdict: Verdict?) =
        verdict == Verdict.Entertainment || kind != null && verdict != Verdict.Learning

    private fun interruptionFor(kind: DetectionKind?, verdict: Verdict?, settings: AppSettings): InterruptionType? {
        val distracting = when (settings.distractionResponse) {
            DistractionResponse.Nothing -> return null
            DistractionResponse.Warn -> InterruptionType.Warning
            DistractionResponse.Block -> InterruptionType.Block
        }
        return when {
            verdict == Verdict.Learning -> null
            verdict == Verdict.Entertainment -> distracting
            kind == null -> null
            else -> when (settings.unsureResponse) {
                UnsureResponse.Nothing -> null
                UnsureResponse.Ask -> InterruptionType.Question
                UnsureResponse.Distracting -> distracting
            }
        }
    }
}
