package com.smartfocus.ai.accessibility

import com.smartfocus.ai.classifier.Verdict

/** A longer gap between two checks means the phone was asleep or another app was open. */
private const val MAX_GAP = 5_000L

/** Saves this often, so that little is lost if Android stops the app. */
private const val SAVE_EVERY = 30_000L

/** Adds up how long you watched learning and entertainment. Unsure time is not counted as either. */
class ContentTimer(private val onSave: suspend (packageName: String, learning: Long, entertainment: Long) -> Unit) {
    private var packageName: String? = null
    private var learning = 0L
    private var entertainment = 0L
    private var lastTime = 0L

    suspend fun add(packageName: String, verdict: Verdict?, time: Long) {
        if (packageName != this.packageName) save()
        this.packageName = packageName
        val passed = (time - lastTime).takeIf { it in 0..MAX_GAP } ?: 0
        lastTime = time
        when (verdict) {
            Verdict.Learning -> learning += passed
            Verdict.Entertainment -> entertainment += passed
            else -> Unit
        }
        if (learning + entertainment >= SAVE_EVERY) save()
    }

    suspend fun save() {
        val app = packageName
        if (app != null && learning + entertainment > 0) onSave(app, learning, entertainment)
        learning = 0
        entertainment = 0
    }
}
