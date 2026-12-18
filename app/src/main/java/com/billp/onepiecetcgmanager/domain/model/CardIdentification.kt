package com.billp.onepiecetcgmanager.domain.model

/** Text read from a photo of a card, one entry per recognized line, roughly top to bottom. */
data class RecognizedText(val lines: List<String>) {

    /** True when any line contains Japanese kana or kanji. */
    val hasJapaneseScript: Boolean
        get() = lines.any { line -> line.any(::isJapaneseCharacter) }

    private fun isJapaneseCharacter(char: Char): Boolean = when (Character.UnicodeBlock.of(char)) {
        Character.UnicodeBlock.HIRAGANA,
        Character.UnicodeBlock.KATAKANA,
        Character.UnicodeBlock.KATAKANA_PHONETIC_EXTENSIONS,
        Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS,
        -> true
        else -> false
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
