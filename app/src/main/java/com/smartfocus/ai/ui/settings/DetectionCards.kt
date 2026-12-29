package com.smartfocus.ai.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.smartfocus.ai.accessibility.Evidence
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.accessibility.ScreenCheck
import com.smartfocus.ai.data.detection.DetectionKind
import com.smartfocus.ai.ui.components.AppIcon
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.SettingSwitch
import com.smartfocus.ai.ui.components.label
import java.util.Date

/** Says what screen detection does and, just as clearly, what it does not do. */
@Composable
fun DetectionInfoCard(isOn: Boolean, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(if (isOn) R.string.detection_on else R.string.detection_off),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(stringResource(R.string.detection_what), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.detection_privacy), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun AppChoiceCard(
    apps: List<WatchableApp>,
    onSetWatched: (packageName: String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(modifier) {
        Text(stringResource(R.string.detection_step_apps), style = MaterialTheme.typography.titleMedium)
        if (apps.isEmpty()) {
            Text(stringResource(R.string.detection_no_apps), Modifier.padding(top = 8.dp))
        }
        apps.forEach { app ->
            SettingSwitch(
                title = app.label,
                checked = app.watched,
                onChange = { onSetWatched(app.packageName, it) },
                icon = { AppIcon(app.packageName) },
            )
        }
    }
}

@Composable
fun TurnOnCard(isOn: Boolean, canTurnOn: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.detection_step_turn_on), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(if (isOn) R.string.detection_turn_off_help else R.string.detection_turn_on_help),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!isOn) {
                Text(stringResource(R.string.setup_restricted_help), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = { ScreenAccess.openAppInfo(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.setup_app_info))
                }
            }
            if (isOn) {
                OutlinedButton(onClick = { ScreenAccess.openSettings(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.detection_open_settings))
                }
            } else {
                Button(
                    onClick = { ScreenAccess.openSettings(context) },
                    enabled = canTurnOn,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.detection_open_settings))
                }
            }
        }
    }
}

/** Lets you check on your own phone what was recognised, since these apps change often. */
@Composable
fun TestCard(state: SettingsUiState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val labels = state.apps.associate { it.packageName to it.label }

    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.test_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.test_help), style = MaterialTheme.typography.bodyMedium)
            state.checks.forEach { check ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = DateFormat.getTimeFormat(context).format(Date(check.time)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column {
                        val app = labels[check.snapshot.packageName] ?: check.snapshot.packageName
                        Text(app, style = MaterialTheme.typography.bodyMedium)
                        Text(resultText(check), style = MaterialTheme.typography.bodyLarge)
                        check.title?.let { title ->
                            Text(
                                text = stringResource(R.string.test_judged, title, stringResource(check.verdict.label)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (state.checks.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.test_copy_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        val details = technicalDetails(state.checks) { packageName ->
                            runCatching { context.packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()
                        }
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("SmartFocus", details))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.test_copy))
                }
            }
        }
    }
}

@Composable
private fun resultText(check: ScreenCheck): String = when (check.kind) {
    null -> stringResource(R.string.result_nothing)
    DetectionKind.ContinuousScrolling -> stringResource(R.string.kind_continuous_scrolling)
    DetectionKind.ShortVideos -> stringResource(
        R.string.result_short_videos,
        stringResource(
            when (check.evidence) {
                Evidence.SelectedTab -> R.string.evidence_tab
                Evidence.SwipePattern -> R.string.evidence_swipes
                else -> R.string.evidence_screen
            },
        ),
    )
}

/** App versions and technical names of screen parts. It contains no text from the screen. */
internal fun technicalDetails(checks: List<ScreenCheck>, versionOf: (String) -> String?): String =
    checks.joinToString(separator = "\n\n", prefix = "Android ${Build.VERSION.RELEASE}\n\n") { check ->
        val screen = check.snapshot
        """
        ${screen.packageName} ${versionOf(screen.packageName)}
        result: ${check.kind}, evidence: ${check.evidence}
        tab: ${screen.shortVideoTabSelected}, pages: ${screen.fullScreenPages}, video: ${screen.videoPlayer}
        swipes: ${check.swipes}
        title found: ${check.title != null}, verdict: ${check.verdict}
        parts: ${screen.largeParts.joinToString()}
        """.trimIndent()
    }
