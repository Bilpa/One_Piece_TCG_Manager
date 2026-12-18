package com.billp.onepiecetcgmanager.domain.model

import java.text.Normalizer

/**
 * Finds card numbers such as `OP01-001`, `ST01-001`, `EB01-001`, `PRB01-001` and `P-001` in
 * recognized text, tolerating common text recognition mistakes.
 */
object CardNumberParser {

    // Letters text recognition often reads in place of a digit, and the digit they stand for.
    private val digitLookalikes = mapOf('O' to '0', 'D' to '0', 'I' to '1', 'L' to '1', 'S' to '5', 'B' to '8')

    // Prefixes as they may be misread: 0P for OP, 5T for ST, E8 for EB, PR8 for PRB.
    private val prefixes = mapOf("PRB" to "PRB", "PR8" to "PRB", "OP" to "OP", "0P" to "OP",
        "ST" to "ST", "5T" to "ST", "EB" to "EB", "E8" to "EB")

    private const val DIGIT = "[0-9ODILSB]"
    private const val SEPARATOR = """\s*[-‐‑‒–—―ー_~]?\s*"""

    private val setNumberPattern = Regex(
        """(?<![A-Z0-9])(PR[B8]|[O0]P|[S5]T|E[B8])\s*($DIGIT{2})$SEPARATOR($DIGIT{3})(?![0-9])""",
    )
    private val promoNumberPattern = Regex("""(?<![A-Z0-9])P\s*[-‐‑‒–—―ー]\s*($DIGIT{3})(?![0-9])""")

    /** A number needs this many real digits, so ordinary words are not taken for numbers. */
    private const val MIN_REAL_DIGITS_SET = 2
    private const val MIN_REAL_DIGITS_PROMO = 2

    /**
     * The distinct card numbers found in [text], most plausible first: numbers read exactly come
     * before numbers that needed corrections, otherwise they keep the order they were read in.
     */
    fun parse(text: RecognizedText): List<String> {
        // NFKC turns full-width characters, as read from Japanese cards, into plain ones.
        val found = text.lines.flatMap { line ->
            parseLine(Normalizer.normalize(line, Normalizer.Form.NFKC).uppercase())
        }
        return found
            .sortedBy { it.corrected }
            .map { it.number }
            .distinct()
    }

    private fun parseLine(line: String): List<Found> {
        val setNumbers = setNumberPattern.findAll(line).mapNotNull { match ->
            val (prefix, set, card) = match.destructured
            val digits = set + card
            if (digits.count(Char::isDigit) < MIN_REAL_DIGITS_SET) return@mapNotNull null
            val number = "${prefixes.getValue(prefix)}${toDigits(set)}-${toDigits(card)}"
            Found(number, corrected = !isExact(match.value, number))
        }
        val promoNumbers = promoNumberPattern.findAll(line).mapNotNull { match ->
            val card = match.groupValues[1]
            if (card.count(Char::isDigit) < MIN_REAL_DIGITS_PROMO) return@mapNotNull null
            val number = "P-${toDigits(card)}"
            Found(number, corrected = !isExact(match.value, number))
        }
        return (setNumbers + promoNumbers).toList()
    }

    private fun toDigits(text: String): String = text.map { digitLookalikes[it] ?: it }.joinToString("")

    private fun isExact(read: String, number: String): Boolean = read == number

    private data class Found(val number: String, val corrected: Boolean)
}
