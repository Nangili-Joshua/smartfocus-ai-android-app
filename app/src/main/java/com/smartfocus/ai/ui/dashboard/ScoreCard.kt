package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import kotlin.math.abs
import kotlin.time.Duration

/** The discipline score, a short message, and an explanation of how the score is worked out. */
@Composable
fun ScoreCard(state: DashboardUiState, modifier: Modifier = Modifier) {
    var showExplanation by rememberSaveable { mutableStateOf(false) }

    SectionCard(modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScoreRing(state.score)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.score_title), style = MaterialTheme.typography.titleMedium)
                state.scoreChange?.let {
                    Text(
                        text = scoreChangeText(it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(motivation(state), style = MaterialTheme.typography.bodyLarge)
            }
        }
        TextButton(
            onClick = { showExplanation = !showExplanation },
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(stringResource(if (showExplanation) R.string.score_hide else R.string.score_explain))
        }
        if (showExplanation) {
            Text(
                text = stringResource(R.string.score_explanation),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun ScoreRing(score: Int?) {
    val fill = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.primaryContainer
    val description = if (score == null) {
        stringResource(R.string.score_none)
    } else {
        stringResource(R.string.score_description, score)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(112.dp)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Canvas(Modifier.size(112.dp)) {
            val width = 10.dp.toPx()
            val stroke = Stroke(width, cap = StrokeCap.Round)
            val topLeft = Offset(width / 2, width / 2)
            val arcSize = Size(size.width - width, size.height - width)
            drawArc(track, 0f, 360f, useCenter = false, topLeft, arcSize, style = stroke)
            if (score != null && score > 0) {
                drawArc(fill, -90f, 3.6f * score, useCenter = false, topLeft, arcSize, style = stroke)
            }
        }
        Text(
            text = score?.toString() ?: "–",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun scoreChangeText(change: Int): String = when {
    change > 0 -> stringResource(R.string.score_up, change)
    change < 0 -> stringResource(R.string.score_down, abs(change))
    else -> stringResource(R.string.score_same)
}

@Composable
private fun motivation(state: DashboardUiState): String {
    val unproductive = formatDuration(state.selected.timeFor(UsageKind.Unproductive))
    return when {
        state.selected.screenTime == Duration.ZERO -> stringResource(R.string.message_no_data)
        state.score == null -> stringResource(R.string.message_no_score)
        state.score >= 75 -> stringResource(R.string.message_high)
        state.score >= 45 -> stringResource(R.string.message_medium, unproductive)
        else -> stringResource(R.string.message_low, unproductive)
    }
}
