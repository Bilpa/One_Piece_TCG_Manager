package com.billp.onepiecetcgmanager.data.images

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.billp.onepiecetcgmanager.data.inMemoryDatabase
import com.billp.onepiecetcgmanager.data.insertCards
import com.billp.onepiecetcgmanager.data.local.AppDatabase
import com.billp.onepiecetcgmanager.data.repository.RoomCollectionRepository
import com.billp.onepiecetcgmanager.data.testCard
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class SavedImageSyncWorkerTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val zoro = testCard(id = "en:OP01-001", imageUrl = "https://example.com/zoro.png")
    private val law = testCard(id = "en:OP01-047", name = "Trafalgar Law", imageUrl = "https://example.com/law.png")

    private lateinit var database: AppDatabase
    private lateinit var directory: File
    private lateinit var store: CardImageStore
    private val failingUrls = mutableSetOf<String>()

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        directory = context.cacheDir.resolve("saved-image-sync-worker-test").apply { deleteRecursively() }
        store = CardImageStore(directory, Dispatchers.IO)
    }

    @After
    fun tearDown() {
        database.close()
        directory.deleteRecursively()
    }

    private fun worker(): SavedImageSyncWorker {
        val downloader = object : ImageDownloader {
            override suspend fun download(url: String, destination: File) {
                if (url in failingUrls) throw IOException("No connection")
                destination.writeText("image of $url")
            }
        }
        val synchronizer = SavedImageSynchronizer(RoomCollectionRepository(database.collectionDao()), store, downloader)
        return TestListenableWorkerBuilder<SavedImageSyncWorker>(context)
            .setWorkerFactory(
                object : WorkerFactory() {
                    override fun createWorker(
                        appContext: Context,
                        workerClassName: String,
                        workerParameters: WorkerParameters,
                    ): ListenableWorker = SavedImageSyncWorker(appContext, workerParameters, synchronizer)
                },
            )
            .build()
    }

    private suspend fun own(vararg cardIds: String) {
        val repository = RoomCollectionRepository(database.collectionDao())
        cardIds.forEach { cardId ->
            repository.insert(
                CollectionEntry(
                    id = "entry-$cardId",
                    cardId = cardId,
                    quantity = Quantity(1),
                    dateAdded = Instant.EPOCH,
                    updatedAt = Instant.EPOCH,
                ),
            )
        }
    }

    @Test
    fun savesTheImagesOfOwnedCardsAndSucceeds() = runTest {
        database.insertCards(zoro, law)
        own(zoro.id, law.id)

        val result = worker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(setOf(zoro.id, law.id), store.savedCardIds())
        assertEquals("image of ${zoro.imageUrl}", store.savedFile(zoro.id)?.readText())
    }

    @Test
    fun asksToBeRetriedWhenADownloadFailed() = runTest {
        database.insertCards(zoro, law)
        own(zoro.id, law.id)
        failingUrls += zoro.imageUrl!!

        val result = worker().doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
        assertEquals(setOf(law.id), store.savedCardIds())
    }
}
