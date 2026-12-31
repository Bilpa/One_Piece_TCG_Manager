package com.billp.onepiecetcgmanager.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.billp.onepiecetcgmanager.data.local.dao.CardDao
import com.billp.onepiecetcgmanager.data.local.dao.CardSetDao
import com.billp.onepiecetcgmanager.data.local.dao.CatalogVersionDao
import com.billp.onepiecetcgmanager.data.mapper.toDomain
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomCardCatalogRepository @Inject constructor(
    private val cardDao: CardDao,
    private val cardSetDao: CardSetDao,
    private val catalogVersionDao: CatalogVersionDao,
) : CardCatalogRepository {

    override fun observeCards(query: CardQuery): Flow<List<Card>> =
        with(query) {
            cardDao.observeCards(
                pattern = containsPattern(text),
                language = language?.name,
                setId = setId,
                anyColor = colors.isEmpty(),
                colors = colors.map { it.sourceValue },
                anyRarity = rarities.isEmpty(),
                rarities = rarities.map { it.sourceValue },
                anyCardType = cardTypes.isEmpty(),
                cardTypes = cardTypes.map { it.sourceValue },
                sort = sort.name,
                includeArchived = includeArchived,
            )
        }.map { cards -> cards.map { it.toDomain() } }

    override fun pagedCards(query: CardQuery): Flow<PagingData<Card>> =
        Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
            with(query) {
                cardDao.pagingSource(
                    pattern = containsPattern(text),
                    language = language?.name,
                    setId = setId,
                    anyColor = colors.isEmpty(),
                    colors = colors.map { it.sourceValue },
                    anyRarity = rarities.isEmpty(),
                    rarities = rarities.map { it.sourceValue },
                    anyCardType = cardTypes.isEmpty(),
                    cardTypes = cardTypes.map { it.sourceValue },
                    sort = sort.name,
                    includeArchived = includeArchived,
                )
            }
        }.flow.map { page -> page.map { it.toDomain() } }

    override suspend fun getCard(id: String): Card? = cardDao.getCard(id)?.toDomain()

    override suspend fun cardsByNumber(cardNumber: String): List<Card> =
        cardDao.getCardsByNumber(cardNumber).map { it.toDomain() }

    override suspend fun cardNumberCounts(setIds: Set<String>): Map<String, Int> =
        cardDao.getCardNumberCounts(setIds).associate { it.setId to it.cardNumbers }

    override suspend fun getSet(id: String): CardSet? = cardSetDao.getSet(id)?.toDomain()

    override fun observeSets(language: CardLanguage): Flow<List<CardSet>> =
        cardSetDao.observeSets(language.name).map { sets -> sets.map { it.toDomain() } }

    override suspend fun installedVersion(language: CardLanguage): CatalogVersion? =
        catalogVersionDao.get(language.name)?.toDomain()
}

/** Cards per page; a few screens of the catalog grid. */
private const val PAGE_SIZE = 60

/**
 * A `LIKE` pattern matching values that contain [text] literally, escaped with `\`, or null when
 * [text] is blank.
 */
internal fun containsPattern(text: String): String? {
    if (text.isBlank()) return null
    val escaped = text
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")
    return "%$escaped%"
}
