package com.smartfocus.ai.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.SettingSwitch

/** Turns content judgement on, after saying what it reads. Your own words overrule the AI. */
@Composable
fun ContentCard(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.content_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.content_what), style = MaterialTheme.typography.bodyMedium)
            SettingSwitch(
                title = stringResource(R.string.content_switch),
                checked = settings.judgeContent,
                onChange = { on -> onChange { it.copy(judgeContent = on) } },
            )
            if (settings.judgeContent) {
                WordField(R.string.content_useful, settings.usefulWords) { text ->
                    onChange { it.copy(usefulWords = text) }
                }
                WordField(R.string.content_distracting, settings.distractingWords) { text ->
                    onChange { it.copy(distractingWords = text) }
                }
                Text(
                    text = stringResource(R.string.content_words_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WordField(@StringRes label: Int, saved: String, onSave: (String) -> Unit) {
    // The field keeps its own text, so that saving in the background never moves the cursor.
    var text by rememberSaveable { mutableStateOf(saved) }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            onSave(it)
        },
        label = { Text(stringResource(label)) },
        modifier = Modifier.fillMaxWidth(),
    )
}
