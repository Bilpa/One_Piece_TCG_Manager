package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** The sets of every supported language, grouped by language in [CardLanguage] order. */
class ObserveCardSets @Inject constructor(
    private val catalogRepository: CardCatalogRepository,
) {
    operator fun invoke(): Flow<List<CardSet>> =
        combine(CardLanguage.entries.map(catalogRepository::observeSets)) { perLanguage ->
            perLanguage.toList().flatten()
        }
}
