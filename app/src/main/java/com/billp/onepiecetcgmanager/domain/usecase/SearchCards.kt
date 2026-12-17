package com.billp.onepiecetcgmanager.domain.usecase

import androidx.paging.PagingData
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Searches the local catalog page by page. Surrounding spaces in the search text are ignored. */
class SearchCards @Inject constructor(
    private val catalogRepository: CardCatalogRepository,
) {
    operator fun invoke(query: CardQuery): Flow<PagingData<Card>> =
        catalogRepository.pagedCards(query.copy(text = query.text.trim()))
}
