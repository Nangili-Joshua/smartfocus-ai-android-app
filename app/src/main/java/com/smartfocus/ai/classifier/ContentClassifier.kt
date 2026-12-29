package com.smartfocus.ai.classifier

/** What a video or post seems to be about. */
enum class Verdict { Learning, Entertainment, Unsure }

/** At or below this the model may say "entertainment". Strict, because it can lead to blocking. */
private const val ENTERTAINMENT_LIMIT = 0.2f

/** At or above this it may say "learning". */
private const val LEARNING_LIMIT = 0.7f

/**
 * Judges a title. Your own words always win over the model. When the model is not confident, the
 * answer is [Verdict.Unsure], and the app asks you or stays quiet instead of guessing.
 */
class ContentClassifier(private val model: TitleModel) {

    fun judge(title: String, usefulWords: List<String>, distractingWords: List<String>): Verdict {
        val words = titleWords(title)
        // A useful word wins when both kinds appear, because interrupting study is the worse mistake.
        if (usefulWords.any { words.containsPhrase(it) }) return Verdict.Learning
        if (distractingWords.any { words.containsPhrase(it) }) return Verdict.Entertainment
        if (words.size < 2 || !isMostlyLatin(title)) return Verdict.Unsure

        val score = try {
            model.score(title)
        } catch (_: RuntimeException) {
            return Verdict.Unsure
        } catch (_: LinkageError) {
            return Verdict.Unsure // This phone's processor is not supported by LiteRT.
        }
        return when {
            score >= LEARNING_LIMIT -> Verdict.Learning
            score <= ENTERTAINMENT_LIMIT -> Verdict.Entertainment
            else -> Verdict.Unsure
        }
    }

    private fun List<String>.containsPhrase(phrase: String): Boolean {
        val wanted = titleWords(phrase)
        return wanted.isNotEmpty() && windowed(wanted.size).any { it == wanted }
    }

    /** The model learned from titles in Latin letters, so it must not guess about other scripts. */
    private fun isMostlyLatin(title: String): Boolean {
        val letters = title.filter(Char::isLetter)
        return letters.count { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.LATIN } * 2 > letters.length
    }
}
