package com.smartfocus.ai.ui.focus

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.focus.Schedule
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.SettingSwitch
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** Focus times that repeat every week, for example study time on school days. */
@Composable
fun SchedulesCard(
    schedules: List<Schedule>,
    onSave: (Schedule) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var adding by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]

    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.schedules_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.schedules_help), style = MaterialTheme.typography.bodyMedium)
            schedules.forEach { schedule ->
                SettingSwitch(
                    title = stringResource(
                        R.string.session_times,
                        minuteText(schedule.startMinute),
                        minuteText(schedule.endMinute),
                    ),
                    description = DayOfWeek.entries.filter { it in schedule.days }
                        .joinToString { it.getDisplayName(TextStyle.SHORT, locale) },
                    checked = schedule.enabled,
                    onChange = { onSave(schedule.copy(enabled = it)) },
                )
                TextButton(onClick = { onDelete(schedule.id) }) { Text(stringResource(R.string.schedule_delete)) }
            }
            OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.schedule_add))
            }
        }
    }
    if (adding) {
        ScheduleDialog(
            onSave = {
                onSave(it)
                adding = false
            },
            onCancel = { adding = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleDialog(onSave: (Schedule) -> Unit, onCancel: () -> Unit) {
    val weekdays = DayOfWeek.entries.filter { it < DayOfWeek.SATURDAY }.toSet()
    var days by remember { mutableStateOf(weekdays) }
    val start = rememberTimePickerState(initialHour = 17, initialMinute = 0)
    val end = rememberTimePickerState(initialHour = 19, initialMinute = 0)
    val startMinute = start.hour * 60 + start.minute
    val endMinute = end.hour * 60 + end.minute
    val locale = LocalConfiguration.current.locales[0]

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.schedule_add)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            selected = day in days,
                            onClick = { days = if (day in days) days - day else days + day },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
                        )
                    }
                }
                Text(stringResource(R.string.schedule_from), style = MaterialTheme.typography.bodyLarge)
                TimeInput(start)
                Text(stringResource(R.string.schedule_to), style = MaterialTheme.typography.bodyLarge)
                TimeInput(end)
                if (endMinute < startMinute) {
                    Text(stringResource(R.string.schedule_overnight), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = days.isNotEmpty() && startMinute != endMinute,
                onClick = { onSave(Schedule(0, days, startMinute, endMinute, enabled = true)) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } },
    )
}

/** For example "5:00 PM" or "17:00", as set on the phone. */
@Composable
private fun minuteText(minuteOfDay: Int): String {
    val pattern = if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm a"
    val locale = LocalConfiguration.current.locales[0]
    return LocalTime.of(minuteOfDay / 60, minuteOfDay % 60).format(DateTimeFormatter.ofPattern(pattern, locale))
}
