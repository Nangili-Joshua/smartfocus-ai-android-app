package com.smartfocus.ai.ui.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smartfocus.ai.R
import com.smartfocus.ai.data.usage.DayUsage
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.ui.components.Tile
import com.smartfocus.ai.ui.components.TileGrid
import com.smartfocus.ai.ui.components.formatDuration

/** The day's main numbers. Numbers that were not measured are left out. */
@Composable
fun StatTiles(day: DayUsage, modifier: Modifier = Modifier) {
    val tiles = listOfNotNull(
        R.string.stat_screen_time to formatDuration(day.screenTime),
        R.string.stat_productive to formatDuration(day.timeFor(UsageKind.Productive)),
        R.string.stat_unproductive to formatDuration(day.timeFor(UsageKind.Unproductive)),
        day.shortVideoTime?.let { R.string.stat_short_videos to formatDuration(it) },
        day.distractionsDetected?.let { R.string.stat_detected to it.toString() },
        day.focusTime?.let { R.string.stat_focus to formatDuration(it) },
        day.distractionsInterrupted?.let { R.string.stat_interrupted to it.toString() },
    )
    TileGrid(tiles.map { (label, value) -> Tile(stringResource(label), value) }, modifier)
}
