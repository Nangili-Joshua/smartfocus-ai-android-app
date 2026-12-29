package com.smartfocus.ai.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smartfocus.ai.R
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.SettingSwitch

/** Turns the evening review on or off. */
@Composable
fun ReviewCard(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    SectionCard(modifier) {
        Text(stringResource(R.string.review_title), style = MaterialTheme.typography.titleMedium)
        SettingSwitch(
            title = stringResource(R.string.review_switch),
            description = stringResource(R.string.review_help),
            checked = settings.dailyReview,
            onChange = { on ->
                if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onChange { it.copy(dailyReview = on) }
            },
        )
    }
}
