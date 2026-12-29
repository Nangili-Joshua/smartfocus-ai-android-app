package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.ui.components.formatDuration
import kotlin.time.Duration

/** Points out time that the score ignores, so a high score is not misleading. */
@Composable
fun UncategorisedCard(time: Duration, onReviewApps: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp)) {
            Text(
                text = stringResource(R.string.uncategorised_notice, formatDuration(time)),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onReviewApps, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.review_apps), color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
        }
    }
}
