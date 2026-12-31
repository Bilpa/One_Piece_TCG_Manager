package com.billp.onepiecetcgmanager.data.repository

import com.billp.onepiecetcgmanager.data.local.dao.CollectionDao
import com.billp.onepiecetcgmanager.data.mapper.toDomain
import com.billp.onepiecetcgmanager.data.mapper.toEntity
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.CollectionEntryWithCard
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomCollectionRepository @Inject constructor(
    private val collectionDao: CollectionDao,
) : CollectionRepository {

    override fun observeEntries(): Flow<List<CollectionEntryWithCard>> =
        collectionDao.observeEntriesWithCards().map { entries -> entries.map { it.toDomain() } }

    override fun observeOwnedQuantities(): Flow<Map<String, Int>> =
        collectionDao.observeOwnedQuantities().map { rows -> rows.associate { it.cardId to it.quantity } }

    override fun observeEntriesForCard(cardId: String): Flow<List<CollectionEntry>> =
        collectionDao.observeEntriesForCard(cardId).map { entries -> entries.map { it.toDomain() } }

    override suspend fun getEntry(id: String): CollectionEntry? = collectionDao.getEntry(id)?.toDomain()

    override suspend fun getEntriesForCard(cardId: String): List<CollectionEntry> =
        collectionDao.getEntriesForCard(cardId).map { it.toDomain() }

    override suspend fun findEntry(cardId: String, condition: CardCondition): CollectionEntry? =
        collectionDao.findEntry(cardId, condition.name)?.toDomain()

    override suspend fun insert(entry: CollectionEntry) {
        collectionDao.insert(entry.toEntity())
    }

    override suspend fun update(entry: CollectionEntry) {
        check(collectionDao.update(entry.toEntity()) == 1) { "No collection entry with ID ${entry.id}" }
    }

    override suspend fun delete(id: String): Boolean = collectionDao.delete(id) > 0
}
