package com.smartfocus.ai.assistant

import com.smartfocus.ai.data.report.GOOD_SCORE
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.data.usage.UsageKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** Where in SmartFocus you can follow a tip. */
enum class Place { Focus, Settings, Apps }

/** Advice that follows from your own numbers. */
sealed interface Tip {
    val place: Place?

    data class PlanFocusAt(val hour: Int) : Tip {
        override val place = Place.Focus
    }

    data class LimitApp(val app: String, val perDay: Duration, val limitMinutes: Int) : Tip {
        override val place = Place.Focus
    }

    data class LimitShortVideos(val perDay: Duration, val limitMinutes: Int) : Tip {
        override val place = Place.Focus
    }

    data class BlockInsteadOfWarn(val shown: Int, val left: Int) : Tip {
        override val place = Place.Settings
    }

    data class SortApps(val perDay: Duration) : Tip {
        override val place = Place.Apps
    }

    data object TryFocusSession : Tip {
        override val place = Place.Focus
    }

    data object KeepGoing : Tip {
        override val place = null
    }
}

private const val MAX_TIPS = 3
private val limits = listOf(10, 15, 30, 45, 60, 90, 120)

/** A limit a little below what you use now. A small step is easier to keep than a big one. */
private fun limitBelow(perDay: Duration): Int =
    limits.lastOrNull { it.minutes <= perDay * 0.8 } ?: limits.first()

/** The most useful tips first, at most three. */
fun tipsFor(report: Report, settings: AppSettings): List<Tip> {
    val now = report.current
    if (!now.hasUsage) return emptyList()
    val usedDays = now.days.count { it.screenTime > Duration.ZERO }

    val tips = buildList {
        report.peakHour?.let { add(Tip.PlanFocusAt(it)) }

        val shortVideos = now.shortVideos ?: Duration.ZERO
        if (shortVideos >= 15.minutes && settings.shortVideoLimitMinutes == null) {
            add(Tip.LimitShortVideos(shortVideos, limitBelow(shortVideos)))
        }
        report.apps.firstOrNull { it.category.kind == UsageKind.Unproductive }?.let { app ->
            val perDay = app.time / usedDays
            if (perDay >= 20.minutes) add(Tip.LimitApp(app.label, perDay, limitBelow(perDay)))
        }
        val oftenIgnored = now.interruptionsShown >= 5 && now.interruptionsLeft * 2 < now.interruptionsShown
        if (oftenIgnored && settings.distractionResponse == DistractionResponse.Warn) {
            add(Tip.BlockInsteadOfWarn(now.interruptionsShown, now.interruptionsLeft))
        }
        if (now.uncategorised >= 30.minutes) add(Tip.SortApps(now.uncategorised))
        if (now.focusTime == Duration.ZERO && (now.score ?: 0) < GOOD_SCORE) add(Tip.TryFocusSession)
    }
    return tips.take(MAX_TIPS).ifEmpty { listOf(Tip.KeepGoing) }
}
