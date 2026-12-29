package com.smartfocus.ai.data.blocking

import com.smartfocus.ai.blocking.Choice
import com.smartfocus.ai.blocking.Interruption
import com.smartfocus.ai.data.db.InterruptionDao
import com.smartfocus.ai.data.db.InterruptionEntity
import java.time.Clock
import java.time.LocalDate

/** Remembers how interruptions ended, for the dashboard and reports. */
class InterruptionRepository(
    private val dao: InterruptionDao,
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    suspend fun save(interruption: Interruption, choice: Choice) {
        val clock = clock()
        dao.add(
            InterruptionEntity(
                date = LocalDate.now(clock),
                time = clock.millis(),
                packageName = interruption.packageName,
                type = interruption.type,
                choice = choice,
            ),
        )
    }
}
