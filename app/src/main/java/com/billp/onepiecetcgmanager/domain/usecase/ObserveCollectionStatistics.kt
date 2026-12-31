package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.CollectionStatistics
import com.billp.onepiecetcgmanager.domain.model.statistics
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import javax.inject.Inject

/** Statistics of the whole collection, updated whenever the collection or the catalog's sets change. */
class ObserveCollectionStatistics @Inject constructor(
    private val collectionRepository: CollectionRepository,
    private val catalogRepository: CardCatalogRepository,
    private val observeCardSets: ObserveCardSets,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<CollectionStatistics> =
        combine(collectionRepository.observeEntries(), observeCardSets()) { entries, sets -> entries to sets }
            .mapLatest { (entries, sets) ->
                val ownedSetIds = entries.mapNotNullTo(mutableSetOf()) { it.card.setId }
                val counts = if (ownedSetIds.isEmpty()) emptyMap() else catalogRepository.cardNumberCounts(ownedSetIds)
                entries.statistics(sets, counts)
            }
}
