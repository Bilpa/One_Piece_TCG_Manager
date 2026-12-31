package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.core.common.IdGenerator
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import com.billp.onepiecetcgmanager.domain.repository.TransactionRunner
import java.time.Clock
import javax.inject.Inject

/**
 * Adds owned copies of a catalog card. Copies matching an existing entry's card and condition
 * increase that entry's quantity instead of creating a second entry. A new entry is a favorite
 * when the card already is one, so every entry of a card shares the favorite.
 */
class AddCardToCollection @Inject constructor(
    private val catalogRepository: CardCatalogRepository,
    private val collectionRepository: CollectionRepository,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(
        cardId: String,
        quantity: Quantity = Quantity.ONE,
        condition: CardCondition = CardCondition.UNKNOWN,
    ): AddCardResult = transactionRunner.runInTransaction {
        if (catalogRepository.getCard(cardId) == null) {
            return@runInTransaction AddCardResult.CardNotFound
        }

        val now = clock.instant()
        val existing = collectionRepository.findEntry(cardId, condition)
        if (existing != null) {
            val updated = existing.copy(quantity = existing.quantity + quantity, updatedAt = now)
            collectionRepository.update(updated)
            AddCardResult.Incremented(updated)
        } else {
            val created = CollectionEntry(
                id = idGenerator.newId(),
                cardId = cardId,
                quantity = quantity,
                condition = condition,
                isFavorite = collectionRepository.getEntriesForCard(cardId).any { it.isFavorite },
                dateAdded = now,
                updatedAt = now,
            )
            collectionRepository.insert(created)
            AddCardResult.Created(created)
        }
    }
}

sealed interface AddCardResult {
    /** A new entry was created. */
    data class Created(val entry: CollectionEntry) : AddCardResult

    /** An entry with the same card and condition existed; its quantity was increased. */
    data class Incremented(val entry: CollectionEntry) : AddCardResult

    /** No catalog card has the given ID; nothing was added. */
    data object CardNotFound : AddCardResult
}
