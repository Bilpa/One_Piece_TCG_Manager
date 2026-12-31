package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import com.billp.onepiecetcgmanager.domain.repository.TransactionRunner
import java.time.Clock
import javax.inject.Inject

/**
 * Sets the condition of an entry's copies. When the card already has an entry in the new
 * condition, the copies join it instead, because only one entry may exist per card and condition.
 */
class ChangeEntryCondition @Inject constructor(
    private val collectionRepository: CollectionRepository,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
) {
    suspend operator fun invoke(entryId: String, condition: CardCondition): ChangeConditionResult =
        transactionRunner.runInTransaction {
            val entry = collectionRepository.getEntry(entryId)
                ?: return@runInTransaction ChangeConditionResult.EntryNotFound
            if (entry.condition == condition) return@runInTransaction ChangeConditionResult.Changed(entry)

            val now = clock.instant()
            val target = collectionRepository.findEntry(entry.cardId, condition)
            if (target == null) {
                val changed = entry.copy(condition = condition, updatedAt = now)
                collectionRepository.update(changed)
                ChangeConditionResult.Changed(changed)
            } else {
                val merged = target.copy(
                    quantity = target.quantity + entry.quantity,
                    isFavorite = target.isFavorite || entry.isFavorite,
                    dateAdded = minOf(target.dateAdded, entry.dateAdded),
                    updatedAt = now,
                )
                collectionRepository.delete(entry.id)
                collectionRepository.update(merged)
                ChangeConditionResult.Merged(merged)
            }
        }
}

sealed interface ChangeConditionResult {
    /** The entry now has the new condition (or already had it). */
    data class Changed(val entry: CollectionEntry) : ChangeConditionResult

    /**
     * The card already had copies in the new condition; the entry's copies were added to [entry]
     * and the changed entry no longer exists.
     */
    data class Merged(val entry: CollectionEntry) : ChangeConditionResult

    data object EntryNotFound : ChangeConditionResult
}
