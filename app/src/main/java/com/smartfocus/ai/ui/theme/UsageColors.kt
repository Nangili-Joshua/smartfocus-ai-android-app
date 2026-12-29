package com.smartfocus.ai.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.smartfocus.ai.data.usage.UsageKind

/** Chart colours, checked to stay distinguishable with common forms of colour blindness. */
data class UsageColors(val productive: Color, val neutral: Color, val unproductive: Color) {
    fun of(kind: UsageKind): Color = when (kind) {
        UsageKind.Productive -> productive
        UsageKind.Neutral -> neutral
        UsageKind.Unproductive -> unproductive
    }
}

internal val LightUsageColors = UsageColors(
    productive = Color(0xFF008A7E),
    neutral = Color(0xFF8A9391),
    unproductive = Color(0xFFC9650A),
)

internal val DarkUsageColors = UsageColors(
    productive = Color(0xFF2FA39B),
    neutral = Color(0xFF77817F),
    unproductive = Color(0xFFD9803A),
)

val LocalUsageColors = staticCompositionLocalOf { LightUsageColors }
