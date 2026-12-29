package com.smartfocus.ai.ui.reports

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.data.report.Period
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.report.ReportRepository
import com.smartfocus.ai.data.usage.UsageAccess
import com.smartfocus.ai.data.usage.UsageRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReportsUiState(val report: Report, val hasAccess: Boolean)

class ReportsViewModel(
    private val reports: ReportRepository,
    private val usageRepository: UsageRepository,
    private val usageAccess: UsageAccess,
    private val exporter: ReportExporter,
) : ViewModel() {
    private val period = MutableStateFlow(Period.Week)
    private val hasAccess = MutableStateFlow(usageAccess.isGranted())

    /** True or false after an export, until the message about it was shown. */
    val exported: StateFlow<Boolean?> field = MutableStateFlow<Boolean?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ReportsUiState?> =
        combine(period.flatMapLatest(reports::report), hasAccess, ::ReportsUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    fun refresh() {
        hasAccess.value = usageAccess.isGranted()
        viewModelScope.launch { usageRepository.sync() }
    }

    fun selectPeriod(selected: Period) {
        period.value = selected
    }

    fun export(file: Uri, format: ExportFormat) {
        val report = uiState.value?.report ?: return
        viewModelScope.launch { exported.value = exporter.export(report, format, file) }
    }

    fun exportShown() {
        exported.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                ReportsViewModel(app.reportRepository, app.usageRepository, app.usageAccess, ReportExporter(app))
            }
        }
    }
}
