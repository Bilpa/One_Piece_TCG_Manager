package com.billp.onepiecetcgmanager.data.images

import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCollectionRepository
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.Instant

class SavedImageSynchronizerTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val zoro = testCard(id = "en:OP01-001", imageUrl = "https://example.com/zoro.png")
    private val law = testCard(id = "en:OP01-047", name = "Trafalgar Law", imageUrl = "https://example.com/law.png")
    private val noImage = testCard(id = "en:OP01-060", name = "Donquixote Doflamingo")

    private val catalog = FakeCardCatalogRepository(cards = listOf(zoro, law, noImage))
    private val collection = FakeCollectionRepository(catalog)
    private val downloader = FakeImageDownloader()

    private lateinit var store: CardImageStore
    private lateinit var synchronizer: SavedImageSynchronizer

    private fun TestScope.setUp() {
        store = CardImageStore(temporaryFolder.newFolder("card_images"), StandardTestDispatcher(testScheduler))
        synchronizer = SavedImageSynchronizer(collection, store, downloader)
    }

    private suspend fun own(card: Card, condition: CardCondition = CardCondition.UNKNOWN) {
        collection.insert(
            CollectionEntry(
                id = "${card.id}/$condition",
                cardId = card.id,
                quantity = Quantity(1),
                condition = condition,
                dateAdded = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
        )
    }

    @Test
    fun downloadsTheImagesOfOwnedCards() = runTest {
        setUp()
        own(zoro)
        own(law)

        val result = synchronizer.synchronize()

        assertEquals(SavedImageSyncResult(downloaded = 2, deleted = 0, failed = 0), result)
        assertEquals(setOf(zoro.id, law.id), store.savedCardIds())
        assertEquals("image of ${zoro.imageUrl}", store.savedFile(zoro.id)?.readText())
    }

    @Test
    fun downloadsOneImagePerCardOwnedInSeveralConditions() = runTest {
        setUp()
        own(zoro, CardCondition.NEAR_MINT)
        own(zoro, CardCondition.DAMAGED)

        synchronizer.synchronize()

        assertEquals(listOf(zoro.imageUrl), downloader.requestedUrls)
    }

    @Test
    fun skipsSavedImagesAndCardsWithoutAnImage() = runTest {
        setUp()
        own(zoro)
        own(noImage)
        synchronizer.synchronize()
        own(law)

        val result = synchronizer.synchronize()

        assertEquals(SavedImageSyncResult(downloaded = 1, deleted = 0, failed = 0), result)
        assertEquals(listOf(zoro.imageUrl, law.imageUrl), downloader.requestedUrls)
    }

    @Test
    fun deletesTheImagesOfCardsNoLongerOwned() = runTest {
        setUp()
        own(zoro)
        own(law)
        synchronizer.synchronize()
        collection.delete("${zoro.id}/${CardCondition.UNKNOWN}")

        val result = synchronizer.synchronize()

        assertEquals(SavedImageSyncResult(downloaded = 0, deleted = 1, failed = 0), result)
        assertEquals(setOf(law.id), store.savedCardIds())
    }

    @Test
    fun failedDownloadsAreReportedAndTheRestAreSaved() = runTest {
        setUp()
        own(zoro)
        own(law)
        downloader.failingUrls += zoro.imageUrl!!

        val result = synchronizer.synchronize()

        assertEquals(SavedImageSyncResult(downloaded = 1, deleted = 0, failed = 1), result)
        assertEquals(setOf(law.id), store.savedCardIds())
    }

    @Test
    fun failedDownloadsAreTriedAgainOnTheNextRun() = runTest {
        setUp()
        own(zoro)
        downloader.failingUrls += zoro.imageUrl!!
        synchronizer.synchronize()
        downloader.failingUrls.clear()

        val result = synchronizer.synchronize()

        assertEquals(SavedImageSyncResult(downloaded = 1, deleted = 0, failed = 0), result)
        assertEquals(setOf(zoro.id), store.savedCardIds())
    }

    /** Writes "image of <url>" for every URL, except the URLs in [failingUrls]. */
    private class FakeImageDownloader : ImageDownloader {
        val failingUrls = mutableSetOf<String>()
        val requestedUrls = mutableListOf<String>()

        override suspend fun download(url: String, destination: File) {
            requestedUrls += url
            if (url in failingUrls) throw IOException("No connection")
            destination.writeText("image of $url")
        }
    }
}
