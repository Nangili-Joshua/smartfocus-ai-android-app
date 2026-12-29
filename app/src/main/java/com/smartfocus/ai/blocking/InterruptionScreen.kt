package com.smartfocus.ai.blocking

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.formatDuration
import java.util.Date
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay

/** A short wait, long enough to notice an impulse, before blocking is paused. */
private const val EMERGENCY_WAIT_SECONDS = 10

/** The full-screen warning, block or question. */
@Composable
fun InterruptionScreen(
    interruption: Interruption,
    appLabel: String,
    emergencyMinutes: Int,
    onChoice: (Choice) -> Unit,
) {
    val duration = formatDuration(interruption.distractedMillis.milliseconds)
    val (title, message) = when (interruption.type) {
        InterruptionType.Warning ->
            stringResource(R.string.warning_title) to stringResource(R.string.warning_message, duration, appLabel)
        InterruptionType.Block ->
            stringResource(R.string.block_title, appLabel) to stringResource(R.string.block_message, duration)
        InterruptionType.Question ->
            stringResource(R.string.question_title) to stringResource(R.string.question_message, appLabel)
        InterruptionType.Focus -> {
            val until = Date(interruption.rules.focusUntil ?: 0)
            val time = DateFormat.getTimeFormat(LocalContext.current).format(until)
            stringResource(R.string.focus_block_title) to stringResource(R.string.focus_block_message, time)
        }
        InterruptionType.Limit -> {
            val limit = formatDuration((interruption.rules.reachedLimit ?: 0).minutes)
            stringResource(R.string.limit_block_title) to stringResource(R.string.limit_block_message, limit)
        }
    }

    Surface(Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding() // Keeps the buttons clear of the status and navigation bars
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            Text(message, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 12.dp))
            Button(onClick = { onChoice(Choice.Leave) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.choice_leave))
            }
            if (interruption.type == InterruptionType.Warning || interruption.type == InterruptionType.Question) {
                OutlinedButton(onClick = { onChoice(Choice.Useful) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.choice_useful))
                }
                TextButton(onClick = { onChoice(Choice.Continue) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.choice_continue, CONTINUE_MINUTES))
                }
            } else {
                EmergencyButton(emergencyMinutes) { onChoice(Choice.Emergency) }
            }
        }
    }
}

@Composable
private fun EmergencyButton(minutes: Int, onPause: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(EMERGENCY_WAIT_SECONDS) }
    if (!started) {
        TextButton(onClick = { started = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.emergency_start))
        }
        return
    }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1_000)
            secondsLeft--
        }
    }
    OutlinedButton(onClick = onPause, enabled = secondsLeft == 0, modifier = Modifier.fillMaxWidth()) {
        Text(
            if (secondsLeft > 0) stringResource(R.string.emergency_wait, secondsLeft)
            else stringResource(R.string.emergency_pause, minutes),
        )
    }
}
