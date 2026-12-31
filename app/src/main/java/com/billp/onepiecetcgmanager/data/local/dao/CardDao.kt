package com.billp.onepiecetcgmanager.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.billp.onepiecetcgmanager.data.local.entity.CardColorEntity
import com.billp.onepiecetcgmanager.data.local.entity.CardEntity
import com.billp.onepiecetcgmanager.data.local.entity.CardWithColors
import com.billp.onepiecetcgmanager.data.local.entity.SetCardNumberCount
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {

    /**
     * Cards matching every filter, in the requested order.
     *
     * @param pattern A `LIKE` pattern matched against name and card number, using `\` as the
     * escape character; null matches all.
     * @param anyColor True to skip the color filter; otherwise a card needs one of [colors].
     * @param anyRarity True to skip the rarity filter; otherwise the rarity is one of [rarities].
     * @param anyCardType True to skip the type filter; otherwise the type is one of [cardTypes].
     * @param sort A [com.billp.onepiecetcgmanager.domain.model.CardSort] name.
     */
    @Transaction
    @Query("SELECT * FROM cards WHERE $CARD_FILTER ORDER BY $CARD_ORDER")
    fun observeCards(
        pattern: String?,
        language: String?,
        setId: String?,
        anyColor: Boolean,
        colors: List<String>,
        anyRarity: Boolean,
        rarities: List<String>,
        anyCardType: Boolean,
        cardTypes: List<String>,
        sort: String,
        includeArchived: Boolean,
    ): Flow<List<CardWithColors>>

    /** The same query as [observeCards], loaded page by page. */
    @Transaction
    @Query("SELECT * FROM cards WHERE $CARD_FILTER ORDER BY $CARD_ORDER")
    fun pagingSource(
        pattern: String?,
        language: String?,
        setId: String?,
        anyColor: Boolean,
        colors: List<String>,
        anyRarity: Boolean,
        rarities: List<String>,
        anyCardType: Boolean,
        cardTypes: List<String>,
        sort: String,
        includeArchived: Boolean,
    ): PagingSource<Int, CardWithColors>

    @Transaction
    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun getCard(id: String): CardWithColors?

    /** Active cards with exactly [cardNumber], in every language and variant, ordered by ID. */
    @Transaction
    @Query("SELECT * FROM cards WHERE cardNumber = :cardNumber AND isArchived = 0 ORDER BY id")
    suspend fun getCardsByNumber(cardNumber: String): List<CardWithColors>

    @Query(
        "SELECT setId, COUNT(DISTINCT cardNumber) AS cardNumbers FROM cards " +
            "WHERE setId IN (:setIds) GROUP BY setId",
    )
    suspend fun getCardNumberCounts(setIds: Collection<String>): List<SetCardNumberCount>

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

/** Filter shared by the card list queries; raw source values are compared case-insensitively. */
private const val CARD_FILTER = """
    (:includeArchived OR isArchived = 0)
    AND (:language IS NULL OR language = :language)
    AND (:setId IS NULL OR setId = :setId)
    AND (:pattern IS NULL OR name LIKE :pattern ESCAPE '\' OR cardNumber LIKE :pattern ESCAPE '\')
    AND (:anyColor OR id IN (SELECT cardId FROM card_colors WHERE color COLLATE NOCASE IN (:colors)))
    AND (:anyRarity OR rarity COLLATE NOCASE IN (:rarities))
    AND (:anyCardType OR cardType COLLATE NOCASE IN (:cardTypes))
"""

/**
 * Order shared by the card list queries. The rarity ranks must match the domain's
 * `Rarity.sortRank`; a database test checks that they agree.
 */
private const val CARD_ORDER = """
    CASE WHEN :sort = 'NAME' THEN name END COLLATE NOCASE,
    CASE WHEN :sort = 'RARITY' THEN
        CASE rarity COLLATE NOCASE
            WHEN 'Common' THEN 0
            WHEN 'Uncommon' THEN 1
            WHEN 'Rare' THEN 2
            WHEN 'SuperRare' THEN 3
            WHEN 'SecretRare' THEN 4
            WHEN 'Special' THEN 5
            WHEN 'TreasureRare' THEN 6
            WHEN 'Leader' THEN 7
            WHEN 'Promo' THEN 8
            ELSE 9
        END
    END,
    cardNumber,
    id
"""
