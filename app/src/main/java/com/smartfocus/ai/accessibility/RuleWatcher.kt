package com.smartfocus.ai.accessibility

import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.blocking.ActiveRules
import com.smartfocus.ai.data.focus.FocusPlan
import com.smartfocus.ai.data.focus.Schedule
import com.smartfocus.ai.data.settings.AppSettings
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** How often the time spent in an app is brought up to date while the app is open. */
private const val USAGE_REFRESH = 60_000L

/** Knows which focus times and daily limits are in force. Used by the service only. */
class RuleWatcher(private val app: SmartFocusApplication) {
    private var plan: FocusPlan? = null
    private var schedules = emptyList<Schedule>()
    private var limits = emptyMap<String, Int>()
    private var lastRefresh = 0L

    fun start(scope: CoroutineScope) {
        scope.launch { app.focusRepository.currentPlan().collect { plan = it } }
        scope.launch { app.focusRepository.schedules().collect { schedules = it } }
        scope.launch { app.focusRepository.limits().collect { limits = it } }
    }

    /** [ongoingShortVideo] is the length of a short-video visit that has not been saved yet. */
    suspend fun rulesFor(
        packageName: String,
        isShortVideo: Boolean,
        ongoingShortVideo: Long,
        time: Long,
        settings: AppSettings,
    ) = ActiveRules(
        focusUntil = focusUntil(time),
        reachedLimit = reachedAppLimit(packageName, time)
            ?: settings.shortVideoLimitMinutes?.takeIf {
                isShortVideo &&
                    app.detectionRepository.shortVideoMillisToday() + ongoingShortVideo >= it * 60_000L
            },
    )

    private fun focusUntil(time: Long): Long? {
        plan?.phaseAt(time)?.let { return if (it.isBreak) null else it.endsAt }
        val zone = ZoneId.systemDefault()
        val now = Instant.ofEpochMilli(time).atZone(zone).toLocalDateTime()
        return schedules.mapNotNull { it.runningUntil(now) }.maxOrNull()?.atZone(zone)?.toInstant()?.toEpochMilli()
    }

    private suspend fun reachedAppLimit(packageName: String, time: Long): Int? {
        val limit = limits[packageName] ?: return null
        if (time - lastRefresh !in 0 until USAGE_REFRESH) {
            app.usageRepository.sync()
            lastRefresh = time
        }
        return limit.takeIf { app.usageRepository.timeToday(packageName).inWholeMinutes >= it }
    }
}
