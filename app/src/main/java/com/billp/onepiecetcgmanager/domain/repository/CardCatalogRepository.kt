package com.billp.onepiecetcgmanager.domain.repository

import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import kotlinx.coroutines.flow.Flow

/** Read access to the local card catalog. */
interface CardCatalogRepository {

    /** Cards matching [query], ordered by card number then ID. */
    fun observeCards(query: CardQuery): Flow<List<Card>>

    /** The card with [id], including archived cards, or null if there is none. */
    suspend fun getCard(id: String): Card?

    /** Sets in [language], ordered by set ID. */
    fun observeSets(language: CardLanguage): Flow<List<CardSet>>

    /** The installed catalog snapshot for [language], or null if none is installed. */
    suspend fun installedVersion(language: CardLanguage): CatalogVersion?
}
