package com.smartfocus.ai.blocking

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.smartfocus.ai.ui.theme.SmartFocusTheme

/**
 * Covers the app below with a SmartFocus screen. It does not close or change the other app.
 *
 * The window belongs to the accessibility service, so no extra "draw over other apps" permission
 * is needed. The phone's own Back, Home and notifications keep working. All functions must be
 * called on the main thread.
 */
class InterruptionOverlay(private val service: AccessibilityService) {
    private val windows = service.getSystemService(WindowManager::class.java)
    private val audio = service.getSystemService(AudioManager::class.java)
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null

    // Asking for the sound makes well-behaved apps pause their video.
    private val soundRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build())
        .setOnAudioFocusChangeListener {}
        .build()

    fun show(interruption: Interruption, appLabel: String, emergencyMinutes: Int, onChoice: (Choice) -> Unit) {
        hide()
        val newOwner = OverlayOwner()
        val newView = ComposeView(service).apply {
            setViewTreeLifecycleOwner(newOwner)
            setViewTreeSavedStateRegistryOwner(newOwner)
            setContent {
                SmartFocusTheme { InterruptionScreen(interruption, appLabel, emergencyMinutes, onChoice) }
            }
        }
        val layout = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.OPAQUE,
        )
        windows.addView(newView, layout)
        newOwner.start()
        view = newView
        owner = newOwner
        audio.requestAudioFocus(soundRequest)
    }

    fun hide() {
        val shown = view ?: return
        view = null
        windows.removeView(shown)
        owner?.stop()
        owner = null
        audio.abandonAudioFocusRequest(soundRequest)
    }
}

/** Compose needs these to run. An activity provides them by itself, but a service does not. */
private class OverlayOwner : SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

    init {
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.CREATED
    }

    fun start() {
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.DESTROYED
    }
}
