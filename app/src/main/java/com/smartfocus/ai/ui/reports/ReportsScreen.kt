package com.smartfocus.ai.ui.reports

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.report.AppTotal
import com.smartfocus.ai.data.report.Period
import com.smartfocus.ai.data.report.Report
import com.smartfocus.ai.data.report.Summary
import com.smartfocus.ai.ui.components.OptionChips
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.Tile
import com.smartfocus.ai.ui.components.TileGrid
import com.smartfocus.ai.ui.components.UsageAccessCard
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.label
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@Composable
fun ReportsScreen(viewModel: ReportsViewModel = viewModel(factory = ReportsViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val exported by viewModel.exported.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    // Android's own file picker decides where the file goes, so no storage permission is needed.
    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) {
        if (it != null) viewModel.export(it, ExportFormat.Pdf)
    }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) {
        if (it != null) viewModel.export(it, ExportFormat.Csv)
    }
    LaunchedEffect(exported) {
        val succeeded = exported ?: return@LaunchedEffect
        val message = if (succeeded) R.string.export_done else R.string.export_failed
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        viewModel.exportShown()
    }
    state?.let { current ->
        ReportsContent(current, viewModel::selectPeriod) { format ->
            val name = "smartfocus-${current.report.current.days.last().date}"
            when (format) {
                ExportFormat.Pdf -> savePdf.launch("$name.pdf")
                ExportFormat.Csv -> saveCsv.launch("$name.csv")
            }
        }
    }
}

@Composable
internal fun ReportsContent(
    state: ReportsUiState,
    onSelectPeriod: (Period) -> Unit,
    onExport: (ExportFormat) -> Unit,
) {
    val report = state.report
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (!state.hasAccess) UsageAccessCard(Modifier.fillMaxWidth())
        OptionChips(
            title = stringResource(R.string.report_period),
            options = Period.entries,
            selected = report.period,
            label = { stringResource(it.label) },
            onSelect = onSelectPeriod,
        )
        if (!report.current.hasUsage) {
            SectionCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.report_empty), style = MaterialTheme.typography.bodyLarge)
            }
            return@Column
        }
        if (report.period.days > 1) {
            Text(stringResource(R.string.report_average), style = MaterialTheme.typography.bodyMedium)
        }
        TileGrid(tiles(report))
        if (report.period.days > 1) ScoreChart(report.current.days, Modifier.fillMaxWidth())
        TopAppsCard(report.apps, Modifier.fillMaxWidth())
        ExportCard(onExport, Modifier.fillMaxWidth())
    }
}

@Composable
private fun tiles(report: Report): List<Tile> {
    val now = report.current
    val before = report.previous
    return listOfNotNull(
        now.score?.let { score ->
            Tile(stringResource(R.string.score_title), score.toString(), before?.score?.let { scoreNote(score - it) })
        },
        timeTile(R.string.stat_screen_time, now, before) { it.screenTime },
        timeTile(R.string.stat_productive, now, before) { it.productive },
        timeTile(R.string.stat_unproductive, now, before) { it.unproductive },
        now.shortVideos?.let { Tile(stringResource(R.string.stat_short_videos), formatDuration(it)) },
        now.focusTime.takeIf { it > Duration.ZERO }?.let {
            Tile(stringResource(R.string.stat_focus), formatDuration(it), totalNote(report))
        },
        now.detected?.let { Tile(stringResource(R.string.stat_detected), it.toString(), totalNote(report)) },
        now.interruptionsShown.takeIf { it > 0 }?.let {
            Tile(
                label = stringResource(R.string.stat_success),
                value = stringResource(R.string.success_value, now.interruptionsLeft, it),
                note = stringResource(R.string.success_note),
            )
        },
        report.streak.takeIf { it > 0 }?.let {
            Tile(stringResource(R.string.stat_streak), pluralStringResource(R.plurals.days, it, it))
        },
    )
}

@Composable
private fun totalNote(report: Report): String? =
    if (report.period.days > 1) stringResource(R.string.report_total) else null

@Composable
private fun timeTile(@StringRes label: Int, now: Summary, before: Summary?, time: (Summary) -> Duration): Tile {
    val change = before?.let { time(now) - time(it) }
    val note = when {
        change == null -> null
        change.absoluteValue < 1.minutes -> stringResource(R.string.change_same)
        change > Duration.ZERO -> stringResource(R.string.change_more, formatDuration(change))
        else -> stringResource(R.string.change_less, formatDuration(-change))
    }
    return Tile(stringResource(label), formatDuration(time(now)), note)
}

@Composable
private fun scoreNote(change: Int): String = when {
    change > 0 -> stringResource(R.string.change_more, change.toString())
    change < 0 -> stringResource(R.string.change_less, (-change).toString())
    else -> stringResource(R.string.change_same)
}

@Composable
private fun TopAppsCard(apps: List<AppTotal>, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Text(stringResource(R.string.report_top_apps), style = MaterialTheme.typography.titleMedium)
        apps.take(TOP_APPS).forEach { app ->
            Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(app.label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = stringResource(app.category.label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(formatDuration(app.time), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun ExportCard(onExport: (ExportFormat) -> Unit, modifier: Modifier = Modifier) {
    SectionCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.export_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.export_help), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = { onExport(ExportFormat.Pdf) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.export_pdf))
            }
            OutlinedButton(onClick = { onExport(ExportFormat.Csv) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.export_csv))
            }
        }
    }
}
