package com.smartfocus.ai.ui.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.focus.FocusPlan
import com.smartfocus.ai.data.focus.FocusRepository
import com.smartfocus.ai.data.focus.Schedule
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.SettingsStore
import com.smartfocus.ai.data.usage.AppCatalog
import com.smartfocus.ai.work.FocusNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** An app that can have a daily limit. [limitMinutes] is null when it has none. */
data class LimitedApp(val packageName: String, val label: String, val limitMinutes: Int?)

data class FocusUiState(
    /** The session that was started last. It may already be over. */
    val plan: FocusPlan?,
    val schedules: List<Schedule>,
    val apps: List<LimitedApp>,
    val settings: AppSettings,
    /** False when nothing can be blocked, because detection is off or no app is chosen. */
    val canBlock: Boolean,
)

/** Prepares the Focus screen and carries out what you choose there. */
class FocusViewModel(
    private val repository: FocusRepository,
    detectionRepository: DetectionRepository,
    private val screenAccess: ScreenAccess,
    catalog: AppCatalog,
    private val settingsStore: SettingsStore,
    private val onSessionStarted: (FocusPlan) -> Unit,
    private val onSessionEnded: () -> Unit,
) : ViewModel() {
    private val detectionIsOn = MutableStateFlow(screenAccess.isGranted())

    private val apps = combine(detectionRepository.watchedApps(), repository.limits()) { watched, limits ->
        watched.mapNotNull(catalog::find)
            .map { LimitedApp(it.packageName, it.label, limits[it.packageName]) }
            .sortedBy { it.label.lowercase() }
    }

    val uiState: StateFlow<FocusUiState?> = combine(
        repository.currentPlan(),
        repository.schedules(),
        apps,
        settingsStore.settings,
        detectionIsOn,
    ) { plan, schedules, apps, settings, isOn ->
        FocusUiState(plan, schedules, apps, settings, canBlock = isOn && apps.isNotEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    fun refresh() {
        detectionIsOn.value = screenAccess.isGranted()
    }

    fun start(focusMinutes: Int, breakMinutes: Int, rounds: Int) {
        viewModelScope.launch { onSessionStarted(repository.start(focusMinutes, breakMinutes, rounds)) }
    }

    fun end() {
        viewModelScope.launch {
            repository.endNow()
            onSessionEnded()
        }
    }

    fun saveSchedule(schedule: Schedule) {
        viewModelScope.launch { repository.saveSchedule(schedule) }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch { repository.deleteSchedule(id) }
    }

    fun setLimit(packageName: String, minutes: Int?) {
        viewModelScope.launch { repository.setLimit(packageName, minutes) }
    }

    fun changeSettings(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.update(change) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                FocusViewModel(
                    repository = app.focusRepository,
                    detectionRepository = app.detectionRepository,
                    screenAccess = app.screenAccess,
                    catalog = app.appCatalog,
                    settingsStore = app.settingsStore,
                    onSessionStarted = {
                        FocusNotifier.cancel(app)
                        FocusNotifier.scheduleNext(app, it)
                    },
                    onSessionEnded = { FocusNotifier.cancel(app) },
                )
            }
        }
    }
}
