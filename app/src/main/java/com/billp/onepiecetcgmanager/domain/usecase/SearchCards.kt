package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Searches the local catalog. Surrounding spaces in the search text are ignored. */
class SearchCards @Inject constructor(
    private val catalogRepository: CardCatalogRepository,
) {
    operator fun invoke(query: CardQuery): Flow<List<Card>> =
        catalogRepository.observeCards(query.copy(text = query.text.trim()))
}
