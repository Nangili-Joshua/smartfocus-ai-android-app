package com.smartfocus.ai.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.accessibility.DetectionLog
import com.smartfocus.ai.accessibility.ScreenAccess
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.settings.SettingsStore
import com.smartfocus.ai.data.usage.AppCatalog
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Prepares dashboard data and remembers the selected day, even when the phone is rotated. */
class DashboardViewModel(
    private val repository: UsageRepository,
    private val usageAccess: UsageAccess,
    private val screenAccess: ScreenAccess,
    detectionRepository: DetectionRepository,
    private val settingsStore: SettingsStore,
    log: DetectionLog,
    private val catalog: AppCatalog,
) : ViewModel() {
    private val hasAccess = MutableStateFlow(usageAccess.isGranted())
    private val detectionIsOn = MutableStateFlow(screenAccess.isGranted())
    private val selectedDate = MutableStateFlow<LocalDate?>(null)

    // Built again each time the screen is opened, so "today" is right after midnight.
    private val sevenDays = flow { emitAll(repository.lastSevenDays()) }

    /** Null until the first data arrives. */
    val uiState: StateFlow<DashboardUiState?> =
        combine(sevenDays, selectedDate, hasAccess, ::dashboardState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    /** Null until the first data arrives. */
    val protection: StateFlow<ProtectionStatus?> = combine(
        detectionRepository.watchedApps(),
        detectionIsOn,
        log.running,
        log.checks,
        settingsStore.settings,
    ) { watched, isOn, running, checks, settings ->
        ProtectionStatus(
            step = nextSetupStep(watched.isNotEmpty(), isOn, running),
            watchedApps = watched.map(::nameOf).sortedBy { it.lowercase() },
            lastLook = checks.firstOrNull()?.let { LastLook(nameOf(it.snapshot.packageName), it.time, it.kind) },
            settings = settings,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    private fun nameOf(packageName: String) = catalog.find(packageName)?.label ?: packageName

    fun setStrict(strict: Boolean) {
        viewModelScope.launch { settingsStore.update { if (strict) it.strict() else it.gentle() } }
    }

    /** Called whenever the screen appears, including on return from Android settings. */
    fun refresh() {
        hasAccess.value = usageAccess.isGranted()
        detectionIsOn.value = screenAccess.isGranted()
        viewModelScope.launch { repository.sync() }
    }

    fun selectDay(date: LocalDate) {
        selectedDate.value = date
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                DashboardViewModel(
                    repository = app.usageRepository,
                    usageAccess = app.usageAccess,
                    screenAccess = app.screenAccess,
                    detectionRepository = app.detectionRepository,
                    settingsStore = app.settingsStore,
                    log = app.detectionLog,
                    catalog = app.appCatalog,
                )
            }
        }
    }
}
