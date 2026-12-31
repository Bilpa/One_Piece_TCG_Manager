package com.billp.onepiecetcgmanager.domain.fake

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardSort
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.Rarity
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeCardCatalogRepository(
    cards: List<Card> = emptyList(),
    sets: List<CardSet> = emptyList(),
    /** The installed catalog per language; replace it to simulate an import. */
    var versions: Map<CardLanguage, CatalogVersion> = emptyMap(),
) : CardCatalogRepository {

    private val cards = MutableStateFlow(cards)
    private val sets = MutableStateFlow(sets)

    /** The last query passed to [observeCards] or [pagedCards]. */
    var lastQuery: CardQuery? = null
        private set

    override fun observeCards(query: CardQuery): Flow<List<Card>> {
        lastQuery = query
        return cards.map { all -> all.matching(query) }
    }

    override fun pagedCards(query: CardQuery): Flow<PagingData<Card>> {
        lastQuery = query
        return cards.map { all -> PagingData.from(all.matching(query), sourceLoadStates = COMPLETE) }
    }

    override suspend fun getCard(id: String): Card? = cards.value.firstOrNull { it.id == id }

    override suspend fun cardsByNumber(cardNumber: String): List<Card> =
        cards.value.filter { it.cardNumber == cardNumber && !it.isArchived }.sortedBy { it.id }

    override suspend fun cardNumberCounts(setIds: Set<String>): Map<String, Int> =
        cards.value.filter { it.setId in setIds }
            .groupBy { checkNotNull(it.setId) }
            .mapValues { (_, cards) -> cards.map { it.cardNumber }.distinct().size }

    override suspend fun getSet(id: String): CardSet? = sets.value.firstOrNull { it.id == id }

    override fun observeSets(language: CardLanguage): Flow<List<CardSet>> =
        sets.map { all -> all.filter { it.language == language }.sortedBy { it.id } }

    override suspend fun installedVersion(language: CardLanguage): CatalogVersion? = versions[language]
}

/** Every page loaded; without this, paging test helpers keep waiting for more pages. */
private val COMPLETE = LoadStates(
    refresh = LoadState.NotLoading(endOfPaginationReached = true),
    prepend = LoadState.NotLoading(endOfPaginationReached = true),
    append = LoadState.NotLoading(endOfPaginationReached = true),
)

/** The same filtering and ordering rules as the database queries. */
private fun List<Card>.matching(query: CardQuery): List<Card> =
    filter { card ->
        (query.includeArchived || !card.isArchived) &&
            (query.language == null || card.language == query.language) &&
            (query.setId == null || card.setId == query.setId) &&
            (
                query.text.isBlank() ||
                    card.name.contains(query.text, ignoreCase = true) ||
                    card.cardNumber.contains(query.text, ignoreCase = true)
                ) &&
            (query.colors.isEmpty() || card.colors.any { it in query.colors }) &&
            (query.rarities.isEmpty() || card.rarity in query.rarities) &&
            (query.cardTypes.isEmpty() || card.cardType in query.cardTypes)
    }.sortedWith(query.sort.comparator())

private fun CardSort.comparator(): Comparator<Card> {
    val tieBreak = compareBy<Card>({ it.cardNumber }, { it.id })
    return when (this) {
        CardSort.NUMBER -> tieBreak
        CardSort.NAME -> compareBy<Card, String>(String.CASE_INSENSITIVE_ORDER) { it.name }.then(tieBreak)
        CardSort.RARITY -> compareBy<Card> { it.rarity?.sortRank ?: Rarity.UNKNOWN_SORT_RANK }.then(tieBreak)
    }
}
