package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.ui.components.UsageAccessCard
import com.smartfocus.ai.ui.components.formatDate
import com.smartfocus.ai.ui.theme.SmartFocusTheme
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes

@Composable
fun DashboardScreen(
    onReviewApps: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val protection by viewModel.protection.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state?.let {
        DashboardContent(it, viewModel::selectDay, onReviewApps) {
            protection?.let { status ->
                if (status.step == null) {
                    StatusCard(status, viewModel::setStrict, Modifier.fillMaxWidth())
                } else {
                    SetupCard(status.step, onOpenSettings, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
internal fun DashboardContent(
    state: DashboardUiState,
    onSelectDay: (LocalDate) -> Unit,
    onReviewApps: () -> Unit,
    setup: @Composable () -> Unit = {},
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        // Detection comes first: without it nothing is stopped. Usage Access is only for the numbers.
        setup()
        if (!state.hasAccess) UsageAccessCard(Modifier.fillMaxWidth())
        // Without access there may still be earlier history worth showing.
        if (!state.hasAccess && !state.hasAnyUsage) return@Column
        Text(
            text = if (state.isLatestDay) stringResource(R.string.today) else formatDate(state.selected.date),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        ScoreCard(state, Modifier.fillMaxWidth())
        state.uncategorisedTime?.let { UncategorisedCard(it, onReviewApps, Modifier.fillMaxWidth()) }
        WeekChart(state.days, state.selected.date, onSelectDay, Modifier.fillMaxWidth())
        StatTiles(state.selected)
        CategoryCard(state.selected, Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun DashboardPreview() {
    val today = LocalDate.of(2026, 1, 7)
    val days = (6L downTo 0L).map { daysAgo ->
        DayUsage(
            date = today.minusDays(daysAgo),
            timeByCategory = AppCategory.entries.associateWith { (20 + 5 * daysAgo).minutes },
        )
    }
    SmartFocusTheme {
        dashboardState(days, selectedDate = null, hasAccess = true)?.let { DashboardContent(it, {}, {}) }
    }
}
