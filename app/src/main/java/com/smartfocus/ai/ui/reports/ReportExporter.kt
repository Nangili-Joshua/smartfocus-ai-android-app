package com.smartfocus.ai.ui.reports

import android.content.Context
import android.net.Uri
import android.util.Log
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.data.usage.disciplineScore
import java.io.IOException
import kotlin.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ExportFormat { Pdf, Csv }

/** The number of apps that a report lists. */
internal const val TOP_APPS = 8

private const val CSV_HEADER = "date,discipline_score,screen_time_min,productive_min,neutral_min," +
    "unproductive_min,short_videos_min,distractions_detected,interruptions,interruptions_left,focus_min"

/**
 * One line per day, with times in minutes. An empty field means that it was not measured. The
 * names are fixed English words, so that a spreadsheet made once keeps working.
 */
fun Report.toCsv(): String = current.days.joinToString("\r\n", prefix = "$CSV_HEADER\r\n", postfix = "\r\n") { day ->
    listOf(
        day.date,
        day.disciplineScore(),
        day.screenTime.minutes(),
        day.timeFor(UsageKind.Productive).minutes(),
        day.timeFor(UsageKind.Neutral).minutes(),
        day.timeFor(UsageKind.Unproductive).minutes(),
        day.shortVideoTime?.minutes(),
        day.distractionsDetected,
        day.interruptionsShown,
        day.distractionsInterrupted ?: 0,
        (day.focusTime ?: Duration.ZERO).minutes(),
    ).joinToString(",") { it?.toString().orEmpty() }
}

private fun Duration.minutes() = inWholeMinutes

/** Writes a report to the file you chose. */
class ReportExporter(private val context: Context) {

    /** Returns false when the file could not be written, for example because the phone is full. */
    suspend fun export(report: Report, format: ExportFormat, file: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openOutputStream(file, "wt") ?: return@withContext false
            stream.use {
                when (format) {
                    ExportFormat.Pdf -> ReportPdf(context).write(report, it)
                    ExportFormat.Csv -> it.write(report.toCsv().toByteArray())
                }
            }
            true
        } catch (e: IOException) {
            failed(e)
        } catch (e: SecurityException) {
            failed(e)
        }
    }

    private fun failed(e: Exception): Boolean {
        Log.w("ReportExporter", "The report was not saved", e)
        return false
    }
}
