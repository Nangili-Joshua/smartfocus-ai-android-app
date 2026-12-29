package com.smartfocus.ai.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** What happens when content is clearly distracting. */
enum class DistractionResponse { Nothing, Warn, Block }

/** What happens when the app cannot tell whether content is distracting. */
enum class UnsureResponse { Nothing, Ask, Distracting }

/** Your choices. Everything that reads more of the screen is off until you turn it on. */
data class AppSettings(
    /** Allows reading the title of the video you are watching, to tell learning from entertainment. */
    val judgeContent: Boolean = false,
    /** Words you typed, separated by commas. */
    val usefulWords: String = "",
    val distractingWords: String = "",
    val distractionResponse: DistractionResponse = DistractionResponse.Warn,
    val unsureResponse: UnsureResponse = UnsureResponse.Ask,
    /** How long a distraction may last before you are interrupted. */
    val graceSeconds: Int = 20,
    val emergencyMinutes: Int = 10,
    /** Nothing interrupts you before this time, in milliseconds. Set by the emergency button. */
    val pausedUntil: Long = 0,
    /** Android's own records from before this time are ignored, so deleted history stays deleted. */
    val historyStart: Long = 0,
    /** During focus time: true blocks the chosen apps completely, false only distracting content. */
    val focusBlocksWholeApps: Boolean = true,
    /** The most short-video time per day in all apps together, or null for no limit. */
    val shortVideoLimitMinutes: Int? = null,
    /** Shows a review of your day in a notification each evening. */
    val dailyReview: Boolean = false,
) {
    /** True when every distraction is blocked at once, except what was judged as learning. */
    val isStrict: Boolean
        get() = distractionResponse == DistractionResponse.Block &&
            unsureResponse == UnsureResponse.Distracting && graceSeconds == 0

    fun strict() = copy(
        distractionResponse = DistractionResponse.Block,
        unsureResponse = UnsureResponse.Distracting,
        graceSeconds = 0,
        pausedUntil = 0,
    )

    fun gentle() = AppSettings().let {
        copy(
            distractionResponse = it.distractionResponse,
            unsureResponse = it.unsureResponse,
            graceSeconds = it.graceSeconds,
        )
    }

    val usefulWordList: List<String> get() = usefulWords.toWordList()
    val distractingWordList: List<String> get() = distractingWords.toWordList()

    private fun String.toWordList() = split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }
}

private val Context.dataStore by preferencesDataStore("settings")

/** Saves your choices in the app's private storage. */
class SettingsStore(private val context: Context) {
    val settings: Flow<AppSettings> = context.dataStore.data.map(::read).distinctUntilChanged()

    /** Reading and writing happen in one step, so two quick changes cannot undo each other. */
    suspend fun update(change: (AppSettings) -> AppSettings) {
        context.dataStore.edit { saved ->
            val new = change(read(saved))
            saved[JUDGE_CONTENT] = new.judgeContent
            saved[USEFUL_WORDS] = new.usefulWords
            saved[DISTRACTING_WORDS] = new.distractingWords
            saved[DISTRACTION_RESPONSE] = new.distractionResponse.name
            saved[UNSURE_RESPONSE] = new.unsureResponse.name
            saved[GRACE_SECONDS] = new.graceSeconds
            saved[EMERGENCY_MINUTES] = new.emergencyMinutes
            saved[PAUSED_UNTIL] = new.pausedUntil
            saved[HISTORY_START] = new.historyStart
            saved[FOCUS_BLOCKS_WHOLE_APPS] = new.focusBlocksWholeApps
            saved[DAILY_REVIEW] = new.dailyReview
            val limit = new.shortVideoLimitMinutes
            if (limit == null) saved.remove(SHORT_VIDEO_LIMIT) else saved[SHORT_VIDEO_LIMIT] = limit
        }
    }

    private fun read(saved: Preferences): AppSettings {
        val default = AppSettings()
        return AppSettings(
            judgeContent = saved[JUDGE_CONTENT] ?: default.judgeContent,
            usefulWords = saved[USEFUL_WORDS] ?: default.usefulWords,
            distractingWords = saved[DISTRACTING_WORDS] ?: default.distractingWords,
            distractionResponse = enumFrom(saved[DISTRACTION_RESPONSE], default.distractionResponse),
            unsureResponse = enumFrom(saved[UNSURE_RESPONSE], default.unsureResponse),
            graceSeconds = saved[GRACE_SECONDS] ?: default.graceSeconds,
            emergencyMinutes = saved[EMERGENCY_MINUTES] ?: default.emergencyMinutes,
            pausedUntil = saved[PAUSED_UNTIL] ?: default.pausedUntil,
            historyStart = saved[HISTORY_START] ?: default.historyStart,
            focusBlocksWholeApps = saved[FOCUS_BLOCKS_WHOLE_APPS] ?: default.focusBlocksWholeApps,
            shortVideoLimitMinutes = saved[SHORT_VIDEO_LIMIT],
            dailyReview = saved[DAILY_REVIEW] ?: default.dailyReview,
        )
    }

    private inline fun <reified T : Enum<T>> enumFrom(name: String?, default: T): T =
        enumValues<T>().find { it.name == name } ?: default

    private companion object {
        val JUDGE_CONTENT = booleanPreferencesKey("judge_content")
        val USEFUL_WORDS = stringPreferencesKey("useful_words")
        val DISTRACTING_WORDS = stringPreferencesKey("distracting_words")
        val DISTRACTION_RESPONSE = stringPreferencesKey("distraction_response")
        val UNSURE_RESPONSE = stringPreferencesKey("unsure_response")
        val GRACE_SECONDS = intPreferencesKey("grace_seconds")
        val EMERGENCY_MINUTES = intPreferencesKey("emergency_minutes")
        val PAUSED_UNTIL = longPreferencesKey("paused_until")
        val HISTORY_START = longPreferencesKey("history_start")
        val FOCUS_BLOCKS_WHOLE_APPS = booleanPreferencesKey("focus_blocks_whole_apps")
        val SHORT_VIDEO_LIMIT = intPreferencesKey("short_video_limit")
        val DAILY_REVIEW = booleanPreferencesKey("daily_review")
    }
}
