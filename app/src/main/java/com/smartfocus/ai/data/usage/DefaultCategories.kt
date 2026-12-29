package com.smartfocus.ai.data.usage

import android.content.pm.ApplicationInfo

/**
 * A first guess at an app's category, which you can change in App Monitoring.
 *
 * An app's name cannot tell learning from entertainment. YouTube, browsers and other apps with
 * mixed content are therefore left uncategorised, and judged by their content when you allow it.
 */
fun defaultCategory(packageName: String, androidCategory: Int): AppCategory =
    knownApps[packageName] ?: when (androidCategory) {
        ApplicationInfo.CATEGORY_GAME -> AppCategory.Entertainment
        ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SocialMedia
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.Productivity
        else -> AppCategory.Uncategorised
    }

private val knownApps: Map<String, AppCategory> = buildMap {
    fun put(category: AppCategory, vararg packages: String) = packages.forEach { put(it, category) }

    put(
        AppCategory.Educational,
        "org.khanacademy.android",
        "org.coursera.android",
        "org.edx.mobile",
        "com.udemy.android",
        "com.duolingo",
        "com.ichi2.anki",
        "com.google.android.apps.classroom",
        "com.sololearn",
    )
    put(
        AppCategory.Research,
        "com.mendeley",
        "org.zotero.android",
        "com.adobe.reader",
        "com.amazon.kindle",
        "org.wikipedia",
    )
    put(
        AppCategory.Productivity,
        "com.google.android.apps.docs",
        "com.google.android.apps.docs.editors.docs",
        "com.google.android.apps.docs.editors.sheets",
        "com.google.android.apps.docs.editors.slides",
        "com.google.android.calendar",
        "com.google.android.keep",
        "com.google.android.apps.tasks",
        "com.microsoft.office.word",
        "com.microsoft.office.excel",
        "com.microsoft.office.powerpoint",
        "com.microsoft.office.officehubrow",
        "com.microsoft.office.onenote",
        "com.microsoft.todos",
        "notion.id",
        "com.todoist",
        "com.github.android",
    )
    put(
        AppCategory.Communication,
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.thoughtcrime.securesms",
        "com.facebook.orca",
        "com.google.android.gm",
        "com.google.android.apps.messaging",
        "com.google.android.dialer",
        "com.google.android.apps.tachyon",
        "com.google.android.apps.meetings",
        "com.samsung.android.dialer",
        "com.samsung.android.messaging",
        "com.microsoft.office.outlook",
        "com.microsoft.teams",
        "com.Slack",
        "us.zoom.videomeetings",
    )
    put(
        AppCategory.SocialMedia,
        "com.instagram.android",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.twitter.android",
        "com.instagram.barcelona",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.pinterest",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "in.mohalla.sharechat",
        "in.mohalla.video",
    )
    put(
        AppCategory.Entertainment,
        "com.netflix.mediaclient",
        "com.amazon.avod.thirdpartyclient",
        "in.startv.hotstar",
        "com.disney.disneyplus",
        "com.spotify.music",
        "com.google.android.apps.youtube.music",
        "tv.twitch.android.app",
    )
    put(
        AppCategory.Uncategorised,
        "com.google.android.youtube",
        "com.linkedin.android",
    )
}
