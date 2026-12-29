package com.smartfocus.ai.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.time.LocalDate

/** The app's private database. Other apps cannot read it, and it is not backed up. */
@Database(
    entities = [
        AppEntity::class,
        SessionEntity::class,
        DetectionEntity::class,
        WatchedAppEntity::class,
        MonitoredDayEntity::class,
        ContentTimeEntity::class,
        InterruptionEntity::class,
        FocusSessionEntity::class,
        ScheduleEntity::class,
        AppLimitEntity::class,
    ],
    version = 5,
    // Room adds the new tables and columns of each phase by itself and keeps your history.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
@TypeConverters(DateConverter::class)
abstract class SmartFocusDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao
    abstract fun detectionDao(): DetectionDao
    abstract fun interruptionDao(): InterruptionDao
    abstract fun focusDao(): FocusDao

    companion object {
        fun create(context: Context): SmartFocusDatabase =
            Room.databaseBuilder(context, SmartFocusDatabase::class.java, "smartfocus.db").build()
    }
}

/** Stores dates as day numbers, so that the database can compare and sort them. */
class DateConverter {
    @TypeConverter
    fun toNumber(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toDate(number: Long?): LocalDate? = number?.let(LocalDate::ofEpochDay)
}
