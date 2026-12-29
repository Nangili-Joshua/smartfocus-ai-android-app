package com.smartfocus.ai.ui.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.data.usage.disciplineScore
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDate
import com.smartfocus.ai.ui.components.formatDayMonth
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.formatShortDate

private val gridScores = listOf(0, 50, 100)

/** The discipline score of each day. Tap a column for its number, or open the list with all days. */
@Composable
fun ScoreChart(days: List<DayUsage>, modifier: Modifier = Modifier) {
    var selected by remember(days) { mutableStateOf<DayUsage?>(null) }
    var showList by rememberSaveable { mutableStateOf(false) }
    val scored = days.mapNotNull { day -> day.disciplineScore()?.let { day to it } }

    SectionCard(modifier) {
        Text(stringResource(R.string.score_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = selected?.let { stringResource(R.string.chart_selected, formatDate(it.date), scoreText(it)) }
                ?: stringResource(R.string.chart_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        val description = if (scored.isEmpty()) {
            stringResource(R.string.score_none)
        } else {
            stringResource(R.string.chart_description, scored.minOf { it.second }, scored.maxOf { it.second })
        }
        Columns(days, selected, onSelect = { selected = it }, Modifier.semantics { contentDescription = description })
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            Text(formatDayMonth(days.first().date), style = MaterialTheme.typography.labelMedium)
            Text("", Modifier.weight(1f))
            Text(formatDayMonth(days.last().date), style = MaterialTheme.typography.labelMedium)
        }
        TextButton(onClick = { showList = !showList }, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(if (showList) R.string.score_hide else R.string.chart_show_days))
        }
        if (showList) DayList(days)
    }
}

@Composable
private fun scoreText(day: DayUsage): String = day.disciplineScore()?.toString() ?: "–"

@Composable
private fun Columns(days: List<DayUsage>, selected: DayUsage?, onSelect: (DayUsage) -> Unit, modifier: Modifier) {
    val fill = MaterialTheme.colorScheme.primary
    val faded = fill.copy(alpha = 0.45f)
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val labels = gridScores.map { measurer.measure(it.toString(), labelStyle) }
    val labelWidth = labels.maxOf { it.size.width }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(150.dp)
            // The whole height above a day can be tapped, because a column can be very low or missing.
            .pointerInput(days) {
                detectTapGestures { tap ->
                    val left = labelWidth + 8.dp.toPx()
                    val index = ((tap.x - left) / (size.width - left) * days.size).toInt()
                    onSelect(days[index.coerceIn(days.indices)])
                }
            },
    ) {
        val top = 8.dp.toPx() // Room for half of the highest label
        val plotHeight = size.height - 2 * top
        val left = labelWidth + 8.dp.toPx()
        gridScores.forEachIndexed { index, score ->
            val y = top + plotHeight * (1 - score / 100f)
            drawLine(lineColor, Offset(left, y), Offset(size.width, y), 1.dp.toPx())
            val label = labels[index]
            drawText(label, topLeft = Offset((labelWidth - label.size.width).toFloat(), y - label.size.height / 2f))
        }
        val slot = (size.width - left) / days.size
        val barWidth = minOf(20.dp.toPx(), slot - 2.dp.toPx())
        val radius = CornerRadius(minOf(4.dp.toPx(), barWidth / 2))
        days.forEachIndexed { index, day ->
            val score = day.disciplineScore() ?: return@forEachIndexed
            val height = maxOf(plotHeight * score / 100f, 1.dp.toPx())
            val corner = Offset(left + slot * index + (slot - barWidth) / 2, top + plotHeight - height)
            val bar = RoundRect(Rect(corner, Size(barWidth, height)), topLeft = radius, topRight = radius)
            drawPath(Path().apply { addRoundRect(bar) }, if (selected == null || selected == day) fill else faded)
        }
    }
}

/** The same days as text, latest first. */
@Composable
private fun DayList(days: List<DayUsage>) {
    DayRow(
        stringResource(R.string.list_day),
        stringResource(R.string.list_score),
        stringResource(R.string.stat_screen_time),
        stringResource(R.string.stat_unproductive),
        FontWeight.SemiBold,
    )
    days.reversed().forEach { day ->
        DayRow(
            formatShortDate(day.date),
            scoreText(day),
            formatDuration(day.screenTime),
            formatDuration(day.timeFor(UsageKind.Unproductive)),
        )
    }
}

@Composable
private fun DayRow(day: String, score: String, screen: String, unproductive: String, weight: FontWeight? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) {}) {
        val style = MaterialTheme.typography.bodyMedium
        Text(day, Modifier.weight(1f), style = style, fontWeight = weight)
        Text(score, Modifier.weight(0.8f), style = style, fontWeight = weight)
        Text(screen, Modifier.weight(1.2f), style = style, fontWeight = weight)
        Text(unproductive, Modifier.weight(1.3f), style = style, fontWeight = weight)
    }
}
