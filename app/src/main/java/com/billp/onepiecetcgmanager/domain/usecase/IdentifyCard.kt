package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardIdentification
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardNumberParser
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.MatchMethod
import com.billp.onepiecetcgmanager.domain.model.RecognizedText
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import kotlinx.coroutines.flow.first
import java.text.Normalizer
import javax.inject.Inject

/** Lines shorter than this are too unspecific to search names with. */
private const val MIN_NAME_LENGTH = 3

/** Longer lines are effect text rather than a card name. */
private const val MAX_NAME_LENGTH = 40

/** Name searches tried at most, longest lines first. */
private const val MAX_NAME_SEARCHES = 6

/**
 * How closely a read line must match a card's name for a name search to suggest it. The search finds
 * names containing the line, so this keeps fragments, such as "SAM" of a cropped "SAMPLE" watermark,
 * from suggesting "You Can Be My Samurai!!".
 */
private const val MIN_NAME_SIMILARITY = 0.6

/** Candidates kept from a name search. */
private const val MAX_NAME_CANDIDATES = 20

/**
 * Suggests catalog cards for text read from a photographed card. Never adds anything to the
 * collection: the result is for the user to confirm or correct.
 *
 * A card number is the most reliable evidence, so it is tried first. Every printing of that
 * number is a candidate, as alternate arts and the English and Japanese printings share it.
 * Without a card number, the lines that could be a card name are searched instead, keeping the
 * cards whose name the line matches closely.
 */
class IdentifyCard @Inject constructor(
    private val catalogRepository: CardCatalogRepository,
) {
    suspend operator fun invoke(text: RecognizedText): CardIdentification {
        val readLanguage = if (text.hasJapaneseScript) CardLanguage.JAPANESE else CardLanguage.ENGLISH
        val readNames = text.lines.map(::normalized).filter { it.isNotEmpty() }

        for (number in CardNumberParser.parse(text)) {
            val cards = catalogRepository.cardsByNumber(number)
            if (cards.isNotEmpty()) {
                val ranked = cards.sortedWith(
                    compareBy<Card> { it.language != readLanguage }
                        .thenByDescending { nameSimilarity(it, readNames) }
                        .thenBy { it.isVariant }
                        .thenBy { it.id },
                )
                return CardIdentification(ranked, number, extractedName = null, MatchMethod.CARD_NUMBER)
            }
        }

        val nameLines = text.lines
            .map { it.trim() }
            .filter { it.length in MIN_NAME_LENGTH..MAX_NAME_LENGTH && it.count(Char::isLetter) > it.length / 2 }
            .distinct()
            .sortedByDescending { it.length }
            .take(MAX_NAME_SEARCHES)
        for (line in nameLines) {
            val readLine = normalized(line)
            val cards = catalogRepository.observeCards(CardQuery(text = line)).first()
                .filter { similarity(normalized(it.name), readLine) >= MIN_NAME_SIMILARITY }
            if (cards.isNotEmpty()) {
                val ranked = cards.sortedWith(
                    compareByDescending<Card> { nameSimilarity(it, readNames) }
                        .thenBy { it.language != readLanguage }
                        .thenBy { it.isVariant }
                        .thenBy { it.cardNumber }
                        .thenBy { it.id },
                ).take(MAX_NAME_CANDIDATES)
                return CardIdentification(ranked, extractedCardNumber = null, line, MatchMethod.NAME)
            }
        }

        return CardIdentification(emptyList(), extractedCardNumber = null, extractedName = null, MatchMethod.NONE)
    }

    /** An alternate art or other variant printing, whose ID has a suffix such as `_p1`. */
    private val Card.isVariant: Boolean
        get() = id.substringAfter(':').contains('_')

    /** How closely the card's name matches the closest read line, from 0 (nothing alike) to 1. */
    private fun nameSimilarity(card: Card, readNames: List<String>): Double {
        val name = normalized(card.name)
        if (name.isEmpty()) return 0.0
        return readNames.maxOfOrNull { read -> similarity(name, read) } ?: 0.0
    }
}

/** Lowercase letters and digits only, with full-width characters made plain. */
private fun normalized(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase().filter(Char::isLetterOrDigit)

/** 1 when [read] contains [name], otherwise 1 minus their edit distance relative to the longer. */
internal fun similarity(name: String, read: String): Double {
    if (read.contains(name)) return 1.0
    val longer = maxOf(name.length, read.length)
    return 1.0 - editDistance(name, read).toDouble() / longer
}

/** Levenshtein distance: the fewest single-character edits that turn [a] into [b]. */
private fun editDistance(a: String, b: String): Int {
    var previous = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val current = IntArray(b.length + 1)
        current[0] = i
        for (j in 1..b.length) {
            val substitution = previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1
            current[j] = minOf(previous[j] + 1, current[j - 1] + 1, substitution)
        }
        previous = current
    }
    return previous[b.length]
}
