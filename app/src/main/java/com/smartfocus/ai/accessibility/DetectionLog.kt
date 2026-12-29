package com.smartfocus.ai.accessibility

import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.DetectionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One result shown in the "Test it" part of Settings. */
data class ScreenCheck(
    val time: Long,
    val snapshot: ScreenSnapshot,
    val kind: DetectionKind?,
    val evidence: Evidence?,
    /** The title that was judged and the result. Only ever kept in memory. */
    val title: String? = null,
    val verdict: Verdict? = null,
    /** Swipes that were counted in the last three minutes. */
    val swipes: Int = 0,
)

/** The latest results, so you can test detection. Kept in memory only, and gone when the app stops. */
class DetectionLog {
    private val _checks = MutableStateFlow<List<ScreenCheck>>(emptyList())

    /** Latest first. */
    val checks: StateFlow<List<ScreenCheck>> = _checks.asStateFlow()

    private val _running = MutableStateFlow(false)

    /** True while Android really runs screen detection, which can differ from the switch in its settings. */
    val running: StateFlow<Boolean> = _running.asStateFlow()

    fun setRunning(running: Boolean) {
        _running.value = running
    }

    fun add(check: ScreenCheck) = _checks.update { earlier ->
        val last = earlier.firstOrNull()
        val sameResult = last != null && last.kind == check.kind && last.evidence == check.evidence &&
            last.verdict == check.verdict &&
            last.snapshot.packageName == check.snapshot.packageName
        // A repeated result replaces the last one, but keeps the time at which it began.
        if (sameResult) listOf(check.copy(time = last.time)) + earlier.drop(1) else (listOf(check) + earlier).take(SIZE)
    }

    private companion object {
        const val SIZE = 8
    }
}
