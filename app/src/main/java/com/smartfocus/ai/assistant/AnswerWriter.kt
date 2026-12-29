package com.smartfocus.ai.assistant

import android.content.Context
import android.text.format.DateFormat
import com.smartfocus.ai.R
import com.smartfocus.ai.data.report.Period
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.report.Summary
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.usage.disciplineScore
import com.smartfocus.ai.ui.components.dateText
import com.smartfocus.ai.ui.components.durationText
import com.smartfocus.ai.ui.components.inSentence
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** An answer, and the place in the app that helps you act on it. */
data class Answer(val text: String, val place: Place? = null)

/** Writes answers from your own numbers. Nothing is made up: a missing number is left out. */
class AnswerWriter(private val context: Context) {
    private val resources get() = context.resources

    fun answer(question: Question, report: Report, settings: AppSettings): Answer {
        val now = report.current
        val period = text(report.period.inSentence)
        if (question.topic == Topic.Unknown) return Answer(text(R.string.answer_unknown))
        if (!now.hasUsage && question.topic != Topic.Focus) return Answer(text(R.string.answer_no_data, period))
        return when (question.topic) {
            Topic.Review -> Answer(review(report))
            Topic.Time -> Answer(lines(time(report), change(report) { it.screenTime }))
            Topic.App -> Answer(app(question.app, report))
            Topic.TopApps -> Answer(topApps(report))
            Topic.Score -> Answer(score(report))
            Topic.Distractions -> distractions(report)
            Topic.Focus -> focus(report)
            Topic.PeakTime -> peak(report)
            Topic.Compare -> Answer(compare(report))
            Topic.Tips -> tips(report, settings)
            Topic.Unknown -> error("Answered above")
        }
    }

    /** Also used for the daily notification. */
    fun review(report: Report): String = lines(
        time(report),
        report.current.score?.let { text(R.string.answer_score, it) },
        report.current.detected?.let { text(R.string.answer_detected, it) },
        interruptions(report.current),
        report.apps.firstOrNull()?.let { text(R.string.answer_top_app, it.label, duration(it.time)) },
        focusTime(report),
    )

    private fun time(report: Report): String {
        val now = report.current
        val sentence = if (report.period.days == 1) R.string.answer_time else R.string.answer_time_average
        return text(
            sentence,
            text(report.period.inSentence),
            duration(now.screenTime),
            duration(now.productive),
            duration(now.unproductive),
        )
    }

    private fun change(report: Report, value: (Summary) -> Duration): String? {
        val previous = report.previous ?: return null
        val change = value(report.current) - value(previous)
        return when {
            change.absoluteValue < 1.minutes -> text(R.string.change_same)
            change > Duration.ZERO -> text(R.string.change_more, duration(change))
            else -> text(R.string.change_less, duration(-change))
        }
    }

    private fun app(name: String?, report: Report): String {
        val period = text(report.period.inSentence)
        val app = report.apps.find { it.label == name } ?: return text(R.string.answer_app_unused, name.orEmpty(), period)
        val opened = resources.getQuantityString(R.plurals.opened_times, app.opens, app.opens)
        return text(R.string.answer_app, app.label, duration(app.time), period, opened)
    }

    private fun topApps(report: Report): String = lines(
        text(R.string.answer_top_apps, text(report.period.inSentence)),
        *report.apps.take(5).map { text(R.string.answer_list_item, it.label, duration(it.time)) }.toTypedArray(),
    )

    private fun score(report: Report): String {
        val now = report.current
        val score = now.score ?: return text(R.string.answer_no_score, text(report.period.inSentence))
        val best = now.bestDay?.takeIf { report.period.days > 1 }
        return lines(
            text(R.string.answer_score_period, text(report.period.inSentence), score),
            best?.let { text(R.string.answer_best_day, context.dateText(it.date), it.disciplineScore() ?: 0) },
            if (report.streak > 1) text(R.string.answer_streak, report.streak) else null,
        )
    }

    private fun distractions(report: Report): Answer {
        val now = report.current
        val detected = now.detected ?: return Answer(text(R.string.answer_detection_off), Place.Settings)
        val shortVideos = now.shortVideos ?: Duration.ZERO
        val sentence = if (report.period.days == 1) R.string.answer_short_videos else R.string.answer_short_videos_average
        return Answer(
            lines(
                text(sentence, text(report.period.inSentence), duration(shortVideos)),
                text(R.string.answer_detected, detected),
                interruptions(now),
            ),
        )
    }

    private fun interruptions(now: Summary): String? =
        if (now.interruptionsShown == 0) null
        else text(R.string.answer_interruptions, now.interruptionsLeft, now.interruptionsShown)

    private fun focusTime(report: Report): String? {
        val time = report.current.focusTime
        return if (time == Duration.ZERO) null else text(R.string.answer_focus, duration(time))
    }

    private fun focus(report: Report) = Answer(
        focusTime(report) ?: text(R.string.answer_no_focus, text(report.period.inSentence)),
        Place.Focus,
    )

    private fun peak(report: Report): Answer {
        val hour = report.peakHour ?: return Answer(text(R.string.answer_no_peak))
        return Answer(text(R.string.answer_peak, text(report.period.inSentence), hour(hour), hour(hour + 1)), Place.Focus)
    }

    private fun compare(report: Report): String {
        val previous = report.previous ?: return text(R.string.answer_no_comparison)
        val now = report.current
        return lines(
            text(R.string.answer_compare, text(report.period.inSentence)),
            text(R.string.answer_list_item, text(R.string.stat_screen_time), change(report) { it.screenTime }.orEmpty()),
            text(R.string.answer_list_item, text(R.string.stat_productive), change(report) { it.productive }.orEmpty()),
            text(R.string.answer_list_item, text(R.string.stat_unproductive), change(report) { it.unproductive }.orEmpty()),
            if (now.score != null && previous.score != null) {
                text(R.string.answer_score_change, previous.score, now.score)
            } else {
                null
            },
        )
    }

    private fun tips(report: Report, settings: AppSettings): Answer {
        val tips = tipsFor(report, settings)
        return Answer(tips.joinToString("\n\n", transform = ::tipText), tips.firstNotNullOfOrNull { it.place })
    }

    private fun tipText(tip: Tip): String = when (tip) {
        is Tip.PlanFocusAt -> text(R.string.tip_peak, hour(tip.hour), hour(tip.hour + 1))
        is Tip.LimitApp -> text(R.string.tip_limit_app, tip.app, duration(tip.perDay), duration(tip.limitMinutes.minutes))
        is Tip.LimitShortVideos -> text(R.string.tip_limit_videos, duration(tip.perDay), duration(tip.limitMinutes.minutes))
        is Tip.BlockInsteadOfWarn -> text(R.string.tip_block, tip.left, tip.shown)
        is Tip.SortApps -> text(R.string.tip_sort, duration(tip.perDay))
        Tip.TryFocusSession -> text(R.string.tip_focus)
        Tip.KeepGoing -> text(R.string.tip_keep_going)
    }

    /** For example "9 PM" or "21:00", as set on the phone. */
    private fun hour(hour: Int): String {
        val locale = resources.configuration.locales[0]
        val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h a"
        return LocalTime.of(hour % 24, 0).format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    private fun duration(value: Duration) = resources.durationText(value)

    private fun text(id: Int, vararg values: Any) = context.getString(id, *values)

    private fun lines(vararg lines: String?) = lines.filterNotNull().joinToString("\n")
}
