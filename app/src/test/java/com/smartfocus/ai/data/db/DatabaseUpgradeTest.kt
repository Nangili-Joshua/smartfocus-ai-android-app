package com.smartfocus.ai.data.db

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Makes sure that updating the app keeps the history saved by the first version. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DatabaseUpgradeTest {
    @Test
    fun historyFromVersionOneIsKept() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val date = LocalDate.of(2026, 1, 5)
        createVersionOne(context.getDatabasePath("smartfocus.db")).use { old ->
            old.execSQL("INSERT INTO apps VALUES ('a', 'App', 'Research')")
            old.execSQL("INSERT INTO sessions VALUES (1, ${date.toEpochDay()}, 'a', 1000, 61000, 1)")
        }

        val database = SmartFocusDatabase.create(context)
        val usage = database.usageDao().appUsage(date).first().single()
        assertEquals("App", usage.label)
        assertEquals(60_000, usage.millis)
        assertEquals(emptyList<String>(), database.detectionDao().watchedApps().first())
        database.close()
    }

    /** Builds the old database from the description that Room saved in app/schemas. */
    private fun createVersionOne(file: File): SQLiteDatabase {
        file.parentFile!!.mkdirs()
        val schema = JSONObject(File("schemas/${SmartFocusDatabase::class.java.name}/1.json").readText())
            .getJSONObject("database")
        return SQLiteDatabase.openOrCreateDatabase(file, null).apply {
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) execSQL(setup.getString(i))
            version = 1
        }
    }
}
