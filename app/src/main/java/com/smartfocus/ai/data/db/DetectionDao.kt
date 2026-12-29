package com.smartfocus.ai.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import com.smartfocus.ai.classifier.Verdict
import com.smartfocus.ai.data.detection.DetectionKind
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** A finished distraction. There is deliberately no column for text from the screen. */
@Entity(tableName = "detections", indices = [Index("date")])
data class DetectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** The day on which it started. */
    val date: LocalDate,
    val packageName: String,
    val kind: DetectionKind,
    val startMillis: Long,
    val endMillis: Long,
    val swipes: Int,
    /** What the content seemed to be, or null when content was not judged. */
    val verdict: Verdict? = null,
)

/** How long content in one app was judged as learning or entertainment on one day. No titles. */
@Entity(tableName = "content_time", primaryKeys = ["date", "packageName"])
data class ContentTimeEntity(
    val date: LocalDate,
    val packageName: String,
    val learningMillis: Long,
    val entertainmentMillis: Long,
)

/** An app you allowed screen detection to look at. */
@Entity(tableName = "watched_apps")
data class WatchedAppEntity(@PrimaryKey val packageName: String)

/** A day on which screen detection was working. */
@Entity(tableName = "monitored_days")
data class MonitoredDayEntity(@PrimaryKey val date: LocalDate)

data class DetectionDayRow(val date: LocalDate, val count: Int, val shortVideoMillis: Long)

@Dao
interface DetectionDao {
    @Query("SELECT packageName FROM watched_apps")
    fun watchedApps(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun watch(app: WatchedAppEntity)

    @Query("DELETE FROM watched_apps WHERE packageName = :packageName")
    suspend fun unwatch(packageName: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMonitoredDay(day: MonitoredDayEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun startContentTime(empty: ContentTimeEntity)

    @Query(
        """
        UPDATE content_time SET learningMillis = learningMillis + :learning,
            entertainmentMillis = entertainmentMillis + :entertainment
        WHERE date = :date AND packageName = :packageName
        """,
    )
    suspend fun increaseContentTime(date: LocalDate, packageName: String, learning: Long, entertainment: Long)

    @Transaction
    suspend fun addContentTime(date: LocalDate, packageName: String, learning: Long, entertainment: Long) {
        startContentTime(ContentTimeEntity(date, packageName, 0, 0))
        increaseContentTime(date, packageName, learning, entertainment)
    }

    @Query("SELECT * FROM content_time WHERE date BETWEEN :first AND :last")
    fun contentTime(first: LocalDate, last: LocalDate): Flow<List<ContentTimeEntity>>

    /** Deletes what was found, but not your choice of apps. */
    @Transaction
    suspend fun deleteHistory() {
        deleteDetections()
        deleteContentTime()
        deleteMonitoredDays()
    }

    @Query("DELETE FROM detections")
    suspend fun deleteDetections()

    @Query("DELETE FROM content_time")
    suspend fun deleteContentTime()

    @Query("DELETE FROM monitored_days")
    suspend fun deleteMonitoredDays()

    @Insert
    suspend fun add(detection: DetectionEntity)

    /** Everything found in a period, except what was judged as learning. */
    @Query(
        """
        SELECT * FROM detections
        WHERE date BETWEEN :first AND :last AND (verdict IS NULL OR verdict != 'Learning')
        """,
    )
    fun between(first: LocalDate, last: LocalDate): Flow<List<DetectionEntity>>

    @Query("SELECT * FROM detections WHERE date = :date ORDER BY startMillis DESC")
    fun detections(date: LocalDate): Flow<List<DetectionEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(endMillis - startMillis), 0) FROM detections
        WHERE date = :date AND kind = 'ShortVideos'
        """,
    )
    suspend fun shortVideoMillis(date: LocalDate): Long

    /** One row for each day that was monitored, including days on which nothing was found. */
    @Query(
        """
        SELECT m.date AS date, COUNT(d.id) AS count,
            COALESCE(SUM(CASE WHEN d.kind = 'ShortVideos' THEN d.endMillis - d.startMillis END), 0)
                AS shortVideoMillis
        FROM monitored_days m LEFT JOIN detections d ON d.date = m.date
        WHERE m.date BETWEEN :first AND :last
        GROUP BY m.date
        """,
    )
    fun monitoredDays(first: LocalDate, last: LocalDate): Flow<List<DetectionDayRow>>
}
