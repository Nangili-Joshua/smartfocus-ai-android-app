package com.smartfocus.ai.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smartfocus.ai.SmartFocusApplication
import java.util.concurrent.TimeUnit

/** Saves usage in the background, so no history is lost if you do not open the app for days. */
class UsageSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        (applicationContext as SmartFocusApplication).usageRepository.sync()
        return Result.success()
    }

    companion object {
        /** Safe to call every time the app starts: an existing schedule is kept. */
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "usage-sync",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<UsageSyncWorker>(6, TimeUnit.HOURS).build(),
            )
        }
    }
}
