package com.smartfocus.ai.ui.dashboard

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.DistractionResponse
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.label
import java.util.Date
import kotlin.time.Duration.Companion.seconds

/** The latest look at one of your apps. */
data class LastLook(val app: String, val time: Long, val kind: DetectionKind?)

/** What screen detection is doing now. */
data class ProtectionStatus(
    /** What is still missing, or null when detection works. */
    val step: SetupStep?,
    val watchedApps: List<String>,
    val lastLook: LastLook?,
    val settings: AppSettings,
)

/** Shows that detection works, what it saw last, and how strict it is. */
@Composable
fun StatusCard(status: ProtectionStatus, onSetStrict: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val settings = status.settings
    val timeFormat = DateFormat.getTimeFormat(LocalContext.current)
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.status_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.status_apps, status.watchedApps.joinToString()),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = status.lastLook?.let { look ->
                    val result = look.kind?.let { stringResource(it.label) } ?: stringResource(R.string.result_nothing)
                    stringResource(R.string.status_last, look.app, timeFormat.format(Date(look.time)), result)
                } ?: stringResource(R.string.status_no_look),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(responseText(settings, timeFormat::format), style = MaterialTheme.typography.bodyMedium)
            if (settings.isStrict) {
                OutlinedButton(onClick = { onSetStrict(false) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.status_be_gentle))
                }
            } else {
                Button(onClick = { onSetStrict(true) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.status_be_strict))
                }
            }
        }
    }
}

@Composable
private fun responseText(settings: AppSettings, time: (Date) -> String): String = when {
    settings.pausedUntil > System.currentTimeMillis() ->
        stringResource(R.string.paused_until, time(Date(settings.pausedUntil)))
    settings.isStrict -> stringResource(R.string.status_strict)
    settings.distractionResponse == DistractionResponse.Nothing -> stringResource(R.string.status_nothing)
    settings.graceSeconds == 0 -> stringResource(R.string.status_at_once)
    else -> stringResource(R.string.status_wait, waitText(settings.graceSeconds))
}

@Composable
private fun waitText(seconds: Int): String =
    if (seconds < 60) stringResource(R.string.grace_seconds, seconds) else formatDuration(seconds.seconds)
