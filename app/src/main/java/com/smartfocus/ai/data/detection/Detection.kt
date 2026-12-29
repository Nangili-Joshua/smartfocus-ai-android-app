package com.smartfocus.ai.data.detection

import com.smartfocus.ai.classifier.Verdict

/** The two potentially distracting activities that the app can recognise. */
enum class DetectionKind { ShortVideos, ContinuousScrolling }

/** One finished stretch of a distracting activity. It holds no text from the screen. */
data class Detection(
    val packageName: String,
    val kind: DetectionKind,
    val start: Long,
    val end: Long,
    val swipes: Int,
    val verdict: Verdict? = null,
)
