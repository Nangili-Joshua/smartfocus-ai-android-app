package com.smartfocus.ai.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smartfocus.ai.MainActivity
import com.smartfocus.ai.R
import com.smartfocus.ai.SmartFocusApplication
import com.smartfocus.ai.data.focus.FocusPlan
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

private const val WORK_NAME = "focus-phase-end"
private const val FOCUS_CHANNEL = "focus"
private const val FOCUS_NOTIFICATION = 1

/** Tells you when a focus round or break ends. Android may deliver it a little late. */
class FocusEndWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as SmartFocusApplication
        val plan = app.focusRepository.currentPlan().first() ?: return Result.success()
        val phase = plan.phaseAt(System.currentTimeMillis())
        val text = when {
            phase == null -> R.string.focus_done
            phase.isBreak -> R.string.focus_break_started
            else -> R.string.focus_round_started
        }
        notify(app, FOCUS_CHANNEL, R.string.channel_focus, FOCUS_NOTIFICATION, app.getString(text))
        if (phase != null) FocusNotifier.scheduleNext(app, plan)
        return Result.success()
    }
}

object FocusNotifier {
    fun scheduleNext(context: Context, plan: FocusPlan) {
        val now = System.currentTimeMillis()
        val phase = plan.phaseAt(now) ?: return
        val request = OneTimeWorkRequestBuilder<FocusEndWorker>()
            .setInitialDelay(phase.endsAt - now + 500, TimeUnit.MILLISECONDS)
            .build()
        // Called from the worker itself too, so the new request must not cancel the running one.
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}

/** Shows a notification that opens the app, if you allowed notifications. */
internal fun notify(context: Context, channel: String, channelName: Int, id: Int, text: String) {
    val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    if (!allowed) return

    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(channel, context.getString(channelName), NotificationManager.IMPORTANCE_DEFAULT),
    )
    val open = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_nav_focus)
        .setContentTitle(context.getString(R.string.app_name))
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    manager.notify(id, notification)
}
