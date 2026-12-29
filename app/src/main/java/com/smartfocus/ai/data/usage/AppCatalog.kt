package com.smartfocus.ai.data.usage

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

data class InstalledApp(val packageName: String, val label: String, val category: AppCategory)

fun interface AppCatalog {
    /** Details of an app whose use should be counted, or null when it should be left out. */
    fun find(packageName: String): InstalledApp?
}

/**
 * Leaves out SmartFocus itself, the home screen, and system parts that cannot be opened as apps,
 * so that they do not count as screen time.
 */
class AndroidAppCatalog(private val context: Context) : AppCatalog {
    private val packages: PackageManager = context.packageManager

    override fun find(packageName: String): InstalledApp? {
        if (packageName == context.packageName || packageName == homeApp()) return null
        if (packages.getLaunchIntentForPackage(packageName) == null) return null
        val info = try {
            packages.getApplicationInfo(packageName, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            return null
        }
        return InstalledApp(
            packageName = packageName,
            label = packages.getApplicationLabel(info).toString(),
            category = defaultCategory(packageName, info.category),
        )
    }

    private fun homeApp(): String? {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packages.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    }
}
