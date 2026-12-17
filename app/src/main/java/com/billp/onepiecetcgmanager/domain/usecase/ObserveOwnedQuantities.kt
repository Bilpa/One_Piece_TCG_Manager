package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Owned copies per card ID across all conditions, for marking owned cards in the catalog. */
class ObserveOwnedQuantities @Inject constructor(
    private val collectionRepository: CollectionRepository,
) {
    operator fun invoke(): Flow<Map<String, Int>> = collectionRepository.observeOwnedQuantities()
}
