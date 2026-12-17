package com.billp.onepiecetcgmanager.data.catalog

import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.FileNotFoundException

/** Reads the fixture snapshot in `src/test/resources/punkrecords/`. */
class ResourceCatalogSnapshotSource : CatalogSnapshotSource {
    override suspend fun read(path: String): String =
        javaClass.classLoader!!.getResourceAsStream("punkrecords/$path")
            ?.bufferedReader()
            ?.use { it.readText() }
            ?: throw FileNotFoundException(path)
}

class PunkRecordsSnapshotReaderTest {

    private val reader = PunkRecordsSnapshotReader(ResourceCatalogSnapshotSource())

    @Test
    fun manifestIsParsed() = runTest {
        assertEquals(
            PunkRecordsManifestDto(generatedAt = 1796991181, language = "english", version = "2.0"),
            reader.readManifest(CardLanguage.ENGLISH),
        )
        assertEquals("japanese", reader.readManifest(CardLanguage.JAPANESE).language)
    }

    @Test
    fun packsAreParsedAndOrderedById() = runTest {
        val packs = reader.readPacks(CardLanguage.ENGLISH)

        assertEquals(listOf("569101", "569114", "569901", "569999"), packs.map { it.id })
        assertEquals(PunkRecordsTitlePartsDto("OP-01", "BOOSTER PACK", "ROMANCE DAWN"), packs[0].titleParts)
    }

    @Test
    fun cardsAreParsedIgnoringUnknownFields() = runTest {
        val cards = reader.readPackCards(CardLanguage.ENGLISH, "569101")!!

        assertEquals(listOf("OP01-001", "OP01-001_p1", "OP01-002"), cards.map { it.id })
        assertEquals(
            PunkRecordsCardDto(
                id = "OP01-002",
                packId = "569101",
                name = "Trafalgar Law",
                rarity = "SuperParallel",
                category = "Character",
                colors = listOf("Green", "Red"),
                cost = 3,
                power = 4000,
                counter = 1000,
                effect = "",
                imageUrl = "https://example.com/OP01-002.png",
            ),
            cards[2],
        )
    }

    @Test
    fun japaneseCardsAreParsed() = runTest {
        val card = reader.readPackCards(CardLanguage.JAPANESE, "550101")!!.single()

        assertEquals("ロロノア・ゾロ", card.name)
        assertEquals("OP01-001_p2", card.id)
    }

    @Test
    fun aPackWithoutDataFileReadsAsNull() = runTest {
        assertNull(reader.readPackCards(CardLanguage.ENGLISH, "569999"))
    }
}
