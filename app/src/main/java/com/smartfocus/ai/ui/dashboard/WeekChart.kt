package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDate
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.label
import com.smartfocus.ai.ui.theme.LocalUsageColors
import com.smartfocus.ai.ui.theme.UsageColors
import java.time.LocalDate
import java.time.format.TextStyle
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.DurationUnit

private val PlotHeight = 160.dp
private val PlotTop = 8.dp // room for the top half of the highest axis label

/** One stacked column per day. Tapping a day shows its numbers in the rest of the dashboard. */
@Composable
fun WeekChart(
    days: List<DayUsage>,
    selectedDate: LocalDate,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val axisStep = axisStepHours(days.maxOf { it.screenTime })
    val axisMax = (axisStep * AXIS_INTERVALS).hours

    SectionCard(modifier) {
        Text(stringResource(R.string.week_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.week_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Legend(Modifier.padding(top = 12.dp, bottom = 12.dp))
        Box {
            val axisWidth = axis(axisStep)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = axisWidth)
                    .selectableGroup(),
            ) {
                days.forEach { day ->
                    DayColumn(
                        day = day,
                        axisMax = axisMax,
                        selected = day.date == selectedDate,
                        onClick = { onSelectDay(day.date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private const val AXIS_INTERVALS = 4

/** Hours between grid lines, so that four whole-hour steps cover the longest day. */
internal fun axisStepHours(longestDay: Duration): Int =
    ceil(longestDay.toDouble(DurationUnit.HOURS) / AXIS_INTERVALS).toInt().coerceAtLeast(1)

@Composable
private fun Legend(modifier: Modifier = Modifier) {
    val colors = LocalUsageColors.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        UsageKind.entries.forEach { kind ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(colors.of(kind), CircleShape))
                Text(
                    text = stringResource(kind.label),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}

/** Draws the grid lines and hour labels. Returns the width the labels need. */
@Composable
private fun axis(stepHours: Int): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val labels = (0..AXIS_INTERVALS).map { step ->
        measurer.measure(stringResource(R.string.duration_hours, step * stepHours), style)
    }
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val labelWidth = labels.maxOf { it.size.width }
    val axisWidth = with(LocalDensity.current) { labelWidth.toDp() } + 8.dp

    Canvas(Modifier.fillMaxWidth().height(PlotTop + PlotHeight).clearAndSetSemantics {}) {
        labels.forEachIndexed { step, label ->
            val y = size.height - PlotHeight.toPx() * step / AXIS_INTERVALS
            drawLine(lineColor, Offset(axisWidth.toPx(), y), Offset(size.width, y), 1.dp.toPx())
            drawText(label, topLeft = Offset((labelWidth - label.size.width).toFloat(), y - label.size.height / 2f))
        }
    }
    return axisWidth
}

@Composable
private fun DayColumn(
    day: DayUsage,
    axisMax: Duration,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUsageColors.current
    val locale = LocalConfiguration.current.locales[0]
    val description = stringResource(
        R.string.day_description,
        formatDate(day.date),
        formatDuration(day.screenTime),
        formatDuration(day.timeFor(UsageKind.Productive)),
        formatDuration(day.timeFor(UsageKind.Unproductive)),
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f) else Color.Transparent,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.padding(top = PlotTop).fillMaxWidth().height(PlotHeight)) {
            drawStack(day, axisMax, colors)
        }
        Text(
            text = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier.padding(vertical = 8.dp).clearAndSetSemantics {},
        )
    }
}

/** Draws the day's segments upwards from the baseline, rounding only the top of the column. */
private fun DrawScope.drawStack(day: DayUsage, axisMax: Duration, colors: UsageColors) {
    val segments = UsageKind.entries.filter { day.timeFor(it) > Duration.ZERO }
    val barWidth = minOf(20.dp.toPx(), size.width * 0.6f)
    val left = (size.width - barWidth) / 2
    val gap = 2.dp.toPx()
    var bottom = size.height

    segments.forEach { kind ->
        val height = (size.height * (day.timeFor(kind) / axisMax)).toFloat()
        val isTop = kind == segments.last()
        // The gap comes out of the segment itself, so the column's total height stays accurate.
        val visible = if (isTop) height else (height - gap).coerceAtLeast(1f)
        val rect = Rect(Offset(left, bottom - visible), Size(barWidth, visible))
        val radius = if (isTop) CornerRadius(4.dp.toPx()) else CornerRadius.Zero
        val path = Path().apply { addRoundRect(RoundRect(rect, topLeft = radius, topRight = radius)) }
        drawPath(path, colors.of(kind))
        bottom -= height
    }
}
