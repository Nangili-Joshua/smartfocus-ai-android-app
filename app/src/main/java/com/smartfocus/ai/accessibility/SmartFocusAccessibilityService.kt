package com.smartfocus.ai.accessibility

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.blocking.Choice
import com.smartfocus.ai.blocking.Interruption
import com.smartfocus.ai.blocking.InterruptionOverlay
import com.smartfocus.ai.blocking.InterruptionPolicy
import com.smartfocus.ai.classifier.findTitle
import com.smartfocus.ai.data.detection.Detection
import com.smartfocus.ai.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Looks at the screen of the apps you chose, and only those.
 *
 * Android is told to send events from the chosen apps only. While one of them is open, the screen
 * is checked every two seconds. The rest of the time this service does nothing.
 */
class SmartFocusAccessibilityService : AccessibilityService() {
    // One task at a time, away from the main thread, so the phone never has to wait for a check.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val app get() = application as SmartFocusApplication

    private val reader = ScreenReader()
    private val tracker = DetectionTracker()
    private var watchedApps = emptySet<String>()
    private var checking: Job? = null
    private val policy = InterruptionPolicy()
    private val ruleWatcher by lazy { RuleWatcher(app) }
    private val overlay by lazy { InterruptionOverlay(this) }

    /** The interruption that covers the screen now. Only used by [scope]. */
    private var shown: Interruption? = null
    private var unconfirmedChecks = 0
    private var settings = AppSettings()
    private val contentTimer = ContentTimer { packageName, learning, entertainment ->
        app.detectionRepository.addContentTime(packageName, learning, entertainment)
    }

    override fun onServiceConnected() {
        app.detectionLog.setRunning(true)
        ruleWatcher.start(scope)
        scope.launch { app.settingsStore.settings.collect { settings = it } }
        scope.launch {
            app.detectionRepository.watchedApps().collect { apps ->
                watchedApps = apps
                listenOnlyTo(apps)
            }
        }
    }

    private fun listenOnlyTo(apps: Set<String>) {
        // Android treats an empty list as "every app", so SmartFocus itself is used in its place.
        serviceInfo = serviceInfo?.apply {
            packageNames = apps.ifEmpty { setOf(packageName) }.toTypedArray()
        } ?: return
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val source = event.packageName?.toString() ?: return
        val moved = event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED && event.isVertical()
        val time = System.currentTimeMillis()
        scope.launch {
            if (source !in watchedApps) return@launch
            if (moved) tracker.movement(source, time)
            if (checking?.isActive != true) checking = launch { checkWhileOpen() }
        }
    }

    private fun AccessibilityEvent.isVertical(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.P || countsAsVertical(scrollDeltaX, scrollDeltaY)

    private suspend fun checkWhileOpen() {
        app.detectionLog.setRunning(true)
        app.detectionRepository.markMonitoredToday()
        do {
            val watchedAppIsOpen = check(System.currentTimeMillis())
            delay(CHECK_INTERVAL)
        } while (watchedAppIsOpen || tracker.isTracking)
        contentTimer.save()
    }

    /** Checks the screen once. Returns false when none of the chosen apps is in front. */
    private suspend fun check(time: Long): Boolean {
        shown?.let { return checkWhileCovered(it, time) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) clearCache() // Always look at the real screen
        val root = if (screenIsOn()) rootInActiveWindow else null
        val openApp = root?.packageName?.toString()?.takeIf { it in watchedApps }
        if (root == null || openApp == null) {
            save(tracker.observe(packageName = null, kind = null, time))
            return false
        }

        val texts = if (settings.judgeContent) mutableListOf<String>() else null
        val snapshot = reader.read(openApp, root, texts)
        val evidence = snapshot.shortVideoEvidence(tracker.recentSwipes(openApp, time))
        val kind = tracker.kindAt(openApp, time, isShortVideo = evidence != null)
        // Only something you are watching is judged, not the many titles in a feed.
        val title = texts?.takeIf { evidence != null || snapshot.videoPlayer }?.let(::findTitle)
        val verdict = title?.let {
            app.contentClassifier.judge(it, settings.usefulWordList, settings.distractingWordList)
        }
        contentTimer.add(openApp, verdict, time)
        val swipes = tracker.recentSwipes(openApp, time)
        app.detectionLog.add(ScreenCheck(time, snapshot, kind, evidence, title, verdict, swipes))
        save(tracker.observe(openApp, kind, time, verdict))
        val rules = ruleWatcher.rulesFor(
            packageName = openApp,
            isShortVideo = evidence != null,
            ongoingShortVideo = tracker.ongoingShortVideoMillis,
            time = time,
            settings = settings,
        )
        policy.check(openApp, kind, verdict, time, settings, rules)?.let { cover(it) }
        return true
    }

    private suspend fun cover(interruption: Interruption) {
        shown = interruption
        unconfirmedChecks = 0
        val label = app.appCatalog.find(interruption.packageName)?.label ?: interruption.packageName
        withContext(Dispatchers.Main) {
            overlay.show(interruption, label, settings.emergencyMinutes) { choice ->
                scope.launch {
                    if (choice == Choice.Leave) performGlobalAction(GLOBAL_ACTION_HOME)
                    finishInterruption(interruption, choice)
                }
            }
        }
    }

    private fun screenIsOn() = getSystemService(PowerManager::class.java).isInteractive

    /**
     * Keeps the cover only while the interrupted app is certainly still in front. Leaving with the
     * phone's own Home or Back button removes it, and so does any doubt that lasts a few seconds:
     * a cover that stays by mistake would be far worse than one that disappears too early.
     */
    private suspend fun checkWhileCovered(interruption: Interruption, time: Long): Boolean {
        save(tracker.observe(packageName = null, kind = null, time))
        val frontApp = if (screenIsOn()) appInFront() else null
        when {
            frontApp == interruption.packageName -> unconfirmedChecks = 0
            frontApp != null || !screenIsOn() -> finishInterruption(interruption, Choice.Leave)
            ++unconfirmedChecks >= MAX_UNCONFIRMED_CHECKS -> removeCover()
        }
        return shown != null
    }

    /** The cover never has the focus, so the focused window belongs to the app below it. */
    private fun appInFront(): String? {
        forgetOldAnswers()
        return windows.find { it.isFocused && it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            ?.root?.packageName?.toString()
    }

    /** Android remembers earlier answers, and only clears them for events from the chosen apps. */
    private fun forgetOldAnswers() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) clearCache() else serviceInfo = serviceInfo
    }

    private suspend fun removeCover() {
        shown = null
        withContext(Dispatchers.Main) { overlay.hide() }
    }

    private suspend fun finishInterruption(interruption: Interruption, choice: Choice) {
        if (shown != interruption) return // Already finished, for example by tapping twice.
        removeCover()
        policy.answered(interruption.packageName, choice, System.currentTimeMillis())
        if (choice == Choice.Emergency) {
            app.settingsStore.update {
                it.copy(pausedUntil = System.currentTimeMillis() + it.emergencyMinutes * 60_000L)
            }
        }
        app.interruptionRepository.save(interruption, choice)
    }

    private suspend fun save(detection: Detection?) {
        if (detection != null) app.detectionRepository.save(detection)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        app.detectionLog.setRunning(false)
        // Saved in the app's own scope, because this service's scope ends here.
        tracker.finish()?.let { last -> app.scope.launch { app.detectionRepository.save(last) } }
        scope.cancel()
        overlay.hide()
        super.onDestroy()
    }

    private companion object {
        const val CHECK_INTERVAL = 2_000L
        const val MAX_UNCONFIRMED_CHECKS = 3
    }
}
