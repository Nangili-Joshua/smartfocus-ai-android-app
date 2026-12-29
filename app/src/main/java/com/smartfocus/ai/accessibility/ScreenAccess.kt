package com.smartfocus.ai.accessibility

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/** Checks and opens the Accessibility setting, which only you can turn on. */
class ScreenAccess(private val context: Context) {

    fun isGranted(): Boolean =
        context.getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo?.serviceInfo?.packageName == context.packageName }

    companion object {
        fun openSettings(context: Context) =
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

        /** The page with "Allow restricted settings" and the battery setting. */
        fun openAppInfo(context: Context) = context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }
}
