package com.smartfocus.ai.data.detection

import com.smartfocus.ai.data.db.DetectionDao
import com.smartfocus.ai.data.db.DetectionEntity
import com.smartfocus.ai.data.db.MonitoredDayEntity
import com.smartfocus.ai.data.db.WatchedAppEntity
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Stores what screen detection found, and which apps you allowed it to look at. */
class DetectionRepository(
    private val dao: DetectionDao,
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    fun watchedApps(): Flow<Set<String>> = dao.watchedApps().map { it.toSet() }

    suspend fun setWatched(packageName: String, watched: Boolean) {
        require(packageName in watchableApps)
        if (watched) dao.watch(WatchedAppEntity(packageName)) else dao.unwatch(packageName)
    }

    /** Remembers that detection was working today, so "0 found" can be told apart from "not measured". */
    suspend fun markMonitoredToday() = dao.addMonitoredDay(MonitoredDayEntity(LocalDate.now(clock())))

    suspend fun save(detection: Detection) = dao.add(
        DetectionEntity(
            date = Instant.ofEpochMilli(detection.start).atZone(clock().zone).toLocalDate(),
            packageName = detection.packageName,
            kind = detection.kind,
            startMillis = detection.start,
            endMillis = detection.end,
            swipes = detection.swipes,
            verdict = detection.verdict,
        ),
    )

    suspend fun addContentTime(packageName: String, learning: Long, entertainment: Long) =
        dao.addContentTime(LocalDate.now(clock()), packageName, learning, entertainment)

    suspend fun shortVideoMillisToday(): Long = dao.shortVideoMillis(LocalDate.now(clock()))

    /** What was found on one day, latest first. */
    fun detections(date: LocalDate): Flow<List<Detection>> = dao.detections(date).map { rows ->
        rows.map { Detection(it.packageName, it.kind, it.startMillis, it.endMillis, it.swipes, it.verdict) }
    }
}
