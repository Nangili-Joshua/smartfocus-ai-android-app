package com.smartfocus.ai.data.report

import com.smartfocus.ai.data.db.DetectionDao
import com.smartfocus.ai.data.db.UsageDao
import com.smartfocus.ai.data.usage.UsageKind
import com.smartfocus.ai.data.usage.UsageRepository
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Enough for the last month and the month before it. */
private const val HISTORY_DAYS = 60

/** Puts together reports from the history on this phone. */
class ReportRepository(
    private val usageRepository: UsageRepository,
    private val usageDao: UsageDao,
    private val detectionDao: DetectionDao,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    fun report(period: Period): Flow<Report> {
        val last = usageRepository.today().minusDays(period.daysAgo.toLong())
        val first = last.minusDays(period.days - 1L)
        return combine(
            usageRepository.lastDays(HISTORY_DAYS),
            usageDao.appTotals(first, last),
            usageDao.appSessions(first, last),
            detectionDao.between(first, last),
        ) { history, apps, sessions, detections ->
            val untilLast = history.dropLast(period.daysAgo)
            val previous = Summary(untilLast.dropLast(period.days).takeLast(period.days))
            // Short videos in apps that count as unproductive are already part of the app's own time.
            val unproductive = sessions.filter { it.category.kind == UsageKind.Unproductive }
            val unproductiveApps = unproductive.map { it.packageName }.toSet()
            val otherDistractions = detections.filter { it.packageName !in unproductiveApps }
            Report(
                period = period,
                current = Summary(untilLast.takeLast(period.days)),
                // Today is not over, so comparing it with a whole day would not be fair.
                previous = previous.takeIf { it.hasUsage && period != Period.Today },
                apps = apps.map { AppTotal(it.label, it.category, it.millis.milliseconds, it.opens) },
                peakHour = peakHourOf(
                    unproductive.map { it.startMillis..it.endMillis } +
                        otherDistractions.map { it.startMillis..it.endMillis },
                    zone(),
                ),
                streak = streakOf(history),
            )
        }
    }
}
