package com.billp.onepiecetcgmanager.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.billp.onepiecetcgmanager.data.local.entity.CollectionEntryEntity
import com.billp.onepiecetcgmanager.data.local.entity.CollectionEntryWithCardRelation
import com.billp.onepiecetcgmanager.data.local.entity.OwnedQuantity
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {

    /** All entries with their cards, newest first. */
    @Transaction
    @Query("SELECT * FROM collection_entries ORDER BY dateAdded DESC, id")
    fun observeEntriesWithCards(): Flow<List<CollectionEntryWithCardRelation>>

    /** Owned copies per card, summed over conditions. */
    @Query("SELECT cardId, SUM(quantity) AS quantity FROM collection_entries GROUP BY cardId")
    fun observeOwnedQuantities(): Flow<List<OwnedQuantity>>

    @Query("SELECT * FROM collection_entries WHERE cardId = :cardId ORDER BY dateAdded, id")
    fun observeEntriesForCard(cardId: String): Flow<List<CollectionEntryEntity>>

    @Query("SELECT * FROM collection_entries WHERE cardId = :cardId ORDER BY dateAdded, id")
    suspend fun getEntriesForCard(cardId: String): List<CollectionEntryEntity>

    @Query("SELECT * FROM collection_entries WHERE id = :id")
    suspend fun getEntry(id: String): CollectionEntryEntity?

    @Query("SELECT * FROM collection_entries WHERE cardId = :cardId AND condition = :condition")
    suspend fun findEntry(cardId: String, condition: String): CollectionEntryEntity?

    /** Fails if the ID or the card and condition combination already exists. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: CollectionEntryEntity)

    /** Returns the number of rows updated. */
    @Update
    suspend fun update(entry: CollectionEntryEntity): Int

    /** Returns the number of rows deleted. */
    @Query("DELETE FROM collection_entries WHERE id = :id")
    suspend fun delete(id: String): Int
}
