package com.smartfocus.ai.ui.dashboard

import androidx.annotation.StringRes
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
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.ui.components.SectionCard

/** The next thing to do before SmartFocus can recognise distractions. */
enum class SetupStep(@StringRes val title: Int, @StringRes val help: Int) {
    ChooseApps(R.string.setup_apps_title, R.string.setup_apps_help),
    TurnOnDetection(R.string.setup_detection_title, R.string.setup_detection_help),

    /** The switch is on, but Android does not run detection, for example after an update. */
    RestartDetection(R.string.setup_restart_title, R.string.setup_restart_help),
}

/** Returns null when setup is complete. */
fun nextSetupStep(anyAppChosen: Boolean, detectionIsOn: Boolean, isRunning: Boolean): SetupStep? = when {
    !anyAppChosen -> SetupStep.ChooseApps
    !detectionIsOn -> SetupStep.TurnOnDetection
    !isRunning -> SetupStep.RestartDetection
    else -> null
}

/** Leads you through the setup one step at a time, and opens the right Android screen for you. */
@Composable
fun SetupCard(step: SetupStep, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(step.title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(step.help), style = MaterialTheme.typography.bodyMedium)
            when (step) {
                SetupStep.ChooseApps -> Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.setup_apps_button))
                }
                SetupStep.TurnOnDetection, SetupStep.RestartDetection -> {
                    Button(onClick = { ScreenAccess.openSettings(context) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.detection_open_settings))
                    }
                    Text(stringResource(R.string.setup_restricted_help), style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { ScreenAccess.openAppInfo(context) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.setup_app_info))
                    }
                }
            }
        }
    }
}
