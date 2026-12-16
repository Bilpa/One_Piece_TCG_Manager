package com.billp.onepiecetcgmanager.data.repository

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
        cardDao.observeCards(
            pattern = containsPattern(query.text),
            language = query.language?.name,
            setId = query.setId,
            includeArchived = query.includeArchived,
        ).map { cards -> cards.map { it.toDomain() } }

    override suspend fun getCard(id: String): Card? = cardDao.getCard(id)?.toDomain()

    override fun observeSets(language: CardLanguage): Flow<List<CardSet>> =
        cardSetDao.observeSets(language.name).map { sets -> sets.map { it.toDomain() } }

    override suspend fun installedVersion(language: CardLanguage): CatalogVersion? =
        catalogVersionDao.get(language.name)?.toDomain()
}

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
