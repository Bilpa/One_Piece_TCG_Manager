package com.billp.onepiecetcgmanager.domain.model

import java.time.Instant

/**
 * Owned copies of one card in one condition. At most one entry exists per
 * `(cardId, condition)` combination; adding matching copies increases [quantity].
 */
data class CollectionEntry(
    val id: String,
    val cardId: String,
    val quantity: Quantity,
    val condition: CardCondition = CardCondition.UNKNOWN,
    val isFavorite: Boolean = false,
    val dateAdded: Instant,
    val updatedAt: Instant,
)

/** A collection entry together with the catalog card it references. */
data class CollectionEntryWithCard(
    val entry: CollectionEntry,
    val card: Card,
)
