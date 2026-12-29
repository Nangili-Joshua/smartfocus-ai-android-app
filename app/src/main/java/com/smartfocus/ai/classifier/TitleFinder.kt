package com.smartfocus.ai.classifier

/** Texts on buttons and counters, which are not titles. */
private val notTitles = listOf(
    Regex("^(subscribe|subscribed|follow|following|share|save|remix|comments?|add a comment|search|home|shorts|reels?|like|dislike|more|live|sponsored|suggested for you|original audio)\\b.{0,12}$"),
    Regex("^(like|dislike|share|save|remix|view|see|open|close|go to|double tap|tap|play|pause|mute|unmute|minimi[sz]e|more options|navigate|expand|collapse|add) .*(video|reel|comment|menu|channel|sound|audio|player|profile|description|options|caption).*"),
    Regex("^[@#]?[\\w.]+$"),
    Regex("^[\\d.,]+\\s?[kmb]?\\s?(views?|likes?|comments?|subscribers?|followers?|shares?)?\\b.{0,25}$"),
    Regex("^(video player|video progress|action menu|profile picture of).*"),
)

private const val MAX_LENGTH = 200

/**
 * Picks the text that is most likely the title or caption of what you are watching. [texts] are in
 * the order in which they appear. Returns null when nothing looks like a title.
 */
fun findTitle(texts: List<String>): String? = texts
    .map { it.trim().take(MAX_LENGTH) }
    .filter { text -> titleWords(text).size >= 2 && notTitles.none { it.matches(text.lowercase()) } }
    .take(5)
    // Captions are normally longer than names and labels.
    .maxByOrNull { titleWords(it).size.coerceAtMost(12) }
