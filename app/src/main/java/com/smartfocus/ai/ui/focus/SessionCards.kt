package com.smartfocus.ai.ui.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.focus.FocusPhase
import com.smartfocus.ai.data.focus.FocusPlan
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.ui.components.OptionChips
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import kotlin.time.Duration.Companion.minutes

@Composable
fun NewSessionCard(onStart: (focusMinutes: Int, breakMinutes: Int, rounds: Int) -> Unit, modifier: Modifier = Modifier) {
    var focus by rememberSaveable { mutableIntStateOf(25) }
    var pause by rememberSaveable { mutableIntStateOf(5) }
    var rounds by rememberSaveable { mutableIntStateOf(1) }

    SectionCard(modifier) {
        Text(stringResource(R.string.focus_new), style = MaterialTheme.typography.titleMedium)
        OptionChips(
            title = stringResource(R.string.focus_length),
            options = listOf(15, 25, 45, 60, 90),
            selected = focus,
            label = { formatDuration(it.minutes) },
            onSelect = { focus = it },
        )
        OptionChips(
            title = stringResource(R.string.focus_rounds),
            options = listOf(1, 2, 3, 4),
            selected = rounds,
            label = { it.toString() },
            onSelect = { rounds = it },
        )
        if (rounds > 1) {
            OptionChips(
                title = stringResource(R.string.focus_break),
                options = listOf(5, 10, 15),
                selected = pause,
                label = { formatDuration(it.minutes) },
                onSelect = { pause = it },
            )
        }
        Button(onClick = { onStart(focus, pause, rounds) }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text(stringResource(R.string.focus_start))
        }
    }
}

@Composable
fun RunningSessionCard(plan: FocusPlan, phase: FocusPhase, now: Long, onEnd: () -> Unit, modifier: Modifier = Modifier) {
    var asking by rememberSaveable { mutableStateOf(false) }
    val length = (if (phase.isBreak) plan.breakMinutes else plan.focusMinutes) * 60_000L
    val left = phase.endsAt - now

    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(if (phase.isBreak) R.string.focus_on_break else R.string.focus_running),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(clockText(left), style = MaterialTheme.typography.displayLarge)
            LinearProgressIndicator(progress = { 1f - left.toFloat() / length }, modifier = Modifier.fillMaxWidth())
            if (plan.rounds > 1) {
                Text(
                    text = stringResource(R.string.focus_round, phase.round, plan.rounds),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            OutlinedButton(onClick = { asking = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.focus_end))
            }
        }
    }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.focus_end_question)) },
            text = { Text(stringResource(R.string.focus_end_note)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        asking = false
                        onEnd()
                    },
                ) { Text(stringResource(R.string.focus_end)) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text(stringResource(R.string.focus_keep_going)) }
            },
        )
    }
}

/** For example "24:05". */
private fun clockText(millis: Long): String {
    val seconds = (millis + 999) / 1_000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
fun FocusRulesCard(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(modifier) {
        Text(stringResource(R.string.focus_rules), style = MaterialTheme.typography.titleMedium)
        OptionChips(
            title = stringResource(R.string.focus_rules_help),
            options = listOf(true, false),
            selected = settings.focusBlocksWholeApps,
            label = { stringResource(if (it) R.string.focus_blocks_apps else R.string.focus_blocks_content) },
            onSelect = { whole -> onChange { it.copy(focusBlocksWholeApps = whole) } },
        )
    }
}
