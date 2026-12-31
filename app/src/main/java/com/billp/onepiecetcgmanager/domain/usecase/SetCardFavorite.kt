package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import com.billp.onepiecetcgmanager.domain.repository.TransactionRunner
import java.time.Clock
import javax.inject.Inject

/**
 * Marks or unmarks an owned card as a favorite. The favorite belongs to the card, so every entry
 * of the card is changed together; entries that already match are left untouched.
 */
class SetCardFavorite @Inject constructor(
    private val collectionRepository: CollectionRepository,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
) {
    suspend operator fun invoke(cardId: String, isFavorite: Boolean): SetFavoriteResult =
        transactionRunner.runInTransaction {
            val entries = collectionRepository.getEntriesForCard(cardId)
            if (entries.isEmpty()) return@runInTransaction SetFavoriteResult.NotOwned

            val now = clock.instant()
            entries
                .filter { it.isFavorite != isFavorite }
                .forEach { collectionRepository.update(it.copy(isFavorite = isFavorite, updatedAt = now)) }
            SetFavoriteResult.Updated
        }
}

sealed interface SetFavoriteResult {
    /** Every entry of the card now has the requested favorite. */
    data object Updated : SetFavoriteResult

    /** The card has no entries; there is nothing to mark. */
    data object NotOwned : SetFavoriteResult
}
