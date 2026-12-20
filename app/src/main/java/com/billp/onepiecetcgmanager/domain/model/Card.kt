package com.billp.onepiecetcgmanager.domain.model

/**
 * A catalog record for one card printing. English and Japanese printings, alternate arts and
 * reprints are separate cards, so several cards can share a [cardNumber].
 *
 * @property id Stable catalog ID: language prefix plus the source card ID, e.g. `en:OP01-001_p1`.
 * @property cardNumber Official card number without variant suffix, e.g. `OP01-001`.
 * @property isArchived True when the card was removed from the source catalog. Archived cards
 * stay valid references for collection entries.
 */
data class Card(
    val id: String,
    val cardNumber: String,
    val language: CardLanguage,
    val name: String,
    val setId: String?,
    val rarity: Rarity?,
    val cardType: CardType?,
    val colors: List<CardColor>,
    val cost: Int?,
    val power: Int?,
    val counter: Int?,
    val effectText: String?,
    val imageUrl: String?,
    val isArchived: Boolean = false,
)

/** An alternate art or other variant printing, whose ID has a suffix such as `_p1`. */
val Card.isVariant: Boolean
    get() = id.substringAfter(':').contains('_')
