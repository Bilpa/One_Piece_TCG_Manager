package com.billp.onepiecetcgmanager.domain.repository

import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.CollectionEntryWithCard
import kotlinx.coroutines.flow.Flow

/** Storage for the user's collection entries. Business rules live in the use cases. */
interface CollectionRepository {

    /** All entries with their cards, newest first. */
    fun observeEntries(): Flow<List<CollectionEntryWithCard>>

    /** Owned copies per card ID, summed over conditions. Cards not owned are absent. */
    fun observeOwnedQuantities(): Flow<Map<String, Int>>

    /** The entries for one card, one per condition, oldest first. */
    fun observeEntriesForCard(cardId: String): Flow<List<CollectionEntry>>

    suspend fun getEntry(id: String): CollectionEntry?

    /** The entries for one card, one per condition, oldest first. */
    suspend fun getEntriesForCard(cardId: String): List<CollectionEntry>

    suspend fun findEntry(cardId: String, condition: CardCondition): CollectionEntry?

    suspend fun insert(entry: CollectionEntry)

    suspend fun update(entry: CollectionEntry)

    /** Deletes the entry with [id]. Returns false if there was none. */
    suspend fun delete(id: String): Boolean
}
