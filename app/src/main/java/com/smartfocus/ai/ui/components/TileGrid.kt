package com.smartfocus.ai.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** One number with its name. [note] can say how it changed. */
data class Tile(val label: String, val value: String, val note: String? = null)

/** Numbers in small cards, two per row, or one per row when you use very large text. */
@Composable
fun TileGrid(tiles: List<Tile>, modifier: Modifier = Modifier) {
    val perRow = if (LocalDensity.current.fontScale >= 1.5f) 1 else 2
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(perRow).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(IntrinsicSize.Min),
            ) {
                row.forEach { TileCard(it, Modifier.weight(1f).fillMaxHeight()) }
                if (row.size < perRow) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TileCard(tile: Tile, modifier: Modifier = Modifier) {
    // Merged so a screen reader reads the label and value together.
    SectionCard(modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = tile.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(tile.value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        tile.note?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
