package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.CollectionQuery
import com.billp.onepiecetcgmanager.domain.model.CollectionView
import com.billp.onepiecetcgmanager.domain.model.filterAndSort
import com.billp.onepiecetcgmanager.domain.model.summarize
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * The user's collection entries matching a query, with totals over the whole collection. A
 * collection is small enough to filter and sort in memory.
 */
class ObserveCollection @Inject constructor(
    private val collectionRepository: CollectionRepository,
) {
    operator fun invoke(query: CollectionQuery = CollectionQuery()): Flow<CollectionView> =
        collectionRepository.observeEntries().map { entries ->
            CollectionView(entries.filterAndSort(query), entries.summarize())
        }
}
