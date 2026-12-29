package com.smartfocus.ai.ui.focus

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.focus.Schedule
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.ui.components.SectionCard
import kotlinx.coroutines.delay

/** What the Focus screen can ask for. Kept together, because there are many. */
data class FocusActions(
    val start: (focusMinutes: Int, breakMinutes: Int, rounds: Int) -> Unit = { _, _, _ -> },
    val end: () -> Unit = {},
    val saveSchedule: (Schedule) -> Unit = {},
    val deleteSchedule: (Long) -> Unit = {},
    val setLimit: (packageName: String, minutes: Int?) -> Unit = { _, _ -> },
    val changeSettings: ((AppSettings) -> AppSettings) -> Unit = {},
    val openSettings: () -> Unit = {},
)

@Composable
fun FocusScreen(
    onOpenSettings: () -> Unit,
    viewModel: FocusViewModel = viewModel(factory = FocusViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    // The session starts whatever you answer. Without permission it just ends silently.
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val actions = FocusActions(
        start = { focus, pause, rounds ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            viewModel.start(focus, pause, rounds)
        },
        end = viewModel::end,
        saveSchedule = viewModel::saveSchedule,
        deleteSchedule = viewModel::deleteSchedule,
        setLimit = viewModel::setLimit,
        changeSettings = viewModel::changeSettings,
        openSettings = onOpenSettings,
    )

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state?.plan) {
        now = System.currentTimeMillis()
        // The clock only runs while there is something to count.
        while (state?.plan?.let { now < it.end } == true) {
            delay(1_000 - now % 1_000)
            now = System.currentTimeMillis()
        }
    }
    state?.let { FocusContent(it, now, actions) }
}

@Composable
internal fun FocusContent(state: FocusUiState, now: Long, actions: FocusActions) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (!state.canBlock) CannotBlockCard(actions.openSettings, Modifier.fillMaxWidth())
        val phase = state.plan?.phaseAt(now)
        if (state.plan != null && phase != null) {
            RunningSessionCard(state.plan, phase, now, actions.end, Modifier.fillMaxWidth())
        } else {
            NewSessionCard(actions.start, Modifier.fillMaxWidth())
        }
        FocusRulesCard(state.settings, actions.changeSettings, Modifier.fillMaxWidth())
        SchedulesCard(state.schedules, actions.saveSchedule, actions.deleteSchedule, Modifier.fillMaxWidth())
        LimitsCard(state, actions.setLimit, actions.changeSettings, Modifier.fillMaxWidth())
    }
}

@Composable
private fun CannotBlockCard(onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Text(stringResource(R.string.focus_cannot_block), style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text(stringResource(R.string.focus_open_settings))
        }
    }
}
