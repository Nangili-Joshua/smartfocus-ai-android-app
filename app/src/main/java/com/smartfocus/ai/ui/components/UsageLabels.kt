package com.smartfocus.ai.ui.components

import androidx.annotation.StringRes
import com.smartfocus.ai.R
import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.UsageKind

@get:StringRes
val UsageKind.label: Int
    get() = when (this) {
        UsageKind.Productive -> R.string.kind_productive
        UsageKind.Neutral -> R.string.kind_neutral
        UsageKind.Unproductive -> R.string.kind_unproductive
    }

@get:StringRes
val DetectionKind.label: Int
    get() = when (this) {
        DetectionKind.ShortVideos -> R.string.kind_short_videos
        DetectionKind.ContinuousScrolling -> R.string.kind_continuous_scrolling
    }

/** Null, when nothing was judged, reads the same as unsure. */
@get:StringRes
val Verdict?.label: Int
    get() = when (this) {
        Verdict.Learning -> R.string.verdict_learning
        Verdict.Entertainment -> R.string.verdict_entertainment
        Verdict.Unsure, null -> R.string.verdict_unsure
    }

@get:StringRes
val AppCategory.label: Int
    get() = when (this) {
        AppCategory.Educational -> R.string.category_educational
        AppCategory.Research -> R.string.category_research
        AppCategory.Productivity -> R.string.category_productivity
        AppCategory.Communication -> R.string.category_communication
        AppCategory.Entertainment -> R.string.category_entertainment
        AppCategory.SocialMedia -> R.string.category_social_media
        AppCategory.Unproductive -> R.string.category_unproductive
        AppCategory.Uncategorised -> R.string.category_uncategorised
    }
