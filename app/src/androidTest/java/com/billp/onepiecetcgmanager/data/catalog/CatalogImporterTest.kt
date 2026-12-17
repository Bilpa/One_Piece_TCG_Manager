package com.billp.onepiecetcgmanager.data.catalog

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.billp.onepiecetcgmanager.data.inMemoryDatabase
import com.billp.onepiecetcgmanager.data.repository.RoomCardCatalogRepository
import com.billp.onepiecetcgmanager.data.repository.RoomCollectionRepository
import com.billp.onepiecetcgmanager.data.repository.RoomTransactionRunner
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.FileNotFoundException
import java.time.Instant

/** An in-memory snapshot in the Punk Records layout, built per test. */
private class FakeSnapshotSource : CatalogSnapshotSource {
    val files = mutableMapOf<String, String>()

    override suspend fun read(path: String): String = files[path] ?: throw FileNotFoundException(path)

    fun setSnapshot(
        folder: String,
        generatedAt: Long,
        packs: Map<String, List<String>>,
        version: String = "2.0",
        packsWithoutData: Set<String> = emptySet(),
    ) {
        files.keys.removeAll { it.startsWith("$folder/") }
        files["$folder/manifest.json"] =
            """{"generated_at":$generatedAt,"language":"$folder","version":"$version"}"""
        files["$folder/packs.json"] = packs.keys.joinToString(",", "{", "}") { id ->
            """"$id":{"id":"$id","raw_title":"Pack $id [OP-$id]"}"""
        }
        packs.filterKeys { it !in packsWithoutData }.forEach { (packId, cardIds) ->
            files["$folder/data/$packId.json"] = cardIds.joinToString(",", "[", "]") { cardId ->
                """{"id":"$cardId","pack_id":"$packId","name":"Card $cardId","rarity":"Common",""" +
                    """"category":"Character","colors":["Red","Green"],"cost":1,"power":1000,""" +
                    """"counter":1000,"effect":"Effect $packId","img_full_url":"https://example.com/$cardId.png"}"""
            }
        }
    }
}

@RunWith(AndroidJUnit4::class)
class CatalogImporterTest {

    private val database = inMemoryDatabase()
    private val source = FakeSnapshotSource()
    private val importer = CatalogImporter(
        source,
        database.cardDao(),
        database.cardSetDao(),
        database.catalogVersionDao(),
        RoomTransactionRunner(database),
        Dispatchers.IO,
    )
    private val catalog = RoomCardCatalogRepository(
        database.cardDao(),
        database.cardSetDao(),
        database.catalogVersionDao(),
    )
    private val collection = RoomCollectionRepository(database.collectionDao())

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun activeIds(language: CardLanguage) =
        catalog.observeCards(CardQuery(language = language)).first().map { it.id }

    @Test
    fun firstImportStoresCardsSetsAndVersion() = runTest {
        source.setSnapshot("english", 1000, mapOf("01" to listOf("OP01-001", "OP01-001_p1")))
        source.setSnapshot("japanese", 2000, mapOf("01" to listOf("OP01-001")))

        val english = importer.importSnapshot(CardLanguage.ENGLISH)
        val japanese = importer.importSnapshot(CardLanguage.JAPANESE)

        val englishVersion = CatalogVersion(CardLanguage.ENGLISH, Instant.ofEpochSecond(1000))
        assertEquals(CatalogImportResult.Imported(CardLanguage.ENGLISH, englishVersion, 2, 0), english)
        assertTrue(japanese is CatalogImportResult.Imported)
        assertEquals(englishVersion, catalog.installedVersion(CardLanguage.ENGLISH))

        val byNumber = catalog.observeCards(CardQuery(text = "OP01-001")).first()
        assertEquals(listOf("en:OP01-001", "en:OP01-001_p1", "jp:OP01-001"), byNumber.map { it.id })
        assertEquals("OP01-001", byNumber[1].cardNumber)
        assertEquals("en:01", byNumber[0].setId)
        assertEquals(listOf("OP-01"), catalog.observeSets(CardLanguage.ENGLISH).first().map { it.code })
    }

    @Test
    fun theSameOrAnOlderSnapshotIsNotImportedAgain() = runTest {
        source.setSnapshot("english", 1000, mapOf("01" to listOf("OP01-001")))
        importer.importSnapshot(CardLanguage.ENGLISH)
        val installed = CatalogVersion(CardLanguage.ENGLISH, Instant.ofEpochSecond(1000))

        assertEquals(
            CatalogImportResult.UpToDate(CardLanguage.ENGLISH, installed),
            importer.importSnapshot(CardLanguage.ENGLISH),
        )

        source.setSnapshot("english", 900, mapOf("01" to listOf("OP01-999")))
        assertEquals(
            CatalogImportResult.UpToDate(CardLanguage.ENGLISH, installed),
            importer.importSnapshot(CardLanguage.ENGLISH),
        )
        assertEquals(listOf("en:OP01-001"), activeIds(CardLanguage.ENGLISH))
    }

