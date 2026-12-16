package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import com.billp.onepiecetcgmanager.domain.repository.TransactionRunner
import java.time.Clock
import javax.inject.Inject

/**
 * Sets the quantity of an entry. [Quantity] is always at least one; removing an entry is a
 * separate action ([RemoveCollectionEntry]).
 */
class UpdateCollectionEntryQuantity @Inject constructor(
    private val collectionRepository: CollectionRepository,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
) {
    suspend operator fun invoke(entryId: String, quantity: Quantity): UpdateQuantityResult =
        transactionRunner.runInTransaction {
            val entry = collectionRepository.getEntry(entryId)
                ?: return@runInTransaction UpdateQuantityResult.EntryNotFound
            if (entry.quantity == quantity) return@runInTransaction UpdateQuantityResult.Updated(entry)

            val updated = entry.copy(quantity = quantity, updatedAt = clock.instant())
            collectionRepository.update(updated)
            UpdateQuantityResult.Updated(updated)
        }
}

sealed interface UpdateQuantityResult {
    data class Updated(val entry: CollectionEntry) : UpdateQuantityResult
    data object EntryNotFound : UpdateQuantityResult
}
