package com.smartfocus.ai.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.SectionCard

/** What is stored, and the buttons that delete it. */
@Composable
fun DataCard(onDelete: (settingsToo: Boolean) -> Unit, modifier: Modifier = Modifier) {
    // Null while no question is open. Otherwise: whether the settings are deleted too.
    var asking by rememberSaveable { mutableStateOf<Boolean?>(null) }

    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.data_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.data_stored), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.data_not_stored), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = { asking = false }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.data_delete_history))
            }
            OutlinedButton(onClick = { asking = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.data_delete_all))
            }
        }
    }

    asking?.let { settingsToo ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = {
                Text(stringResource(if (settingsToo) R.string.data_delete_all else R.string.data_delete_history))
            },
            text = { Text(stringResource(R.string.data_delete_warning)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(settingsToo)
                        asking = null
                    },
                ) { Text(stringResource(R.string.data_delete_confirm)) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