    @Test
    fun aNewerSnapshotArchivesRemovedCardsAndKeepsCollectionEntries() = runTest {
        source.setSnapshot("english", 1000, mapOf("01" to listOf("OP01-001", "OP01-002")))
        source.setSnapshot("japanese", 1000, mapOf("01" to listOf("OP01-002")))
        importer.importSnapshot(CardLanguage.ENGLISH)
        importer.importSnapshot(CardLanguage.JAPANESE)
        val owned = CollectionEntry(
            id = "entry-1",
            cardId = "en:OP01-002",
            quantity = Quantity(2),
            dateAdded = Instant.parse("2026-12-17T09:00:00Z"),
            updatedAt = Instant.parse("2026-12-17T09:00:00Z"),
        )
        collection.insert(owned)

        source.setSnapshot("english", 2000, mapOf("01" to listOf("OP01-001", "OP01-003")))
        val result = importer.importSnapshot(CardLanguage.ENGLISH) as CatalogImportResult.Imported

        assertEquals(1, result.archivedCount)
        assertEquals(listOf("en:OP01-001", "en:OP01-003"), activeIds(CardLanguage.ENGLISH))
        assertTrue(catalog.getCard("en:OP01-002")!!.isArchived)
        assertEquals(owned, collection.getEntry("entry-1"))
        assertEquals(listOf("jp:OP01-002"), activeIds(CardLanguage.JAPANESE))

        source.setSnapshot("english", 3000, mapOf("01" to listOf("OP01-001", "OP01-002", "OP01-003")))
        importer.importSnapshot(CardLanguage.ENGLISH)
        assertEquals(false, catalog.getCard("en:OP01-002")!!.isArchived)
    }

    @Test
    fun importsFromAGivenSourceInsteadOfTheBundledOne() = runTest {
        source.setSnapshot("english", 1000, mapOf("01" to listOf("OP01-001")))
        importer.importSnapshot(CardLanguage.ENGLISH)
        val downloaded = FakeSnapshotSource().apply {
            setSnapshot("english", 2000, mapOf("01" to listOf("OP01-001", "OP01-002")))
        }

        val result = importer.importSnapshot(CardLanguage.ENGLISH, downloaded)

        assertTrue(result is CatalogImportResult.Imported)
        assertEquals(listOf("en:OP01-001", "en:OP01-002"), activeIds(CardLanguage.ENGLISH))
        assertEquals(Instant.ofEpochSecond(2000), catalog.installedVersion(CardLanguage.ENGLISH)?.generatedAt)
        assertEquals(
            CatalogImportResult.UpToDate(
                CardLanguage.ENGLISH,
                CatalogVersion(CardLanguage.ENGLISH, Instant.ofEpochSecond(2000)),
            ),
            importer.importSnapshot(CardLanguage.ENGLISH),
        )
    }

    @Test
    fun anUnsupportedFormatChangesNothing() = runTest {
        source.setSnapshot("english", 1000, mapOf("01" to listOf("OP01-001")), version = "3.0")

        assertEquals(
            CatalogImportResult.UnsupportedFormat(CardLanguage.ENGLISH, "3.0"),
            importer.importSnapshot(CardLanguage.ENGLISH),
        )
        assertNull(catalog.installedVersion(CardLanguage.ENGLISH))
        assertEquals(emptyList<String>(), activeIds(CardLanguage.ENGLISH))
    }

    @Test
    fun duplicatesKeepTheLowestPackAndMissingPacksAreSkipped() = runTest {
        source.setSnapshot(
            "english",
            1000,
            mapOf(
                "200" to listOf("OP01-001_p1", "P-001"),
                "100" to listOf("OP01-001_p1"),
                "300" to listOf("OP01-777"),
            ),
            packsWithoutData = setOf("300"),
        )

        val result = importer.importSnapshot(CardLanguage.ENGLISH) as CatalogImportResult.Imported

        assertEquals(2, result.cardCount)
        assertEquals("Effect 100", catalog.getCard("en:OP01-001_p1")!!.effectText)
        assertEquals(3, catalog.observeSets(CardLanguage.ENGLISH).first().size)
    }

    @Test
    fun aBrokenSnapshotFailsWithoutChangingTheCatalog() = runTest {
        source.setSnapshot("english", 1000, mapOf("01" to listOf("OP01-001")))
        importer.importSnapshot(CardLanguage.ENGLISH)

        source.setSnapshot("english", 2000, mapOf("01" to listOf("OP01-002")))
        source.files["english/data/01.json"] = "[{not json"

        try {
            importer.importSnapshot(CardLanguage.ENGLISH)
            throw AssertionError("Expected the import to fail")
        } catch (expected: IllegalArgumentException) {
            // kotlinx.serialization reports malformed JSON as an IllegalArgumentException.
        }
        assertEquals(listOf("en:OP01-001"), activeIds(CardLanguage.ENGLISH))
        assertEquals(Instant.ofEpochSecond(1000), catalog.installedVersion(CardLanguage.ENGLISH)?.generatedAt)
    }
}
