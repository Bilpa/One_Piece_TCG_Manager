package com.billp.onepiecetcgmanager.domain.model

/**
 * Filter and order for catalog searches. A null or empty filter matches everything; the set
 * filters match a card having any of the listed values.
 *
 * @property text Matched against card name and card number, case-insensitively. Blank matches all.
 */
data class CardQuery(
    val text: String = "",
    val language: CardLanguage? = null,
    val setId: String? = null,
    val colors: Set<CardColor> = emptySet(),
    val rarities: Set<Rarity> = emptySet(),
    val cardTypes: Set<CardType> = emptySet(),
    val sort: CardSort = CardSort.NUMBER,
    val includeArchived: Boolean = false,
)

/** Catalog order. Ties are always broken by card number, then card ID. */
enum class CardSort {
    /** Official card number, e.g. `OP01-001` before `OP01-002`. */
    NUMBER,

    /** Card name, case-insensitively. */
    NAME,

    /** Rarity from most common to rarest; see [Rarity.sortRank]. */
    RARITY,
}
