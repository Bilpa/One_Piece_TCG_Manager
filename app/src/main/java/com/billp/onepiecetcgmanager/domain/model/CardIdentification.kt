package com.billp.onepiecetcgmanager.domain.model

/** Text read from a photo of a card, one entry per recognized line, roughly top to bottom. */
data class RecognizedText(val lines: List<String>) {

    /**
     * True when the text contains enough kana to come from a Japanese card. Kanji do not count, since
     * English cards print one in their attribute icon, and neither do a few stray kana, which text
     * recognition can see in symbols and artwork.
     */
    val hasJapaneseScript: Boolean
        get() = lines.sumOf { line -> line.count(::isKana) } >= MIN_KANA

    /** Excludes the long vowel mark and the middle dot, which dashes and dots are misread as. */
    private fun isKana(char: Char): Boolean = when (Character.UnicodeScript.of(char.code)) {
        Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA -> true
        else -> false
    }

    private companion object {
        const val MIN_KANA = 3
    }
}

/** How the candidates of a [CardIdentification] were found. */
enum class MatchMethod {
    /** By a card number read from the card. */
    CARD_NUMBER,

    /** By a card name read from the card, as no card number was found. */
    NAME,

    /** Nothing matched. */
    NONE,
}

/**
 * Catalog cards that may be the photographed card. Text recognition is uncertain, so this is a
 * suggestion for the user to confirm or correct, never a confirmed identity.
 *
 * @property candidates Possible cards, most likely first; empty when nothing matched.
 * @property extractedCardNumber The card number the candidates were found by, if any.
 * @property extractedName The text the candidates were found by when searching by name.
 */
data class CardIdentification(
    val candidates: List<Card>,
    val extractedCardNumber: String?,
    val extractedName: String?,
    val matchMethod: MatchMethod,
)
