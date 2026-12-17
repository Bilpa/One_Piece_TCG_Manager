package com.billp.onepiecetcgmanager.domain.usecase

import app.cash.turbine.test
import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCollectionRepository
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardDetails
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ObserveCardDetailsTest {

    private val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")
    private val zoro = testCard(id = "en:OP01-001", setId = romanceDawn.id)
    private val law = testCard(id = "en:OP01-002", name = "Trafalgar Law", setId = "en:missing")
    private val nami = testCard(id = "en:OP01-016", name = "Nami", setId = null)

    private val catalog = FakeCardCatalogRepository(cards = listOf(zoro, law, nami), sets = listOf(romanceDawn))
    private val collection = FakeCollectionRepository(catalog)
    private val observeCardDetails = ObserveCardDetails(catalog, collection)

    private fun entry(id: String, cardId: String, condition: CardCondition, quantity: Int, addedSecond: Long) =
        CollectionEntry(
            id = id,
            cardId = cardId,
            quantity = Quantity(quantity),
            condition = condition,
            dateAdded = Instant.ofEpochSecond(addedSecond),
            updatedAt = Instant.ofEpochSecond(addedSecond),
        )

    @Test
    fun combinesTheCardItsSetAndItsEntries() = runTest {
        val damaged = entry("b", zoro.id, CardCondition.DAMAGED, 1, addedSecond = 2)
        val nearMint = entry("a", zoro.id, CardCondition.NEAR_MINT, 2, addedSecond = 1)
        collection.insert(damaged)
        collection.insert(nearMint)
        collection.insert(entry("c", law.id, CardCondition.UNKNOWN, 4, addedSecond = 3))

        val details = observeCardDetails(zoro.id).first()

        assertEquals(CardDetails(zoro, romanceDawn, listOf(nearMint, damaged)), details)
        assertEquals(3, details?.ownedQuantity)
    }

    @Test
    fun setIsNullWhenTheCardHasNoneOrItIsMissing() = runTest {
        assertNull(observeCardDetails(law.id).first()?.set)
        assertNull(observeCardDetails(nami.id).first()?.set)
    }

    @Test
    fun entryChangesAreEmitted() = runTest {
        observeCardDetails(zoro.id).test {
            assertEquals(0, awaitItem()?.ownedQuantity)

            collection.insert(entry("a", zoro.id, CardCondition.UNKNOWN, 2, addedSecond = 1))
            assertEquals(2, awaitItem()?.ownedQuantity)

            collection.delete("a")
            assertEquals(0, awaitItem()?.ownedQuantity)
        }
    }

    @Test
    fun unknownCardEmitsNullOnce() = runTest {
        observeCardDetails("en:missing").test {
            assertNull(awaitItem())
            awaitComplete()
        }
    }
}
