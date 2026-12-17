package com.billp.onepiecetcgmanager.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.billp.onepiecetcgmanager.data.local.entity.CardColorEntity
import com.billp.onepiecetcgmanager.data.local.entity.CardEntity
import com.billp.onepiecetcgmanager.data.local.entity.CardWithColors
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {

    /**
     * Cards matching every non-null filter, ordered by card number then ID.
     *
     * @param pattern A `LIKE` pattern matched against name and card number, using `\` as the
     * escape character; null matches all.
     */
    @Transaction
    @Query(
        """
        SELECT * FROM cards
        WHERE (:includeArchived OR isArchived = 0)
          AND (:language IS NULL OR language = :language)
          AND (:setId IS NULL OR setId = :setId)
          AND (:pattern IS NULL
               OR name LIKE :pattern ESCAPE '\'
               OR cardNumber LIKE :pattern ESCAPE '\')
        ORDER BY cardNumber, id
        """,
    )
    fun observeCards(
        pattern: String?,
        language: String?,
        setId: String?,
        includeArchived: Boolean,
    ): Flow<List<CardWithColors>>

    @Transaction
    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun getCard(id: String): CardWithColors?

    @Upsert
    suspend fun upsertCards(cards: List<CardEntity>)

    @Insert
    suspend fun insertColors(colors: List<CardColorEntity>)

    @Query("DELETE FROM card_colors WHERE cardId IN (:cardIds)")
    suspend fun deleteColors(cardIds: List<String>)

    /** Marks every card of [language] archived; an import then re-activates the cards it contains. */
    @Query("UPDATE cards SET isArchived = 1 WHERE language = :language")
    suspend fun archiveAll(language: String)

    @Query("SELECT COUNT(*) FROM cards WHERE language = :language AND isArchived = 1")
    suspend fun countArchived(language: String): Int

    /**
     * Inserts or updates cards and replaces their colors. Upserting never deletes a card row, so
     * collection entries referencing it are unaffected.
     */
    @Transaction
    suspend fun upsertCardsWithColors(cards: List<CardWithColors>) {
        cards.chunked(MAX_BATCH).forEach { batch ->
            upsertCards(batch.map { it.card })
            deleteColors(batch.map { it.card.id })
            insertColors(batch.flatMap { it.colors })
        }
    }
}

/** Rows per batch, keeping bound variables below SQLite's limit on older devices. */
private const val MAX_BATCH = 500
