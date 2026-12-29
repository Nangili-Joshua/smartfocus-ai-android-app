package com.smartfocus.ai.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.accessibility.DetectionLog
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.accessibility.ScreenCheck
import com.smartfocus.ai.data.DataEraser
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.detection.watchableApps
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.SettingsStore
import com.smartfocus.ai.data.usage.AppCatalog
import com.smartfocus.ai.work.DailyReviewWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WatchableApp(val packageName: String, val label: String, val watched: Boolean)

data class SettingsUiState(
    val detectionIsOn: Boolean,
    /** Installed apps for which screen detection is possible. */
    val apps: List<WatchableApp>,
    val checks: List<ScreenCheck>,
    val settings: AppSettings = AppSettings(),
)

class SettingsViewModel(
    private val repository: DetectionRepository,
    private val screenAccess: ScreenAccess,
    private val catalog: AppCatalog,
    log: DetectionLog,
    private val settingsStore: SettingsStore,
    private val dataEraser: DataEraser,
    private val setDailyReview: (Boolean) -> Unit,
) : ViewModel() {
    private val detectionIsOn = MutableStateFlow(screenAccess.isGranted())
    private val installed = MutableStateFlow(findInstalled())

    val uiState: StateFlow<SettingsUiState?> =
        combine(
            detectionIsOn,
            installed,
            repository.watchedApps(),
            log.checks,
            settingsStore.settings,
        ) { isOn, installed, watched, checks, settings ->
            SettingsUiState(
                detectionIsOn = isOn,
                apps = installed.map { (packageName, label) ->
                    WatchableApp(packageName, label, packageName in watched)
                },
                checks = checks,
                settings = settings,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    private fun findInstalled(): List<Pair<String, String>> =
        watchableApps.mapNotNull(catalog::find).map { it.packageName to it.label }

    /** Called whenever the screen appears, including on return from Android settings. */
    fun refresh() {
        detectionIsOn.value = screenAccess.isGranted()
        installed.value = findInstalled()
    }

    fun setWatched(packageName: String, watched: Boolean) {
        viewModelScope.launch { repository.setWatched(packageName, watched) }
    }

    fun changeSettings(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val before = settingsStore.settings.first()
            settingsStore.update(change)
            val dailyReview = settingsStore.settings.first().dailyReview
            if (dailyReview != before.dailyReview) setDailyReview(dailyReview)
        }
    }

    fun deleteData(settingsToo: Boolean) {
        viewModelScope.launch { dataEraser.erase(settingsToo) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                SettingsViewModel(
                    repository = app.detectionRepository,
                    screenAccess = app.screenAccess,
                    catalog = app.appCatalog,
                    log = app.detectionLog,
                    settingsStore = app.settingsStore,
                    dataEraser = app.dataEraser,
                    setDailyReview = { DailyReviewWorker.setEnabled(app, it) },
                )
            }
        }
    }
}
