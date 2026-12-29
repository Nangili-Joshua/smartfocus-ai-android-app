package com.smartfocus.ai.data.detection

/**
 * The only apps that screen detection can be turned on for. Banking, messaging and other private
 * apps are left out on purpose, so they cannot be chosen by mistake.
 */
val watchableApps: List<String> = listOf(
    "com.google.android.youtube",
    "com.instagram.android",
    "com.facebook.katana",
    "com.facebook.lite",
    "com.snapchat.android",
    "com.zhiliaoapp.musically", // TikTok
    "com.ss.android.ugc.trill", // TikTok in some countries
    "in.mohalla.video", // Moj
    "in.mohalla.sharechat",
    "com.twitter.android",
    "com.instagram.barcelona", // Threads
    "com.reddit.frontpage",
    "com.pinterest",
)
