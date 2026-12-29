package com.smartfocus.ai.data

import com.smartfocus.ai.data.db.SmartFocusDatabase
import com.smartfocus.ai.data.settings.AppSettings
import com.smartfocus.ai.data.settings.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Deletes your data from the phone. */
class DataEraser(private val database: SmartFocusDatabase, private val settingsStore: SettingsStore) {

    /** Your choices of apps, categories and settings are kept unless [settingsToo] is true. */
    suspend fun erase(settingsToo: Boolean) = withContext(Dispatchers.IO) {
        // Android remembers recent app use itself. Without this it would be copied again.
        val now = System.currentTimeMillis()
        settingsStore.update { (if (settingsToo) AppSettings() else it).copy(historyStart = now) }
        if (settingsToo) {
            database.clearAllTables()
        } else {
            database.usageDao().deleteSessions()
            database.detectionDao().deleteHistory()
            database.interruptionDao().deleteAll()
            database.focusDao().deleteSessions()
        }
    }
}
