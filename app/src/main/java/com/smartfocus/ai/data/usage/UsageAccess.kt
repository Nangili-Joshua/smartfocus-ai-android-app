package com.smartfocus.ai.data.usage

import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings

/** Checks and opens the Usage Access setting, which only you can turn on. */
class UsageAccess(private val context: Context) {

    fun isGranted(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION") // Its replacement needs Android 10 and does the same check.
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    companion object {
        fun openSettings(context: Context) {
            try {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (_: ActivityNotFoundException) {
                // A few phones hide the direct page, so open the main settings instead.
                context.startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }
    }
}
