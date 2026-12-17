package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.CardDetails
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * A card with its set and the user's entries for it, updated whenever the entries change. Emits
 * null once if no catalog card has the ID, for example after following a stale link.
 */
class ObserveCardDetails @Inject constructor(
    private val catalogRepository: CardCatalogRepository,
    private val collectionRepository: CollectionRepository,
) {
    operator fun invoke(cardId: String): Flow<CardDetails?> = flow {
        val card = catalogRepository.getCard(cardId)
        if (card == null) {
            emit(null)
            return@flow
        }
        val set = card.setId?.let { catalogRepository.getSet(it) }
        emitAll(
            collectionRepository.observeEntriesForCard(cardId)
                .map { entries -> CardDetails(card, set, entries) },
        )
    }
}
