package com.billp.onepiecetcgmanager.domain.model

/**
 * A catalog card with its set and the user's entries for it.
 *
 * @property set Null when the card has no set or the set is not in the catalog.
 * @property entries One entry per condition, oldest first; empty when the card is not owned.
 */
data class CardDetails(
    val card: Card,
    val set: CardSet?,
    val entries: List<CollectionEntry>,
) {
    /** Owned copies across all conditions. */
    val ownedQuantity: Int
        get() = entries.sumOf { it.quantity.value }

    /** Whether the card is a favorite; only an owned card can be one. */
    val isFavorite: Boolean
        get() = entries.any { it.isFavorite }
}
