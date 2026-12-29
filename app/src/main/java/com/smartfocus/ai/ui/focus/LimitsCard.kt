package com.smartfocus.ai.ui.focus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.ui.components.OptionChips
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import kotlin.time.Duration.Companion.minutes

private val limitOptions = listOf(null, 10, 15, 30, 45, 60, 90, 120)

/** The limit that is being changed. */
private class Editing(val label: String, val minutes: Int?, val onSave: (Int?) -> Unit)

/** The most time per day for short videos and for each chosen app. */
@Composable
fun LimitsCard(
    state: FocusUiState,
    onSetLimit: (packageName: String, minutes: Int?) -> Unit,
    onChangeSettings: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<Editing?>(null) }
    val shortVideos = stringResource(R.string.kind_short_videos)

    SectionCard(modifier) {
        Text(stringResource(R.string.limits_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.limits_help),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        LimitRow(shortVideos, state.settings.shortVideoLimitMinutes) {
            editing = Editing(shortVideos, state.settings.shortVideoLimitMinutes) { minutes ->
                onChangeSettings { it.copy(shortVideoLimitMinutes = minutes) }
            }
        }
        state.apps.forEach { app ->
            LimitRow(app.label, app.limitMinutes) {
                editing = Editing(app.label, app.limitMinutes) { onSetLimit(app.packageName, it) }
            }
        }
    }
    editing?.let { current ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.limit_for, current.label)) },
            text = {
                OptionChips(
                    title = stringResource(R.string.limit_per_day),
                    options = limitOptions,
                    selected = current.minutes,
                    label = { limitText(it) },
                    onSelect = {
                        current.onSave(it)
                        editing = null
                    },
                )
            },
            confirmButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun LimitRow(label: String, minutes: Int?, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(limitText(minutes), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun limitText(minutes: Int?): String =
    minutes?.let { formatDuration(it.minutes) } ?: stringResource(R.string.limit_none)
