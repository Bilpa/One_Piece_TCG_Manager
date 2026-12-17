package com.billp.onepiecetcgmanager.data.images

import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCollectionRepository
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant

class SavedImageSyncSchedulerTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val zoro = testCard(id = "en:OP01-001")
    private val law = testCard(id = "en:OP01-047", name = "Trafalgar Law")

    private val collection = FakeCollectionRepository(FakeCardCatalogRepository(cards = listOf(zoro, law)))
    private var requests = 0

    private fun entry(card: Card, condition: CardCondition = CardCondition.UNKNOWN, quantity: Int = 1) =
        CollectionEntry(
            id = "${card.id}/$condition",
            cardId = card.id,
            quantity = Quantity(quantity),
            condition = condition,
            dateAdded = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
        )

    /** Starts the scheduler in the background of the test and returns its image store. */
    private fun TestScope.startScheduler(directory: File = temporaryFolder.newFolder()): CardImageStore {
        val store = CardImageStore(directory, StandardTestDispatcher(testScheduler))
        val scheduler = SavedImageSyncScheduler(collection, store) { requests++ }
        backgroundScope.launch { scheduler.keepImagesInSync() }
        runCurrent()
        return store
    }

    @Test
    fun requestsASynchronizationAtStart() = runTest {
        startScheduler()

        assertEquals(1, requests)
    }

    @Test
    fun readsTheSavedImagesAtStart() = runTest {
        val directory = temporaryFolder.newFolder().apply { resolve("en%3AOP01-001").writeText("zoro") }

        val store = startScheduler(directory)

        assertNotNull(store.savedFile(zoro.id))
    }

    @Test
    fun requestsASynchronizationWhenACardIsAddedOrLeavesTheCollection() = runTest {
        startScheduler()

        collection.insert(entry(zoro))
        runCurrent()
        assertEquals(2, requests)

        collection.delete(entry(zoro).id)
        runCurrent()
        assertEquals(3, requests)
    }

    @Test
    fun ignoresChangesThatKeepTheSameCards() = runTest {
        collection.insert(entry(zoro))
        startScheduler()

        collection.update(entry(zoro, quantity = 3))
        collection.insert(entry(zoro, CardCondition.DAMAGED))
        runCurrent()

        assertEquals(1, requests)
    }
}
