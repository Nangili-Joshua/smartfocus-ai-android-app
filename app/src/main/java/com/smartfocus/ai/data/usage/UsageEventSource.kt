package com.smartfocus.ai.data.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/** The few Android usage events the app needs, in a simple form that is easy to test. */
sealed interface UsageEvent {
    val time: Long

    data class ScreenShown(val packageName: String, val activity: String, override val time: Long) : UsageEvent
    data class ScreenHidden(val packageName: String, val activity: String, override val time: Long) : UsageEvent

    /** The display turned off or the phone shut down, so nothing is in use any more. */
    data class PhoneIdle(override val time: Long) : UsageEvent
}

fun interface UsageEventSource {
    /** Events between two times in milliseconds, oldest first. */
    fun events(from: Long, to: Long): List<UsageEvent>
}

/** Reads events from Android. Android itself keeps them for only a few days. */
class AndroidUsageEventSource(private val context: Context) : UsageEventSource {

    override fun events(from: Long, to: Long): List<UsageEvent> {
        val manager = context.getSystemService(UsageStatsManager::class.java)
        // Null while the phone has restarted and has not been unlocked yet.
        val source = manager.queryEvents(from, to) ?: return emptyList()
        val event = UsageEvents.Event()
        return buildList {
            while (source.getNextEvent(event)) {
                event.toUsageEvent()?.let(::add)
            }
        }
    }

    private fun UsageEvents.Event.toUsageEvent(): UsageEvent? = when (eventType) {
        SHOWN -> UsageEvent.ScreenShown(packageName, className.orEmpty(), timeStamp)
        HIDDEN -> UsageEvent.ScreenHidden(packageName, className.orEmpty(), timeStamp)
        SCREEN_OFF, SHUTDOWN, STARTUP -> UsageEvent.PhoneIdle(timeStamp)
        else -> null
    }

    /**
     * Values from [UsageEvents.Event]. They are repeated here because some of the names only exist
     * on newer Android versions; older versions simply never send those events.
     */
    private companion object {
        const val SHOWN = 1 // ACTIVITY_RESUMED
        const val HIDDEN = 2 // ACTIVITY_PAUSED
        const val SCREEN_OFF = 16 // SCREEN_NON_INTERACTIVE
        const val SHUTDOWN = 26 // DEVICE_SHUTDOWN
        const val STARTUP = 27 // DEVICE_STARTUP
    }
}
