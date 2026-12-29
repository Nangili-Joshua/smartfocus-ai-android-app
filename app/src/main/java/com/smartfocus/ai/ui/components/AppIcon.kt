package com.smartfocus.ai.ui.components

import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The app's own icon, or a plain circle while it loads and for apps that were uninstalled. */
@Composable
fun AppIcon(packageName: String, modifier: Modifier = Modifier) {
    val packages = LocalContext.current.packageManager
    val icon by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = withContext(Dispatchers.IO) {
            try {
                packages.getApplicationIcon(packageName).toBitmap(ICON_PIXELS, ICON_PIXELS).asImageBitmap()
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        }
    }
    // The app's name is always written next to the icon, so the icon needs no description.
    when (val image = icon) {
        null -> Box(modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape))
        else -> Image(image, contentDescription = null, modifier = modifier.size(40.dp))
    }
}

private const val ICON_PIXELS = 144
