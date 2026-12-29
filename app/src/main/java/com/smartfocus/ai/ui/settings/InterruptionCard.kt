package com.smartfocus.ai.ui.settings

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.data.settings.UnsureResponse
import com.smartfocus.ai.ui.components.OptionChips
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import java.util.Date
import kotlin.time.Duration.Companion.seconds

private val graceOptions = listOf(0, 10, 20, 30, 60, 120, 300, 600)
private val emergencyOptions = listOf(5, 10, 30, 60)

/** When and how SmartFocus interrupts you, and the emergency pause. */
@Composable
fun InterruptionCard(
    settings: AppSettings,
    now: Long,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.interrupt_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.interrupt_what), style = MaterialTheme.typography.bodyMedium)
            OptionChips(
                title = stringResource(R.string.interrupt_distracting),
                options = DistractionResponse.entries,
                selected = settings.distractionResponse,
                label = {
                    stringResource(
                        when (it) {
                            DistractionResponse.Nothing -> R.string.response_nothing
                            DistractionResponse.Warn -> R.string.response_warn
                            DistractionResponse.Block -> R.string.response_block
                        },
                    )
                },
                onSelect = { choice -> onChange { it.copy(distractionResponse = choice) } },
            )
            if (settings.distractionResponse == DistractionResponse.Nothing) return@Column

            OptionChips(
                title = stringResource(R.string.interrupt_unsure),
                options = UnsureResponse.entries,
                selected = settings.unsureResponse,
                label = {
                    stringResource(
                        when (it) {
                            UnsureResponse.Nothing -> R.string.response_nothing
                            UnsureResponse.Ask -> R.string.response_ask
                            UnsureResponse.Distracting -> R.string.response_distracting
                        },
                    )
                },
                onSelect = { choice -> onChange { it.copy(unsureResponse = choice) } },
            )
            OptionChips(
                title = stringResource(R.string.interrupt_grace),
                options = graceOptions,
                selected = settings.graceSeconds,
                label = {
                    when {
                        it == 0 -> stringResource(R.string.grace_none)
                        it < 60 -> stringResource(R.string.grace_seconds, it)
                        else -> formatDuration(it.seconds)
                    }
                },
                onSelect = { choice -> onChange { it.copy(graceSeconds = choice) } },
            )
            OptionChips(
                title = stringResource(R.string.emergency_length),
                options = emergencyOptions,
                selected = settings.emergencyMinutes,
                label = { formatDuration((it * 60).seconds) },
                onSelect = { choice -> onChange { it.copy(emergencyMinutes = choice) } },
            )
            if (settings.pausedUntil > now) {
                val until = DateFormat.getTimeFormat(context).format(Date(settings.pausedUntil))
                Text(stringResource(R.string.paused_until, until), style = MaterialTheme.typography.bodyLarge)
                OutlinedButton(
                    onClick = { onChange { it.copy(pausedUntil = 0) } },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.pause_end)) }
            } else {
                OutlinedButton(
                    onClick = {
                        onChange { it.copy(pausedUntil = System.currentTimeMillis() + it.emergencyMinutes * 60_000L) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.emergency_pause, settings.emergencyMinutes)) }
            }
        }
    }
}
