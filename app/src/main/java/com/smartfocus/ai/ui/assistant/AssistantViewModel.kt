package com.smartfocus.ai.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.assistant.AnswerWriter
import com.smartfocus.ai.assistant.Place
import com.smartfocus.ai.assistant.understand
import com.smartfocus.ai.data.report.ReportRepository
import com.smartfocus.ai.data.settings.SettingsStore
import com.smartfocus.ai.data.usage.UsageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class Message(val text: String, val fromYou: Boolean, val place: Place? = null)

/** Keeps the conversation until the app closes. It is never saved. */
class AssistantViewModel(
    private val reports: ReportRepository,
    private val usageRepository: UsageRepository,
    private val settingsStore: SettingsStore,
    private val writer: AnswerWriter,
) : ViewModel() {
    val messages: StateFlow<List<Message>> field = MutableStateFlow(emptyList<Message>())

    /** Answers appear in the order of the questions, even when you ask quickly. */
    private val answering = Mutex()

    fun ask(text: String) {
        val asked = text.trim().ifEmpty { return }
        viewModelScope.launch {
            answering.withLock {
                messages.update { it + Message(asked, fromYou = true) }
                usageRepository.sync()
                val question = understand(asked, usageRepository.appNames())
                val report = reports.report(question.period).first()
                val answer = writer.answer(question, report, settingsStore.settings.first())
                messages.update { it + Message(answer.text, fromYou = false, answer.place) }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SmartFocusApplication
                AssistantViewModel(app.reportRepository, app.usageRepository, app.settingsStore, AnswerWriter(app))
            }
        }
    }
}
