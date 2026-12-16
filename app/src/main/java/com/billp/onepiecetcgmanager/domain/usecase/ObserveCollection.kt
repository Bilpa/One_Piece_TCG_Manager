package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.CollectionEntryWithCard
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** The user's collection entries with their cards, newest first. */
class ObserveCollection @Inject constructor(
    private val collectionRepository: CollectionRepository,
) {
    operator fun invoke(): Flow<List<CollectionEntryWithCard>> = collectionRepository.observeEntries()
}
