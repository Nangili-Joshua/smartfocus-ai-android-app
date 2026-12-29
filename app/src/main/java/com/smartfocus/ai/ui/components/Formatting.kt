package com.smartfocus.ai.ui.components

import android.content.Context
import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import com.smartfocus.ai.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration

/** For example "3h 25m", "2h", "40m" or "<1m". */
fun Resources.durationText(duration: Duration): String {
    val hours = duration.inWholeHours.toInt()
    val minutes = (duration.inWholeMinutes % 60).toInt()
    return when {
        duration > Duration.ZERO && duration.inWholeMinutes == 0L -> getString(R.string.duration_under_minute)
        hours == 0 -> getString(R.string.duration_minutes, minutes)
        minutes == 0 -> getString(R.string.duration_hours, hours)
        else -> getString(R.string.duration_hours_minutes, hours, minutes)
    }
}

@Composable
fun formatDuration(duration: Duration): String = LocalResources.current.durationText(duration)

/** For example "Tuesday, 29 December", in the order your language uses. */
@Composable
fun formatDate(date: LocalDate): String = date.format("EEEEdMMMM", LocalConfiguration.current.locales[0])

/** For example "29 Tue", in the order your language uses. */
@Composable
fun formatShortDate(date: LocalDate): String = date.format("EEEd", LocalConfiguration.current.locales[0])

/** For example "29 Dec". */
@Composable
fun formatDayMonth(date: LocalDate): String = date.format("dMMM", LocalConfiguration.current.locales[0])

/** The same as [formatDate], for text that is not shown by Compose. */
fun Context.dateText(date: LocalDate, parts: String = "EEEEdMMMM"): String =
    date.format(parts, resources.configuration.locales[0])

private fun LocalDate.format(parts: String, locale: Locale): String =
    format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, parts), locale))
