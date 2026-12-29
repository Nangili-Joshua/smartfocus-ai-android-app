package com.smartfocus.ai.data.focus

import com.smartfocus.ai.data.db.AppLimitEntity
import com.smartfocus.ai.data.db.FocusDao
import com.smartfocus.ai.data.db.FocusSessionEntity
import com.smartfocus.ai.data.db.ScheduleEntity
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val FocusSessionEntity.plan: FocusPlan get() = FocusPlan(start, focusMinutes, breakMinutes, rounds)

/** Your focus sessions, weekly focus times and daily limits. */
class FocusRepository(
    private val dao: FocusDao,
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    /** The session that was started last, unless you ended it. It can be over: ask the plan. */
    fun currentPlan(): Flow<FocusPlan?> = dao.latestSession().map { it?.takeIf { it.endedAt == null }?.plan }

    suspend fun start(focusMinutes: Int, breakMinutes: Int, rounds: Int): FocusPlan {
        endNow()
        val clock = clock()
        val session = FocusSessionEntity(
            date = LocalDate.now(clock),
            start = clock.millis(),
            focusMinutes = focusMinutes,
            breakMinutes = breakMinutes,
            rounds = rounds,
        )
        dao.addSession(session)
        return session.plan
    }

    suspend fun endNow() {
        val latest = dao.latestSession().first() ?: return
        val now = clock().millis()
        if (latest.endedAt == null && now < latest.plan.end) dao.endSession(latest.id, now)
    }

    fun schedules(): Flow<List<Schedule>> = dao.schedules().map { rows ->
        rows.map { row ->
            val days = DayOfWeek.entries.filter { row.days and (1 shl it.ordinal) != 0 }.toSet()
            Schedule(row.id, days, row.startMinute, row.endMinute, row.enabled)
        }
    }

    /** An id of 0 adds a new one. */
    suspend fun saveSchedule(schedule: Schedule) = dao.saveSchedule(
        ScheduleEntity(
            id = schedule.id,
            days = schedule.days.sumOf { 1 shl it.ordinal },
            startMinute = schedule.startMinute,
            endMinute = schedule.endMinute,
            enabled = schedule.enabled,
        ),
    )

    suspend fun deleteSchedule(id: Long) = dao.deleteSchedule(id)

    /** Minutes per day, by app. */
    fun limits(): Flow<Map<String, Int>> = dao.limits().map { rows -> rows.associate { it.packageName to it.minutes } }

    /** Null removes the limit. */
    suspend fun setLimit(packageName: String, minutes: Int?) =
        if (minutes == null) dao.removeLimit(packageName) else dao.setLimit(AppLimitEntity(packageName, minutes))
}
