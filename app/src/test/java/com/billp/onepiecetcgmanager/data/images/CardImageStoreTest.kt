package com.billp.onepiecetcgmanager.data.images

import com.billp.onepiecetcgmanager.domain.fake.testCard
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class CardImageStoreTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val directory: File by lazy { temporaryFolder.newFolder("card_images") }

    private fun TestScope.store() = CardImageStore(directory, StandardTestDispatcher(testScheduler))

    @Test
    fun savedCardIdsReadsTheFolderAndRemovesInterruptedDownloads() = runTest {
        directory.resolve("en%3AOP01-001").writeText("zoro")
        directory.resolve("jp%3AOP01-001_p1").writeText("zoro alt")
        val partial = directory.resolve("download123.part").apply { writeText("half") }

        assertEquals(setOf("en:OP01-001", "jp:OP01-001_p1"), store().savedCardIds())
        assertFalse(partial.exists())
    }

    @Test
    fun savedFileIsOnlyKnownAfterTheFolderHasBeenRead() = runTest {
        directory.resolve("en%3AOP01-001").writeText("zoro")
        val store = store()

        assertNull(store.savedFile("en:OP01-001"))
        store.savedCardIds()

        assertEquals("zoro", store.savedFile("en:OP01-001")?.readText())
        assertNull(store.savedFile("en:OP01-002"))
    }

    @Test
    fun saveKeepsTheWrittenImage() = runTest {
        val store = store()

        store.save("en:OP01-001") { it.writeText("zoro") }

        assertEquals(setOf("en:OP01-001"), store.savedCardIds())
        assertEquals("zoro", store.savedFile("en:OP01-001")?.readText())
        assertEquals(listOf("en%3AOP01-001"), directory.list()?.toList())
    }

    @Test
    fun saveReplacesAnEarlierImage() = runTest {
        val store = store()
        store.save("en:OP01-001") { it.writeText("old") }

        store.save("en:OP01-001") { it.writeText("new") }

        assertEquals("new", store.savedFile("en:OP01-001")?.readText())
    }

    @Test
    fun failedSaveLeavesNothingBehind() = runTest {
        val store = store()

        try {
            store.save("en:OP01-001") {
                it.writeText("half")
                throw IOException("Connection lost")
            }
            fail("Expected the failure to be rethrown")
        } catch (_: IOException) {
        }

        assertTrue(store.savedCardIds().isEmpty())
        assertNull(store.savedFile("en:OP01-001"))
        assertEquals(emptyList<String>(), directory.list()?.toList())
    }

    @Test
    fun deleteRemovesTheImage() = runTest {
        val store = store()
        store.save("en:OP01-001") { it.writeText("zoro") }
        store.save("en:OP01-002") { it.writeText("law") }

        store.delete("en:OP01-001")

        assertEquals(setOf("en:OP01-002"), store.savedCardIds())
        assertNull(store.savedFile("en:OP01-001"))
        assertEquals(listOf("en%3AOP01-002"), directory.list()?.toList())
    }

    @Test
    fun imageModelPrefersTheSavedImageOverTheUrl() = runTest {
        val store = store()
        val zoro = testCard(id = "en:OP01-001", imageUrl = "https://example.com/zoro.png")
        val law = testCard(id = "en:OP01-047", imageUrl = "https://example.com/law.png")
        store.save(zoro.id) { it.writeText("zoro") }

        assertEquals(directory.resolve("en%3AOP01-001"), store.imageModel(zoro))
        assertEquals("https://example.com/law.png", store.imageModel(law))
        assertNull(store.imageModel(testCard(id = "en:OP01-060")))
    }
}
