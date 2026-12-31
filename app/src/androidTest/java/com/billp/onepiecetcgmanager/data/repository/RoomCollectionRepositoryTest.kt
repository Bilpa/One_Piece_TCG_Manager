package com.billp.onepiecetcgmanager.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.billp.onepiecetcgmanager.core.common.UuidIdGenerator
import com.billp.onepiecetcgmanager.data.inMemoryDatabase
import com.billp.onepiecetcgmanager.data.insertCards
import com.billp.onepiecetcgmanager.data.testCard
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.usecase.AddCardResult
import com.billp.onepiecetcgmanager.domain.usecase.AddCardToCollection
import com.billp.onepiecetcgmanager.domain.usecase.ChangeConditionResult
import com.billp.onepiecetcgmanager.domain.usecase.ChangeEntryCondition
import com.billp.onepiecetcgmanager.domain.usecase.RemoveCollectionEntry
import com.billp.onepiecetcgmanager.domain.usecase.SetCardFavorite
import com.billp.onepiecetcgmanager.domain.usecase.SetFavoriteResult
import com.billp.onepiecetcgmanager.domain.usecase.UpdateCollectionEntryQuantity
import com.billp.onepiecetcgmanager.domain.usecase.UpdateQuantityResult
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RoomCollectionRepositoryTest {

    private val database = inMemoryDatabase()
    private val catalog = RoomCardCatalogRepository(
        database.cardDao(),
        database.cardSetDao(),
        database.catalogVersionDao(),
    )
    private val collection = RoomCollectionRepository(database.collectionDao())
    private val transactions = RoomTransactionRunner(database)
    private val now = Instant.parse("2026-12-17T09:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    private val addCard = AddCardToCollection(catalog, collection, transactions, clock, UuidIdGenerator())
    private val updateQuantity = UpdateCollectionEntryQuantity(collection, transactions, clock)
    private val removeEntry = RemoveCollectionEntry(collection)
    private val changeCondition = ChangeEntryCondition(collection, transactions, clock)
    private val setFavorite = SetCardFavorite(collection, transactions, clock)

    private val zoro = testCard("en:OP01-001")
    private val zoroJapanese = testCard("jp:OP01-001")

    @Before
    fun setUp() = runTest {
        database.insertCards(zoro, zoroJapanese)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun entry(
        id: String,
        cardId: String = zoro.id,
        condition: CardCondition = CardCondition.UNKNOWN,
    ) = CollectionEntry(
        id = id,
        cardId = cardId,
        quantity = Quantity.ONE,
        condition = condition,
        dateAdded = now,
        updatedAt = now,
    )

    private suspend fun assertConstraintViolation(block: suspend () -> Unit) {
        try {
            block()
            fail("Expected a constraint violation")
        } catch (expected: SQLiteConstraintException) {
            // Expected.
        }
    }

    @Test
    fun entriesCanBeCreatedReadUpdatedAndDeleted() = runTest {
        val entry = entry("a")
        collection.insert(entry)
        assertEquals(entry, collection.getEntry("a"))
        assertEquals(entry, collection.findEntry(zoro.id, CardCondition.UNKNOWN))

        val updated = entry.copy(quantity = Quantity(4), isFavorite = true)
        collection.update(updated)
        assertEquals(updated, collection.getEntry("a"))

        assertTrue(collection.delete("a"))
        assertNull(collection.getEntry("a"))
        assertFalse(collection.delete("a"))
    }

    @Test
    fun theSameCardAndConditionCannotBeStoredTwice() = runTest {
        collection.insert(entry("a", condition = CardCondition.NEAR_MINT))

        assertConstraintViolation { collection.insert(entry("b", condition = CardCondition.NEAR_MINT)) }

        collection.insert(entry("c", condition = CardCondition.DAMAGED))
        collection.insert(entry("d", cardId = zoroJapanese.id, condition = CardCondition.NEAR_MINT))
    }

    @Test
    fun ownedQuantitiesAreSummedPerCardAcrossConditions() = runTest {
        collection.insert(entry("a", condition = CardCondition.NEAR_MINT).copy(quantity = Quantity(2)))
        collection.insert(entry("b", condition = CardCondition.DAMAGED).copy(quantity = Quantity(3)))
        collection.insert(entry("c", cardId = zoroJapanese.id))

        assertEquals(
            mapOf(zoro.id to 5, zoroJapanese.id to 1),
            collection.observeOwnedQuantities().first(),
        )
    }

    @Test
    fun entriesForACardAreOldestFirstAndFollowChanges() = runTest {
        val later = entry("b", condition = CardCondition.DAMAGED).copy(dateAdded = now.plusSeconds(60))
        val earlier = entry("a", condition = CardCondition.NEAR_MINT)
        collection.insert(later)
        collection.insert(earlier)
        collection.insert(entry("c", cardId = zoroJapanese.id))

        collection.observeEntriesForCard(zoro.id).test {
            assertEquals(listOf(earlier, later), awaitItem())

            collection.delete("a")
            assertEquals(listOf(later), awaitItem())
        }
        assertEquals(listOf(later), collection.getEntriesForCard(zoro.id))
        assertEquals(emptyList<CollectionEntry>(), collection.getEntriesForCard("en:OP01-999"))
    }

    @Test
    fun anEntryMustReferenceAnExistingCard() = runTest {
        assertConstraintViolation { collection.insert(entry("a", cardId = "en:missing")) }
    }

    @Test
    fun aCardReferencedByAnEntryCannotBeDeleted() = runTest {
        collection.insert(entry("a"))

        assertConstraintViolation {
            database.openHelper.writableDatabase.execSQL("DELETE FROM cards WHERE id = ?", arrayOf(zoro.id))
        }
        assertEquals(zoro, catalog.getCard(zoro.id))
    }

    @Test
    fun updatingAMissingEntryFails() = runTest {
        try {
            collection.update(entry("missing"))
            fail("Expected an IllegalStateException")
        } catch (expected: IllegalStateException) {
            // Expected.
        }
    }

    @Test
    fun upsertingCatalogCardsKeepsCollectionEntries() = runTest {
        collection.insert(entry("a"))

        database.insertCards(zoro.copy(name = "Renamed", isArchived = true))

        assertEquals(entry("a"), collection.getEntry("a"))
    }

    @Test
    fun useCasesApplyTheGroupingRuleAgainstTheDatabase() = runTest {
        val created = addCard(zoro.id, Quantity(2), CardCondition.NEAR_MINT) as AddCardResult.Created
        val incremented = addCard(zoro.id, Quantity(3), CardCondition.NEAR_MINT)

        assertEquals(
            AddCardResult.Incremented(created.entry.copy(quantity = Quantity(5))),
            incremented,
        )
        assertEquals(AddCardResult.CardNotFound, addCard("en:missing"))

        val updated = updateQuantity(created.entry.id, Quantity(1)) as UpdateQuantityResult.Updated
        assertEquals(Quantity(1), collection.getEntry(created.entry.id)?.quantity)
        assertEquals(updated.entry, collection.getEntry(created.entry.id))

        assertTrue(removeEntry(created.entry.id))
        assertNull(collection.findEntry(zoro.id, CardCondition.NEAR_MINT))
    }

    @Test
    fun changingTheConditionChangesOrMergesEntriesInTheDatabase() = runTest {
        val unassessed = (addCard(zoro.id, Quantity(2)) as AddCardResult.Created).entry
        val nearMint = (addCard(zoro.id, Quantity(3), CardCondition.NEAR_MINT) as AddCardResult.Created).entry

        val changed = changeCondition(unassessed.id, CardCondition.DAMAGED)
        assertEquals(
            ChangeConditionResult.Changed(unassessed.copy(condition = CardCondition.DAMAGED)),
            changed,
        )
        assertEquals(CardCondition.DAMAGED, collection.getEntry(unassessed.id)?.condition)

        val merged = changeCondition(unassessed.id, CardCondition.NEAR_MINT)
        val expected = nearMint.copy(quantity = Quantity(5))
        assertEquals(ChangeConditionResult.Merged(expected), merged)
        assertNull(collection.getEntry(unassessed.id))
        assertEquals(listOf(expected), collection.observeEntriesForCard(zoro.id).first())
    }

    @Test
    fun favoritesApplyToEveryEntryOfACardInTheDatabase() = runTest {
        addCard(zoro.id)
        addCard(zoroJapanese.id)

        assertEquals(SetFavoriteResult.Updated, setFavorite(zoro.id, isFavorite = true))
        val damaged = (addCard(zoro.id, condition = CardCondition.DAMAGED) as AddCardResult.Created).entry

        assertTrue(damaged.isFavorite)
        assertTrue(collection.getEntriesForCard(zoro.id).all { it.isFavorite })
        assertFalse(collection.getEntriesForCard(zoroJapanese.id).single().isFavorite)
    }

    @Test
    fun concurrentAddsOfTheSameCardAreGroupedIntoOneEntry() = runTest {
        (1..10).map { async { addCard(zoro.id) } }.awaitAll()

        assertEquals(Quantity(10), collection.findEntry(zoro.id, CardCondition.UNKNOWN)?.quantity)
    }

    @Test
    fun observedEntriesIncludeTheirCardsNewestFirst() = runTest {
        collection.observeEntries().test {
            assertEquals(emptyList<Any>(), awaitItem())

            collection.insert(entry("a"))
            assertEquals(listOf(zoro), awaitItem().map { it.card })

            collection.insert(entry("b", cardId = zoroJapanese.id).copy(dateAdded = now.plusSeconds(60)))
            assertEquals(listOf(zoroJapanese, zoro), awaitItem().map { it.card })

            collection.delete("a")
            assertEquals(listOf("b"), awaitItem().map { it.entry.id })
        }
    }
}
