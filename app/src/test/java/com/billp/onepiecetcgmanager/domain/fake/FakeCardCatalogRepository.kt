package com.billp.onepiecetcgmanager.domain.fake

import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeCardCatalogRepository(
    cards: List<Card> = emptyList(),
    sets: List<CardSet> = emptyList(),
    private val versions: Map<CardLanguage, CatalogVersion> = emptyMap(),
) : CardCatalogRepository {

    private val cards = MutableStateFlow(cards)
    private val sets = MutableStateFlow(sets)

    /** The last query passed to [observeCards]. */
    var lastQuery: CardQuery? = null
        private set

    override fun observeCards(query: CardQuery): Flow<List<Card>> {
        lastQuery = query
        return cards.map { all ->
            all.filter { card ->
                (query.includeArchived || !card.isArchived) &&
                    (query.language == null || card.language == query.language) &&
                    (query.setId == null || card.setId == query.setId) &&
                    (
                        query.text.isBlank() ||
                            card.name.contains(query.text, ignoreCase = true) ||
                            card.cardNumber.contains(query.text, ignoreCase = true)
                        )
            }.sortedWith(compareBy({ it.cardNumber }, { it.id }))
        }
    }

    override suspend fun getCard(id: String): Card? = cards.value.firstOrNull { it.id == id }

    override fun observeSets(language: CardLanguage): Flow<List<CardSet>> =
        sets.map { all -> all.filter { it.language == language }.sortedBy { it.id } }

    override suspend fun installedVersion(language: CardLanguage): CatalogVersion? = versions[language]
}
