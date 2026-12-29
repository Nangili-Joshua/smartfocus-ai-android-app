package com.smartfocus.ai.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import com.smartfocus.ai.blocking.Choice
import com.smartfocus.ai.blocking.InterruptionType
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** One time that SmartFocus interrupted you, and what you did. */
@Entity(tableName = "interruptions", indices = [Index("date")])
data class InterruptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val time: Long,
    val packageName: String,
    val type: InterruptionType,
    val choice: Choice,
)

data class InterruptionDayRow(val date: LocalDate, val shown: Int, val left: Int)

@Dao
interface InterruptionDao {
    @Insert
    suspend fun add(interruption: InterruptionEntity)

    @Query("DELETE FROM interruptions")
    suspend fun deleteAll()

    @Query(
        """
        SELECT date, COUNT(*) AS shown, SUM(choice = 'Leave') AS "left" FROM interruptions
        WHERE date BETWEEN :first AND :last GROUP BY date
        """,
    )
    fun perDay(first: LocalDate, last: LocalDate): Flow<List<InterruptionDayRow>>
}
