package com.billp.onepiecetcgmanager.domain.usecase

import app.cash.turbine.test
import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCollectionRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeTransactionRunner
import com.billp.onepiecetcgmanager.domain.fake.MutableClock
import com.billp.onepiecetcgmanager.domain.fake.SequentialIdGenerator
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.CollectionQuery
import com.billp.onepiecetcgmanager.domain.model.CollectionSummary
import com.billp.onepiecetcgmanager.domain.model.Quantity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CollectionUseCasesTest {

    private val zoro = testCard(id = "en:OP01-001")
    private val zoroAltArt = testCard(id = "en:OP01-001_p1")
    private val zoroJapanese = testCard(id = "jp:OP01-001", setId = "jp:550101")
    private val archivedCard = testCard(id = "en:OP01-002", name = "Trafalgar Law", isArchived = true)

    private val catalog =
        FakeCardCatalogRepository(cards = listOf(zoro, zoroAltArt, zoroJapanese, archivedCard))
    private val collection = FakeCollectionRepository(catalog)
    private val transactions = FakeTransactionRunner()
    private val clock = MutableClock()

    private val addCard =
        AddCardToCollection(catalog, collection, transactions, clock, SequentialIdGenerator())
    private val updateQuantity = UpdateCollectionEntryQuantity(collection, transactions, clock)
    private val removeEntry = RemoveCollectionEntry(collection)
    private val changeCondition = ChangeEntryCondition(collection, transactions, clock)
    private val setFavorite = SetCardFavorite(collection, transactions, clock)
    private val observeCollection = ObserveCollection(collection)

    @Test
    fun addingANewCardCreatesAnEntryWithDefaults() = runTest {
        val result = addCard(zoro.id)

        val expected = CollectionEntry(
            id = "entry-1",
            cardId = zoro.id,
            quantity = Quantity.ONE,
            condition = CardCondition.UNKNOWN,
            isFavorite = false,
            dateAdded = clock.now,
            updatedAt = clock.now,
        )
        assertEquals(AddCardResult.Created(expected), result)
        assertEquals(listOf(expected), collection.entries)
    }

    @Test
    fun addingTheSameCardAndConditionIncreasesQuantityInsteadOfDuplicating() = runTest {
        addCard(zoro.id, Quantity(2), CardCondition.NEAR_MINT)
        val added = clock.now
        clock.now = Instant.parse("2026-12-15T08:30:00Z")

        val result = addCard(zoro.id, Quantity(3), CardCondition.NEAR_MINT)

        val entry = collection.entries.single()
        assertEquals(AddCardResult.Incremented(entry), result)
        assertEquals(Quantity(5), entry.quantity)
        assertEquals(added, entry.dateAdded)
        assertEquals(clock.now, entry.updatedAt)
    }

    @Test
    fun differentConditionsBecomeSeparateEntries() = runTest {
        addCard(zoro.id, condition = CardCondition.NEAR_MINT)
        addCard(zoro.id, condition = CardCondition.DAMAGED)
        addCard(zoro.id)

        assertEquals(
            setOf(CardCondition.NEAR_MINT, CardCondition.DAMAGED, CardCondition.UNKNOWN),
            collection.entries.map { it.condition }.toSet(),
        )
    }

    @Test
    fun differentPrintingsOfTheSameCardNumberBecomeSeparateEntries() = runTest {
        addCard(zoro.id)
        addCard(zoroAltArt.id)
        addCard(zoroJapanese.id)

        assertEquals(
            listOf(zoro.id, zoroAltArt.id, zoroJapanese.id),
            collection.entries.map { it.cardId },
        )
    }

    @Test
    fun addingAnUnknownCardFailsWithoutCreatingAnEntry() = runTest {
        val result = addCard("en:OP99-999")

        assertEquals(AddCardResult.CardNotFound, result)
        assertTrue(collection.entries.isEmpty())
    }

    @Test
    fun archivedCardsCanStillBeAdded() = runTest {
        val result = addCard(archivedCard.id)

        assertTrue(result is AddCardResult.Created)
    }

    @Test
    fun updatingQuantitySetsItAndTouchesUpdatedAt() = runTest {
        addCard(zoro.id, Quantity(4))
        clock.now = Instant.parse("2026-12-16T12:00:00Z")

        val result = updateQuantity("entry-1", Quantity(1))

        val entry = collection.entries.single()
        assertEquals(UpdateQuantityResult.Updated(entry), result)
        assertEquals(Quantity(1), entry.quantity)
        assertEquals(clock.now, entry.updatedAt)
    }

    @Test
    fun updatingToTheSameQuantityLeavesTheEntryUnchanged() = runTest {
        addCard(zoro.id, Quantity(2))
        val before = collection.entries.single()
        clock.now = Instant.parse("2026-12-16T12:00:00Z")

        updateQuantity(before.id, Quantity(2))

        assertEquals(before, collection.entries.single())
    }

    @Test
    fun updatingAMissingEntryReportsNotFound() = runTest {
        assertEquals(UpdateQuantityResult.EntryNotFound, updateQuantity("missing", Quantity(2)))
    }

    @Test
    fun removingAnEntryDeletesOnlyThatEntryAndKeepsTheCard() = runTest {
        addCard(zoro.id, condition = CardCondition.NEAR_MINT)
        addCard(zoro.id, condition = CardCondition.DAMAGED)

        assertTrue(removeEntry("entry-1"))

        assertEquals(listOf("entry-2"), collection.entries.map { it.id })
        assertEquals(zoro, catalog.getCard(zoro.id))
    }

    @Test
    fun removingAMissingEntryReturnsFalse() = runTest {
        assertFalse(removeEntry("missing"))
    }

    @Test
    fun changingTheConditionKeepsTheEntryAndTouchesUpdatedAt() = runTest {
        addCard(zoro.id, Quantity(2))
        val added = clock.now
        clock.now = Instant.parse("2026-12-16T12:00:00Z")

        val result = changeCondition("entry-1", CardCondition.LIGHTLY_PLAYED)

        val entry = collection.entries.single()
        assertEquals(ChangeConditionResult.Changed(entry), result)
        assertEquals("entry-1", entry.id)
        assertEquals(CardCondition.LIGHTLY_PLAYED, entry.condition)
        assertEquals(Quantity(2), entry.quantity)
        assertEquals(added, entry.dateAdded)
        assertEquals(clock.now, entry.updatedAt)
    }

    @Test
    fun changingToTheSameConditionLeavesTheEntryUnchanged() = runTest {
        addCard(zoro.id, condition = CardCondition.NEAR_MINT)
        val before = collection.entries.single()
        clock.now = Instant.parse("2026-12-16T12:00:00Z")

        val result = changeCondition(before.id, CardCondition.NEAR_MINT)

        assertEquals(ChangeConditionResult.Changed(before), result)
        assertEquals(before, collection.entries.single())
    }

    @Test
    fun changingToAConditionAlreadyOwnedMergesTheCopiesIntoThatEntry() = runTest {
        addCard(zoro.id, Quantity(2))
        clock.now = Instant.parse("2026-12-15T08:00:00Z")
        addCard(zoro.id, Quantity(3), CardCondition.NEAR_MINT)
        clock.now = Instant.parse("2026-12-16T12:00:00Z")

        val result = changeCondition("entry-1", CardCondition.NEAR_MINT)

        val merged = collection.entries.single()
        assertEquals(ChangeConditionResult.Merged(merged), result)
        assertEquals("entry-2", merged.id)
        assertEquals(CardCondition.NEAR_MINT, merged.condition)
        assertEquals(Quantity(5), merged.quantity)
        // The copies have been owned since the older entry was added.
        assertEquals(Instant.parse("2026-12-14T10:00:00Z"), merged.dateAdded)
        assertEquals(clock.now, merged.updatedAt)
    }

    @Test
    fun mergingKeepsTheFavoriteOfEitherEntry() = runTest {
        addCard(zoro.id)
        addCard(zoro.id, condition = CardCondition.NEAR_MINT)
        collection.update(collection.entries.first { it.id == "entry-1" }.copy(isFavorite = true))

        changeCondition("entry-1", CardCondition.NEAR_MINT)

        assertTrue(collection.entries.single().isFavorite)
    }

    @Test
    fun changingTheConditionOnlyMergesEntriesOfTheSameCard() = runTest {
        addCard(zoro.id)
        addCard(zoroAltArt.id, condition = CardCondition.NEAR_MINT)

        val result = changeCondition("entry-1", CardCondition.NEAR_MINT)

        assertTrue(result is ChangeConditionResult.Changed)
        assertEquals(2, collection.entries.size)
    }

    @Test
    fun changingTheConditionOfAMissingEntryReportsNotFound() = runTest {
        assertEquals(
            ChangeConditionResult.EntryNotFound,
            changeCondition("missing", CardCondition.DAMAGED),
        )
    }

    @Test
    fun favoritingACardMarksEveryEntryOfThatCardOnly() = runTest {
        addCard(zoro.id)
        addCard(zoro.id, condition = CardCondition.NEAR_MINT)
        addCard(zoroAltArt.id)
        clock.now = Instant.parse("2026-12-16T12:00:00Z")

        val result = setFavorite(zoro.id, isFavorite = true)

        assertEquals(SetFavoriteResult.Updated, result)
        val (zoroEntries, others) = collection.entries.partition { it.cardId == zoro.id }
        assertTrue(zoroEntries.all { it.isFavorite && it.updatedAt == clock.now })
        assertFalse(others.single().isFavorite)
    }

    @Test
    fun unfavoritingACardClearsEveryEntry() = runTest {
        addCard(zoro.id)
        addCard(zoro.id, condition = CardCondition.NEAR_MINT)
        setFavorite(zoro.id, isFavorite = true)

        setFavorite(zoro.id, isFavorite = false)

        assertTrue(collection.entries.none { it.isFavorite })
    }

    @Test
    fun favoritingLeavesEntriesThatAlreadyMatchUntouched() = runTest {
        addCard(zoro.id)
        setFavorite(zoro.id, isFavorite = true)
        val before = collection.entries.single()
        clock.now = Instant.parse("2026-12-16T12:00:00Z")

        setFavorite(zoro.id, isFavorite = true)

        assertEquals(before, collection.entries.single())
    }

    @Test
    fun favoritingACardThatIsNotOwnedReportsNotOwned() = runTest {
        assertEquals(SetFavoriteResult.NotOwned, setFavorite(zoro.id, isFavorite = true))
        assertTrue(collection.entries.isEmpty())
    }

    @Test
    fun copiesAddedInAnotherConditionInheritTheCardsFavorite() = runTest {
        addCard(zoro.id)
        setFavorite(zoro.id, isFavorite = true)

        addCard(zoro.id, condition = CardCondition.DAMAGED)
        addCard(zoroAltArt.id)

        assertTrue(collection.entries.filter { it.cardId == zoro.id }.all { it.isFavorite })
        assertFalse(collection.entries.single { it.cardId == zoroAltArt.id }.isFavorite)
    }

    @Test
    fun observedCollectionFollowsChangesNewestFirst() = runTest {
        observeCollection().test {
            assertTrue(awaitItem().entries.isEmpty())

            addCard(zoro.id)
            assertEquals(listOf(zoro), awaitItem().entries.map { it.card })

            clock.now = Instant.parse("2026-12-15T00:00:00Z")
            addCard(zoroJapanese.id)
            assertEquals(listOf(zoroJapanese, zoro), awaitItem().entries.map { it.card })

            removeEntry("entry-1")
            assertEquals(listOf(zoroJapanese), awaitItem().entries.map { it.card })
        }
    }

    @Test
    fun observedCollectionFiltersEntriesButSummarizesTheWholeCollection() = runTest {
        addCard(zoro.id, Quantity(2))
        addCard(zoroJapanese.id)

        val view = observeCollection(CollectionQuery(language = CardLanguage.JAPANESE)).first()

        assertEquals(listOf(zoroJapanese), view.entries.map { it.card })
        assertEquals(CollectionSummary(distinctCards = 2, totalCopies = 3), view.summary)
    }
}
