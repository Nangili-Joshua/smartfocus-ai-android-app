package com.smartfocus.ai.ui.assistant

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.assistant.Place
import com.smartfocus.ai.ui.components.SectionCard

private val suggestions = listOf(
    R.string.ask_review,
    R.string.ask_tips,
    R.string.ask_peak,
    R.string.ask_top_apps,
    R.string.ask_compare,
    R.string.ask_shorts,
)

@Composable
fun AssistantScreen(
    onOpen: (Place) -> Unit,
    viewModel: AssistantViewModel = viewModel(factory = AssistantViewModel.Factory),
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    AssistantContent(messages, viewModel::ask, onOpen)
}

@Composable
internal fun AssistantContent(messages: List<Message>, onAsk: (String) -> Unit, onOpen: (Place) -> Unit) {
    val list = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) list.animateScrollToItem(messages.size) // The introduction comes first
    }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)) {
        LazyColumn(
            state = list,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        ) {
            item { Introduction() }
            items(messages) { MessageBubble(it, onOpen) }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            suggestions.forEach { id ->
                val question = stringResource(id)
                SuggestionChip(onClick = { onAsk(question) }, label = { Text(question) })
            }
        }
        QuestionField(onAsk)
    }
}

@Composable
private fun Introduction() {
    SectionCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.assistant_intro), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = stringResource(R.string.assistant_limits),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun MessageBubble(message: Message, onOpen: (Place) -> Unit) {
    Box(
        contentAlignment = if (message.fromYou) Alignment.CenterEnd else Alignment.CenterStart,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (message.fromYou) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    // Answers are read aloud by a screen reader as soon as they appear.
                    modifier = if (message.fromYou) {
                        Modifier
                    } else {
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    },
                )
                message.place?.let { place ->
                    TextButton(onClick = { onOpen(place) }) {
                        Text(
                            stringResource(
                                when (place) {
                                    Place.Focus -> R.string.open_focus
                                    Place.Settings -> R.string.open_settings
                                    Place.Apps -> R.string.review_apps
                                },
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionField(onAsk: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    fun send() {
        if (text.isBlank()) return
        onAsk(text)
        text = ""
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.assistant_question)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { send() }),
            modifier = Modifier.weight(1f),
        )
        Button(onClick = ::send, enabled = text.isNotBlank()) { Text(stringResource(R.string.assistant_ask)) }
    }
}
