package com.smartfocus.ai.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smartfocus.ai.R
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.assistant.AnswerWriter
import com.smartfocus.ai.data.report.Period
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first

private const val WORK_NAME = "daily-review"
private const val CHANNEL = "review"
private const val NOTIFICATION = 2
private val REVIEW_TIME = LocalTime.of(20, 30)

/** The time from [now] until the next review. */
internal fun untilReview(now: ZonedDateTime): Duration {
    val today = now.with(REVIEW_TIME)
    return Duration.between(now, if (now < today) today else now.plusDays(1).with(REVIEW_TIME))
}

/** Shows a short review of your day each evening, if you turned it on. */
class DailyReviewWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as SmartFocusApplication
        if (!app.settingsStore.settings.first().dailyReview) return Result.success()

        app.usageRepository.sync()
        val report = app.reportRepository.report(Period.Today).first()
        if (report.current.hasUsage) {
            notify(app, CHANNEL, R.string.channel_review, NOTIFICATION, AnswerWriter(app).review(report))
        }
        // Planned day by day, so that it stays at the same time when the clocks change.
        enqueue(app, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }

    companion object {
        fun setEnabled(context: Context, enabled: Boolean) {
            if (enabled) {
                enqueue(context, ExistingWorkPolicy.REPLACE)
            } else {
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            }
        }

        private fun enqueue(context: Context, policy: ExistingWorkPolicy) {
            val request = OneTimeWorkRequestBuilder<DailyReviewWorker>()
                .setInitialDelay(untilReview(ZonedDateTime.now()))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
        }
    }
}
