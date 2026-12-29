package com.smartfocus.ai.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.data.settings.AppSettings

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state?.let { SettingsContent(it, viewModel::setWatched, viewModel::changeSettings, viewModel::deleteData) }
}

@Composable
internal fun SettingsContent(
    state: SettingsUiState,
    onSetWatched: (packageName: String, Boolean) -> Unit,
    onChangeSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDeleteData: (settingsToo: Boolean) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        DetectionInfoCard(state.detectionIsOn, Modifier.fillMaxWidth())
        AppChoiceCard(state.apps, onSetWatched, Modifier.fillMaxWidth())
        TurnOnCard(state.detectionIsOn, canTurnOn = state.apps.any { it.watched }, Modifier.fillMaxWidth())
        ContentCard(state.settings, onChangeSettings, Modifier.fillMaxWidth())
        InterruptionCard(state.settings, System.currentTimeMillis(), onChangeSettings, Modifier.fillMaxWidth())
        ReviewCard(state.settings, onChangeSettings, Modifier.fillMaxWidth())
        if (state.detectionIsOn) TestCard(state, Modifier.fillMaxWidth())
        DataCard(onDeleteData, Modifier.fillMaxWidth())
    }
}
