package com.smartfocus.ai.data.usage

import com.smartfocus.ai.data.db.AppEntity
import com.smartfocus.ai.data.db.AppTimeRow
import com.smartfocus.ai.data.db.ContentTimeEntity
import com.smartfocus.ai.data.db.DetectionDao
import com.smartfocus.ai.data.db.FocusDao
import com.smartfocus.ai.data.db.InterruptionDao
import com.smartfocus.ai.data.db.SessionEntity
import com.smartfocus.ai.data.db.UsageDao
import com.smartfocus.ai.data.focus.plan
import java.time.Clock
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One app's use on one day. */
data class AppUsage(
    val packageName: String,
    val label: String,
    val category: AppCategory,
    val time: Duration,
    val opens: Int,
)

/** One opening and closing of an app, ready to show in a list. */
data class AppSession(val packageName: String, val label: String, val start: Long, val end: Long)

/** The number of days shown on screen, and the most that is copied from Android the first time. */
const val VISIBLE_DAYS = 7L

/** Start reading this much earlier, to notice an app that was already open at midnight. */
private val LOOK_BACK = 6.hours

/**
 * Adds up time per category. Where content was judged, that part of an app's time counts as learning
 * or entertainment, whatever the app's own category is. The rest keeps the app's category.
 */
private fun List<AppTimeRow>.timeByCategory(
    judgedPart: (AppTimeRow) -> ContentTimeEntity?,
): Map<AppCategory, Duration> {
    val total = mutableMapOf<AppCategory, Duration>()
    fun add(category: AppCategory, millis: Long) {
        if (millis > 0) total[category] = (total[category] ?: Duration.ZERO) + millis.milliseconds
    }
    forEach { app ->
        val judged = judgedPart(app)
        val learning = (judged?.learningMillis ?: 0).coerceAtMost(app.millis)
        val entertainment = (judged?.entertainmentMillis ?: 0).coerceAtMost(app.millis - learning)
        add(AppCategory.Educational, learning)
        add(AppCategory.Entertainment, entertainment)
        add(app.category, app.millis - learning - entertainment)
    }
    return total
}

/** Copies usage from Android into the app's own database, and gives it to the screens. */
class UsageRepository(
    private val dao: UsageDao,
    private val detectionDao: DetectionDao,
    private val interruptionDao: InterruptionDao,
    private val focusDao: FocusDao,
    private val eventSource: UsageEventSource,
    private val catalog: AppCatalog,
    private val hasAccess: () -> Boolean,
    /** Android's records from before this time are ignored, because you deleted that history. */
    private val historyStart: suspend () -> Long = { 0 },
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    private val syncLock = Mutex()

    fun today(): LocalDate = LocalDate.now(clock())

    fun lastSevenDays(): Flow<List<DayUsage>> = lastDays(VISIBLE_DAYS.toInt())

    /** The last days, oldest first, ending today. Days without phone use are included. */
    fun lastDays(count: Int): Flow<List<DayUsage>> {
        val today = today()
        val first = today.minusDays(count - 1L)
        return combine(
            dao.appTime(first, today),
            detectionDao.contentTime(first, today),
            detectionDao.monitoredDays(first, today),
            interruptionDao.perDay(first, today),
            focusDao.sessions(first, today),
        ) { rows, content, monitoredDays, interruptions, focusSessions ->
            val now = clock().millis()
            val focused = focusSessions.groupBy { it.date }
            val interruptedDays = interruptions.associateBy { it.date }
            val judged = content.associateBy { it.date to it.packageName }
            val byDate = rows.groupBy { it.date }
            val detections = monitoredDays.associateBy { it.date }
            (0L until count).map { offset ->
                val date = first.plusDays(offset)
                DayUsage(
                    date = date,
                    timeByCategory = byDate[date].orEmpty().timeByCategory { judged[date to it.packageName] },
                    distractionsDetected = detections[date]?.count,
                    shortVideoTime = detections[date]?.shortVideoMillis?.milliseconds,
                    focusTime = focused[date]?.sumOf { it.plan.focusedUntil(it.endedAt ?: now) }?.milliseconds,
                    distractionsInterrupted = interruptedDays[date]?.left,
                    interruptionsShown = interruptedDays[date]?.shown ?: 0,
                )
            }
        }
    }

    fun appUsage(date: LocalDate): Flow<List<AppUsage>> = dao.appUsage(date).map { rows ->
        rows.map { AppUsage(it.packageName, it.label, it.category, it.millis.milliseconds, it.opens) }
    }

    /** Openings and closings on one day, latest first. */
    fun sessions(date: LocalDate): Flow<List<AppSession>> = dao.sessions(date).map { rows ->
        rows.map { AppSession(it.packageName, it.label, it.startMillis, it.endMillis) }
    }

    /** Time spent in one app today, up to the last [sync]. */
    suspend fun timeToday(packageName: String): Duration =
        dao.appTimeOn(today(), packageName).milliseconds

    /** The names of all apps that were ever used. */
    suspend fun appNames(): List<String> = dao.appNames()

    suspend fun setCategory(packageName: String, category: AppCategory) = dao.setCategory(packageName, category)

    /**
     * Brings the database up to date. Only the latest stored day and newer days are rewritten,
     * because Android may already have forgotten older events that the database still has.
     */
    suspend fun sync() = syncLock.withLock {
        withContext(Dispatchers.IO) {
            if (!hasAccess()) return@withContext

            val clock = clock()
            val now = clock.millis()
            val today = LocalDate.now(clock)
            val oldest = today.minusDays(VISIBLE_DAYS - 1)
            val first = (dao.latestDate() ?: oldest).coerceIn(oldest, today)
            val from = maxOf(first.startMillis(clock.zone) - LOOK_BACK.inWholeMilliseconds, historyStart())

            val events = eventSource.events(from, now)
            if (events.isEmpty()) return@withContext

            val known = dao.knownPackages().toSet()
            val sessions = sessionsFrom(events, now)
            val newApps = sessions.map { it.packageName }.distinct()
                .filter { it !in known }
                .mapNotNull(catalog::find)
            val counted = known + newApps.map { it.packageName }

            dao.replaceFrom(
                first = first,
                newApps = newApps.map { AppEntity(it.packageName, it.label, it.category) },
                sessions = sessions
                    .filter { it.packageName in counted }
                    .flatMap { it.splitByDay(clock.zone) }
                    .filter { it.date >= first }
                    .map { SessionEntity(0, it.date, it.packageName, it.start, it.end, it.isOpening) },
            )
        }
    }
}
