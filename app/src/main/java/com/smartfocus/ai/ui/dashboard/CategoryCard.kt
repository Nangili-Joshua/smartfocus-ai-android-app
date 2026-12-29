package com.smartfocus.ai.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.AppCategory
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.ui.components.SectionCard
import com.smartfocus.ai.ui.components.formatDuration
import com.smartfocus.ai.ui.components.label
import com.smartfocus.ai.ui.theme.LocalUsageColors
import kotlin.time.Duration

/** Time per category that was used, longest first. Bar colours mean the same as in the week chart. */
@Composable
fun CategoryCard(day: DayUsage, modifier: Modifier = Modifier) {
    val categories = AppCategory.entries
        .map { it to (day.timeByCategory[it] ?: Duration.ZERO) }
        .filter { it.second > Duration.ZERO }
        .sortedByDescending { it.second }
    if (categories.isEmpty()) return
    val longest = categories.first().second

    SectionCard(modifier) {
        Text(stringResource(R.string.categories_title), style = MaterialTheme.typography.titleMedium)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(top = 12.dp),
        ) {
            categories.forEach { (category, time) ->
                CategoryRow(category, time, longest)
            }
        }
    }
}

@Composable
private fun CategoryRow(category: AppCategory, time: Duration, longest: Duration) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(category.label),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(formatDuration(time), style = MaterialTheme.typography.bodyMedium)
        }
        Box(
            Modifier
                .fillMaxWidth((time / longest).toFloat())
                .height(8.dp)
                .background(
                    color = LocalUsageColors.current.of(category.kind),
                    shape = RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp),
                ),
        )
    }
}
