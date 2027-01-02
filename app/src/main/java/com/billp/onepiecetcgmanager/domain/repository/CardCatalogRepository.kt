package com.billp.onepiecetcgmanager.domain.repository

import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow

/** Read access to the local card catalog. */
interface CardCatalogRepository {

    /**
     * Cards matching [query], in the query's sort order. Loads every match at once; use
     * [pagedCards] for results that can be large.
     */
    fun observeCards(query: CardQuery): Flow<List<Card>>

    /** Cards matching [query], in the query's sort order, loaded page by page. */
    fun pagedCards(query: CardQuery): Flow<PagingData<Card>>

    /** The card with [id], including archived cards, or null if there is none. */
    suspend fun getCard(id: String): Card?

    /**
     * Active cards with exactly [cardNumber], such as `OP01-001`: every language and variant
     * printing of it, ordered by card ID.
     */
    suspend fun cardsByNumber(cardNumber: String): List<Card>

    /**
     * Distinct card numbers per set, for the sets in [setIds], counting archived cards too. Sets
     * without cards are absent.
     */
    suspend fun cardNumberCounts(setIds: Set<String>): Map<String, Int>

    /** The set with [id], or null if there is none. */
    suspend fun getSet(id: String): CardSet?

    /** Sets in [language], ordered by set ID. */
    fun observeSets(language: CardLanguage): Flow<List<CardSet>>

    /** The installed catalog snapshot for [language], or null if none is installed. */
    suspend fun installedVersion(language: CardLanguage): CatalogVersion?
}
