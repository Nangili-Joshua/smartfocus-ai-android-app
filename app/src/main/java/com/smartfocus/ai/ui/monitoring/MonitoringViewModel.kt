package com.smartfocus.ai.ui.monitoring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.detection.DetectionRepository
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.AppSession
import com.smartfocus.ai.data.usage.AppUsage
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import com.smartfocus.ai.data.usage.VISIBLE_DAYS
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MonitoringUiState(
    val hasAccess: Boolean,
    /** The days that can be chosen, latest first. */
    val days: List<LocalDate>,
    val selectedDate: LocalDate,
    val apps: List<AppUsage>,
    val sessions: List<AppSession>,
    val detections: List<Detection> = emptyList(),
)

class MonitoringViewModel(
    private val repository: UsageRepository,
    private val detectionRepository: DetectionRepository,
    private val usageAccess: UsageAccess,
) : ViewModel() {
    private val hasAccess = MutableStateFlow(usageAccess.isGranted())
    private val today = MutableStateFlow(repository.today())
    private val chosenDate = MutableStateFlow<LocalDate?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<MonitoringUiState?> =
        combine(hasAccess, today, chosenDate, ::Triple).flatMapLatest { (access, today, chosen) ->
            val days = (0 until VISIBLE_DAYS).map(today::minusDays)
            val date = chosen?.takeIf { it in days } ?: today
            combine(
                repository.appUsage(date),
                repository.sessions(date),
                detectionRepository.detections(date),
            ) { apps, sessions, detections ->
                MonitoringUiState(access, days, date, apps, sessions, detections)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    /** Called whenever the screen appears, including on return from Android settings. */
    fun refresh() {
        hasAccess.value = usageAccess.isGranted()
        today.value = repository.today()
        viewModelScope.launch { repository.sync() }
    }

    fun selectDay(date: LocalDate) {
        chosenDate.value = date
    }

    fun setCategory(packageName: String, category: AppCategory) {
        viewModelScope.launch { repository.setCategory(packageName, category) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                MonitoringViewModel(app.usageRepository, app.detectionRepository, app.usageAccess)
            }
        }
    }
}
