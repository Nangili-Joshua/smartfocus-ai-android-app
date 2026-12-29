package com.smartfocus.ai.ui.monitoring

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.AppUsage
import com.smartfocus.ai.ui.components.AppIcon
import com.smartfocus.ai.ui.components.UsageAccessCard
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.formatShortDate
import com.smartfocus.ai.ui.components.label
import java.time.LocalDate
import java.util.Date
import kotlin.time.Duration.Companion.milliseconds

/** The three ways to look at a day. */
enum class MonitoringView(@StringRes val label: Int) {
    Time(R.string.view_time),
    Opens(R.string.view_opens),
    History(R.string.view_history),
}

@Composable
fun MonitoringScreen(viewModel: MonitoringViewModel = viewModel(factory = MonitoringViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state?.let { MonitoringContent(it, viewModel::selectDay, viewModel::setCategory) }
}

@Composable
internal fun MonitoringContent(
    state: MonitoringUiState,
    onSelectDay: (LocalDate) -> Unit,
    onSetCategory: (packageName: String, AppCategory) -> Unit,
) {
    var view by rememberSaveable { mutableStateOf(MonitoringView.Time) }
    var editedPackage by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (!state.hasAccess) {
            item { UsageAccessCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) }
        }
        // Without access there may still be earlier history worth showing.
        if (state.hasAccess || state.apps.isNotEmpty()) {
            item { DayChips(state.days, state.selectedDate, onSelectDay) }
            item { ViewPicker(view, onSelect = { view = it }) }
            if (state.apps.isEmpty()) {
                item { Text(stringResource(R.string.no_usage), Modifier.padding(vertical = 24.dp)) }
            } else if (view == MonitoringView.History) {
                if (state.detections.isNotEmpty()) {
                    item { ListTitle(R.string.distractions_title) }
                    items(state.detections) { DetectionRow(it, labelOf(it.packageName, state.apps)) }
                    item { ListTitle(R.string.sessions_title) }
                }
                items(state.sessions) { TimeRow(it.packageName, it.label, it.start, it.end) }
            } else {
                item { Hint() }
                val apps = when (view) {
                    MonitoringView.Opens -> state.apps.sortedByDescending { it.opens }
                    else -> state.apps.sortedByDescending { it.time }
                }
                items(apps, key = { it.packageName }) { app ->
                    AppRow(app, onClick = { editedPackage = app.packageName })
                }
            }
        }
    }

    state.apps.find { it.packageName == editedPackage }?.let { app ->
        CategoryDialog(
            app = app,
            onSelect = { category ->
                onSetCategory(app.packageName, category)
                editedPackage = null
            },
            onDismiss = { editedPackage = null },
        )
    }
}

@Composable
private fun DayChips(days: List<LocalDate>, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(days) { day ->
            FilterChip(
                selected = day == selected,
                onClick = { onSelect(day) },
                label = { Text(if (day == days.first()) stringResource(R.string.today) else formatShortDate(day)) },
            )
        }
    }
}

@Composable
private fun ViewPicker(selected: MonitoringView, onSelect: (MonitoringView) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        MonitoringView.entries.forEachIndexed { index, view ->
            SegmentedButton(
                selected = view == selected,
                onClick = { onSelect(view) },
                shape = SegmentedButtonDefaults.itemShape(index, MonitoringView.entries.size),
                icon = {},
            ) {
                Text(stringResource(view.label))
            }
        }
    }
}

@Composable
private fun Hint() {
    Text(
        text = stringResource(R.string.category_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

@Composable
private fun AppRow(app: AppUsage, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.change_category), onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        AppIcon(app.packageName)
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(
                    R.string.app_details,
                    stringResource(app.category.label),
                    pluralStringResource(R.plurals.opened_times, app.opens, app.opens),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(formatDuration(app.time), style = MaterialTheme.typography.bodyLarge)
    }
}

/** The app may be missing from the list for a moment, until its use has been copied from Android. */
private fun labelOf(packageName: String, apps: List<AppUsage>): String =
    apps.find { it.packageName == packageName }?.label ?: packageName

@Composable
private fun ListTitle(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun DetectionRow(detection: Detection, appLabel: String) {
    val title = stringResource(R.string.app_details, stringResource(detection.kind.label), appLabel)
    val verdict = detection.verdict?.let { stringResource(it.label) }
    TimeRow(detection.packageName, title, detection.start, detection.end, note = verdict)
}

/** A title with its start time, end time and length. */
@Composable
private fun TimeRow(packageName: String, title: String, start: Long, end: Long, note: String? = null) {
    val timeFormat = DateFormat.getTimeFormat(LocalContext.current)
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        AppIcon(packageName)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(
                text = stringResource(
                    R.string.session_times,
                    timeFormat.format(Date(start)),
                    timeFormat.format(Date(end)),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(formatDuration((end - start).milliseconds), style = MaterialTheme.typography.bodyLarge)
    }
}
