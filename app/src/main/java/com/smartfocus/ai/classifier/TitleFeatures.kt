package com.smartfocus.ai.classifier

/** The number of inputs of the model. */
const val TITLE_SLOTS = 8192

/**
 * Turns a title into the numbers that the model understands. It must do exactly the same as
 * training/features.py, which was used to train the model; TitleFeaturesTest compares the two.
 */
fun titleSlots(title: String): Set<Int> {
    val words = titleWords(title)
    val parts = mutableListOf<String>()
    words.mapTo(parts) { "w:$it" }
    words.zipWithNext { first, second -> parts += "p:$first $second" }
    words.forEach { word ->
        val letters = "<$word>".codePoints().toArray()
        for (start in 0 until maxOf(1, letters.size - 3)) {
            parts += "c:" + String(letters, start, minOf(4, letters.size - start))
        }
    }
    return parts.mapTo(mutableSetOf(), ::slot)
}

/** Lower-case words, without punctuation and emoji. */
fun titleWords(title: String): List<String> {
    val kept = StringBuilder()
    title.lowercase().codePoints().forEach { if (isPartOfWord(it)) kept.appendCodePoint(it) else kept.append(' ') }
    return kept.split(' ').filter { it.isNotEmpty() }
}

private fun isPartOfWord(codePoint: Int): Boolean = when (Character.getType(codePoint).toByte()) {
    Character.NON_SPACING_MARK, Character.ENCLOSING_MARK, Character.COMBINING_SPACING_MARK,
    Character.DECIMAL_DIGIT_NUMBER,
    -> true
    else -> Character.isLetter(codePoint)
}

/** The 32-bit FNV-1a hash of the text, reduced to a position in the model's input. */
private fun slot(text: String): Int {
    var hash = 0x811C9DC5.toInt()
    for (byte in text.toByteArray()) hash = (hash xor (byte.toInt() and 0xFF)) * 0x01000193
    return Integer.remainderUnsigned(hash, TITLE_SLOTS)
}
