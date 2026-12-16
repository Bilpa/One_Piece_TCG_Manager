package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import javax.inject.Inject

/** Removes one collection entry. The catalog card is never affected. */
class RemoveCollectionEntry @Inject constructor(
    private val collectionRepository: CollectionRepository,
) {
    /** Returns false if no entry had [entryId]. */
    suspend operator fun invoke(entryId: String): Boolean = collectionRepository.delete(entryId)
}
