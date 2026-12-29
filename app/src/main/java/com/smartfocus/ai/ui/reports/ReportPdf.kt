package com.smartfocus.ai.ui.reports

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import com.smartfocus.ai.R
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.data.usage.disciplineScore
import com.smartfocus.ai.ui.components.dateText
import com.smartfocus.ai.ui.components.durationText
import com.smartfocus.ai.ui.components.label
import java.io.OutputStream
import kotlin.time.Duration

// An A4 page in points, the unit of PDF files.
private const val WIDTH = 595
private const val HEIGHT = 842
private const val MARGIN = 48f
private const val CHART_HEIGHT = 110f

/** Draws a report on A4 pages: the main numbers, a score chart, the top apps and every day. */
class ReportPdf(private val context: Context) {
    private val title = paint(20f, bold = true)
    private val heading = paint(13f, bold = true)
    private val body = paint(10.5f)
    private val small = paint(9f, color = Color.rgb(0x3F, 0x49, 0x48))
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x0B, 0x5C, 0x5A) }
    private val line = Paint().apply {
        color = Color.rgb(0xBE, 0xC9, 0xC7)
        strokeWidth = 0.75f
    }

    private val document = PdfDocument()
    private var page: PdfDocument.Page? = null
    private var pageNumber = 0
    private var y = 0f

    /** Use a new object for each report. */
    fun write(report: Report, output: OutputStream) {
        try {
            startPage()
            header(report)
            numbers(report)
            if (report.period.days > 1) chart(report)
            apps(report)
            days(report)
            page?.let(document::finishPage)
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun header(report: Report) {
        val days = report.current.days
        text(context.getString(R.string.pdf_title), MARGIN, title, advance = 24f)
        val first = context.dateText(days.first().date, "dMMMMyyyy")
        val last = context.dateText(days.last().date, "dMMMMyyyy")
        val dates = if (first == last) first else context.getString(R.string.session_times, first, last)
        text(dates, MARGIN, body, advance = 26f)
    }

    private fun numbers(report: Report) {
        val now = report.current
        val numbers = listOfNotNull(
            R.string.score_title to (now.score?.toString() ?: "–"),
            R.string.stat_screen_time to duration(now.screenTime),
            R.string.stat_productive to duration(now.productive),
            R.string.stat_unproductive to duration(now.unproductive),
            now.shortVideos?.let { R.string.stat_short_videos to duration(it) },
        )
        val totals = listOfNotNull(
            now.detected?.let { R.string.stat_detected to it.toString() },
            now.interruptionsShown.takeIf { it > 0 }?.let {
                R.string.stat_success to context.getString(R.string.success_value, now.interruptionsLeft, it)
            },
            R.string.stat_focus to duration(now.focusTime),
        )
        if (report.period.days > 1) heading(R.string.report_average)
        numbers.forEach { (label, value) -> row(listOf(context.getString(label), value), numberColumns) }
        if (report.period.days > 1) {
            y += 8f
            heading(R.string.report_total)
        }
        totals.forEach { (label, value) -> row(listOf(context.getString(label), value), numberColumns) }
        y += 14f
    }

    private fun chart(report: Report) {
        val days = report.current.days
        heading(R.string.pdf_chart)
        need(CHART_HEIGHT + 34f)
        val left = MARGIN + 24f
        val right = WIDTH - MARGIN
        val bottom = y + CHART_HEIGHT
        listOf(0, 50, 100).forEach { score ->
            val lineY = bottom - CHART_HEIGHT * score / 100
            canvas.drawLine(left, lineY, right, lineY, line)
            canvas.drawText(score.toString(), left - 6f - small.measureText(score.toString()), lineY + 3f, small)
        }
        val slot = (right - left) / days.size
        val barWidth = minOf(24f, slot - 2f)
        days.forEachIndexed { index, day ->
            val score = day.disciplineScore() ?: return@forEachIndexed
            val x = left + slot * index + (slot - barWidth) / 2
            canvas.drawRect(x, bottom - CHART_HEIGHT * score / 100, x + barWidth, bottom, fill)
        }
        val last = context.dateText(days.last().date, "dMMM")
        canvas.drawText(context.dateText(days.first().date, "dMMM"), left, bottom + 14f, small)
        canvas.drawText(last, right - small.measureText(last), bottom + 14f, small)
        y = bottom + 34f
    }

    private fun apps(report: Report) {
        heading(R.string.report_top_apps)
        report.apps.take(TOP_APPS).forEach {
            row(listOf(it.label, duration(it.time), context.getString(it.category.label)), appColumns)
        }
        y += 14f
    }

    private fun days(report: Report) {
        if (report.period.days == 1) return
        heading(R.string.chart_show_days)
        val names = listOf(
            R.string.list_day,
            R.string.list_score,
            R.string.stat_screen_time,
            R.string.stat_productive,
            R.string.stat_unproductive,
        )
        row(names.map(context::getString), dayColumns, small)
        report.current.days.forEach { day ->
            val values = listOf(
                context.dateText(day.date, "EEEdMMM"),
                day.disciplineScore()?.toString() ?: "–",
                duration(day.screenTime),
                duration(day.timeFor(UsageKind.Productive)),
                duration(day.timeFor(UsageKind.Unproductive)),
            )
            row(values, dayColumns)
        }
    }

    private val canvas: Canvas get() = checkNotNull(page).canvas

    private fun startPage() {
        page?.let(document::finishPage)
        page = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, ++pageNumber).create())
        canvas.drawColor(Color.WHITE)
        y = MARGIN + 16f
    }

    /** Continues on a new page when less than [height] is left. */
    private fun need(height: Float) {
        if (y + height > HEIGHT - MARGIN) startPage()
    }

    private fun heading(id: Int) {
        need(60f) // A heading should not stand alone at the end of a page.
        text(context.getString(id), MARGIN, heading, advance = 19f)
    }

    private fun text(text: String, x: Float, paint: Paint, advance: Float) {
        canvas.drawText(text, x, y, paint)
        y += advance
    }

    /** Text that is too long for its column is cut off with an ellipsis. */
    private fun row(values: List<String>, columns: List<Float>, paint: TextPaint = body) {
        need(16f)
        values.forEachIndexed { index, value ->
            val end = columns.getOrNull(index + 1) ?: (WIDTH - MARGIN)
            val fitting = TextUtils.ellipsize(value, paint, end - columns[index] - 8f, TextUtils.TruncateAt.END)
            canvas.drawText(fitting.toString(), columns[index], y, paint)
        }
        y += 16f
    }

    private fun duration(value: Duration) = context.resources.durationText(value)

    private fun paint(size: Float, bold: Boolean = false, color: Int = Color.rgb(0x17, 0x1D, 0x1C)) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

    private companion object {
        val numberColumns = listOf(MARGIN, 260f)
        val appColumns = listOf(MARGIN, 260f, 350f)
        val dayColumns = listOf(MARGIN, 160f, 240f, 340f, 440f)
    }
}
