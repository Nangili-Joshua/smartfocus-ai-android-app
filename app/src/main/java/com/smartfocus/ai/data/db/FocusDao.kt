package com.smartfocus.ai.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "focus_sessions", indices = [Index("date")])
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val start: Long,
    val focusMinutes: Int,
    val breakMinutes: Int,
    val rounds: Int,
    /** When you ended it early, or null. */
    val endedAt: Long? = null,
)

/** [days] has one bit per weekday, starting with Monday. */
@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val days: Int,
    val startMinute: Int,
    val endMinute: Int,
    val enabled: Boolean,
)

/** The most time you allow yourself in one app per day. */
@Entity(tableName = "app_limits")
data class AppLimitEntity(@PrimaryKey val packageName: String, val minutes: Int)

@Dao
interface FocusDao {
    @Insert
    suspend fun addSession(session: FocusSessionEntity)

    @Query("SELECT * FROM focus_sessions ORDER BY start DESC LIMIT 1")
    fun latestSession(): Flow<FocusSessionEntity?>

    @Query("UPDATE focus_sessions SET endedAt = :time WHERE id = :id")
    suspend fun endSession(id: Long, time: Long)

    @Query("SELECT * FROM focus_sessions WHERE date BETWEEN :first AND :last")
    fun sessions(first: LocalDate, last: LocalDate): Flow<List<FocusSessionEntity>>

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteSessions()

    @Query("SELECT * FROM schedules ORDER BY startMinute")
    fun schedules(): Flow<List<ScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSchedule(schedule: ScheduleEntity)

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun deleteSchedule(id: Long)

    @Query("SELECT * FROM app_limits")
    fun limits(): Flow<List<AppLimitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setLimit(limit: AppLimitEntity)

    @Query("DELETE FROM app_limits WHERE packageName = :packageName")
    suspend fun removeLimit(packageName: String)
}
