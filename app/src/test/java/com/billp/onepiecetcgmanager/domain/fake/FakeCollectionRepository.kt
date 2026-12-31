package com.billp.onepiecetcgmanager.domain.fake

import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.CollectionEntryWithCard
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory collection that enforces the same uniqueness and reference rules as the database. */
class FakeCollectionRepository(
    private val catalog: CardCatalogRepository,
) : CollectionRepository {

    private val entriesFlow = MutableStateFlow<List<CollectionEntry>>(emptyList())

    val entries: List<CollectionEntry> get() = entriesFlow.value

    /** When true, every write throws, standing in for a database error. */
    var failWrites = false

    private fun checkWritable() {
        if (failWrites) throw IllegalStateException("Write failed")
    }

    override fun observeEntries(): Flow<List<CollectionEntryWithCard>> = entriesFlow.map { entries ->
        entries.sortedByDescending { it.dateAdded }.map { entry ->
            CollectionEntryWithCard(entry, checkNotNull(catalog.getCard(entry.cardId)))
        }
    }

    override fun observeOwnedQuantities(): Flow<Map<String, Int>> = entriesFlow.map { entries ->
        entries.groupBy { it.cardId }.mapValues { (_, group) -> group.sumOf { it.quantity.value } }
    }

    override fun observeEntriesForCard(cardId: String): Flow<List<CollectionEntry>> = entriesFlow.map { entries ->
        entries.filter { it.cardId == cardId }.sortedWith(compareBy({ it.dateAdded }, { it.id }))
    }

    override suspend fun getEntry(id: String): CollectionEntry? = entries.firstOrNull { it.id == id }

    override suspend fun getEntriesForCard(cardId: String): List<CollectionEntry> =
        entries.filter { it.cardId == cardId }.sortedWith(compareBy({ it.dateAdded }, { it.id }))

    override suspend fun findEntry(cardId: String, condition: CardCondition): CollectionEntry? =
        entries.firstOrNull { it.cardId == cardId && it.condition == condition }

    override suspend fun insert(entry: CollectionEntry) {
        checkWritable()
        check(catalog.getCard(entry.cardId) != null) { "Unknown card ${entry.cardId}" }
        check(getEntry(entry.id) == null) { "Duplicate entry ID ${entry.id}" }
        check(findEntry(entry.cardId, entry.condition) == null) {
            "Duplicate entry for ${entry.cardId} / ${entry.condition}"
        }
        entriesFlow.update { it + entry }
    }

    override suspend fun update(entry: CollectionEntry) {
        checkWritable()
        check(getEntry(entry.id) != null) { "Unknown entry ${entry.id}" }
        check(findEntry(entry.cardId, entry.condition)?.id.let { it == null || it == entry.id }) {
            "Duplicate entry for ${entry.cardId} / ${entry.condition}"
        }
        entriesFlow.update { all -> all.map { if (it.id == entry.id) entry else it } }
    }

    override suspend fun delete(id: String): Boolean {
        checkWritable()
        val existed = getEntry(id) != null
        entriesFlow.update { all -> all.filterNot { it.id == id } }
        return existed
    }
}
