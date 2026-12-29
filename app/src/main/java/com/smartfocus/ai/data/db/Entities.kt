package com.smartfocus.ai.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.smartfocus.ai.data.usage.AppCategory
import java.time.LocalDate

/** An app that has been used at least once, with the category you or SmartFocus gave it. */
@Entity(tableName = "apps")
data class AppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val category: AppCategory,
)

/** One opening and closing of an app. Sessions that cross midnight are stored as two rows. */
@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = AppEntity::class,
            parentColumns = ["packageName"],
            childColumns = ["packageName"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("date"), Index("packageName")],
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val packageName: String,
    val startMillis: Long,
    val endMillis: Long,
    val isOpening: Boolean,
)
