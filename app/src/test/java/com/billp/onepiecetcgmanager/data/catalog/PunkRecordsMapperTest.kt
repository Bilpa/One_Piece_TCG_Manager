package com.billp.onepiecetcgmanager.data.catalog

import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.Rarity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class PunkRecordsMapperTest {

    private val reader = PunkRecordsSnapshotReader(ResourceCatalogSnapshotSource())

    @Test
    fun cardIdsArePrefixedWithTheLanguage() {
        assertEquals("en:OP01-001_p1", PunkRecordsMapper.cardId(CardLanguage.ENGLISH, "OP01-001_p1"))
        assertEquals("jp:OP01-001", PunkRecordsMapper.cardId(CardLanguage.JAPANESE, "OP01-001"))
        assertEquals("jp:550101", PunkRecordsMapper.setId(CardLanguage.JAPANESE, "550101"))
    }

    @Test
    fun cardNumberDropsVariantSuffixes() {
        assertEquals("OP01-001", PunkRecordsMapper.cardNumber("OP01-001"))
        assertEquals("OP01-001", PunkRecordsMapper.cardNumber("OP01-001_p1"))
        assertEquals("OP01-001", PunkRecordsMapper.cardNumber("OP01-001_p12"))
        assertEquals("ST01-012", PunkRecordsMapper.cardNumber("ST01-012_r1"))
        assertEquals("P-001", PunkRecordsMapper.cardNumber("P-001"))
    }

    @Test
    fun setCodeIsTakenFromTheTitlesLastBrackets() {
        assertEquals("OP-01", PunkRecordsMapper.setCode("BOOSTER PACK -ROMANCE DAWN- [OP-01]"))
        assertEquals("OP14-EB04", PunkRecordsMapper.setCode("BOOSTER PACK -THE AZURE SEA'S SEVEN- [OP14-EB04]"))
        assertEquals("ST-01", PunkRecordsMapper.setCode("スタートデッキ 麦わらの一味【ST-01】"))
        assertEquals("OP-01", PunkRecordsMapper.setCode("  ブースターパック ROMANCE DAWN【OP-01】  "))
        assertNull(PunkRecordsMapper.setCode("Promotion card"))
        assertNull(PunkRecordsMapper.setCode("Title with [brackets] in the middle"))
    }

    @Test
    fun setsUseTheParsedTitleOrTheRawTitleWithoutCode() = runTest {
        val english = reader.readPacks(CardLanguage.ENGLISH).associateBy { it.id }
        val japanese = reader.readPacks(CardLanguage.JAPANESE).single()

        assertEquals(
            CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "ROMANCE DAWN"),
            PunkRecordsMapper.toCardSet(CardLanguage.ENGLISH, english.getValue("569101")),
        )
        assertEquals(
            CardSet("en:569114", CardLanguage.ENGLISH, "OP14-EB04", "BOOSTER PACK -THE AZURE SEA'S SEVEN-"),
            PunkRecordsMapper.toCardSet(CardLanguage.ENGLISH, english.getValue("569114")),
        )
        assertEquals(
            CardSet("en:569901", CardLanguage.ENGLISH, null, "Promotion card"),
            PunkRecordsMapper.toCardSet(CardLanguage.ENGLISH, english.getValue("569901")),
        )
        assertEquals(
            CardSet("jp:550101", CardLanguage.JAPANESE, "OP-01", "ブースターパック ROMANCE DAWN"),
            PunkRecordsMapper.toCardSet(CardLanguage.JAPANESE, japanese),
        )
    }

    @Test
    fun cardsAreMappedWithUnknownValuesKeptAndBlankTextDropped() = runTest {
        val law = reader.readPackCards(CardLanguage.ENGLISH, "569101")!!.single { it.id == "OP01-002" }

        val card = PunkRecordsMapper.toCard(CardLanguage.ENGLISH, law)

        assertEquals("en:OP01-002", card.id)
        assertEquals("OP01-002", card.cardNumber)
        assertEquals("en:569101", card.setId)
        assertEquals(Rarity.Unknown("SuperParallel"), card.rarity)
        assertEquals(CardType.Character, card.cardType)
        assertEquals(listOf(CardColor.Green, CardColor.Red), card.colors)
        assertEquals(1000, card.counter)
        assertNull(card.effectText)
        assertFalse(card.isArchived)
    }

    @Test
    fun manifestTimestampIsInSeconds() {
        val manifest = PunkRecordsManifestDto(generatedAt = 1796991181, language = "english", version = "2.0")

        assertEquals(
            CatalogVersion(CardLanguage.ENGLISH, Instant.ofEpochSecond(1796991181)),
            PunkRecordsMapper.toVersion(CardLanguage.ENGLISH, manifest),
        )
    }

    @Test
    fun onlyFormatMajorVersion2IsSupported() {
        assertTrue(PunkRecordsMapper.isSupportedFormat("2.0"))
        assertTrue(PunkRecordsMapper.isSupportedFormat("2.7"))
        assertTrue(PunkRecordsMapper.isSupportedFormat("2"))
        assertFalse(PunkRecordsMapper.isSupportedFormat("1.0"))
        assertFalse(PunkRecordsMapper.isSupportedFormat("3.0"))
        assertFalse(PunkRecordsMapper.isSupportedFormat("two"))
    }

    @Test
    fun duplicateIdsKeepTheCopyFromTheLowestPackId() = runTest {
        val cardsByPack = listOf("569901", "569114", "569101").associateWith {
            reader.readPackCards(CardLanguage.ENGLISH, it)!!
        }

        val merged = PunkRecordsMapper.mergePacks(cardsByPack)

        assertEquals(
            listOf("OP01-001", "OP01-001_p1", "OP01-002", "OP14-090", "P-001"),
            merged.cards.map { it.id },
        )
        assertEquals("569101", merged.cards.single { it.id == "OP01-001_p1" }.packId)
        assertEquals(listOf(DuplicateCard("OP01-001_p1", "569101", "569901")), merged.duplicates)
    }

    @Test
    fun packIdsAreComparedNumerically() {
        val card = PunkRecordsCardDto(id = "X-1", packId = "", name = "X")

        val merged = PunkRecordsMapper.mergePacks(
            mapOf("100" to listOf(card.copy(packId = "100")), "99" to listOf(card.copy(packId = "99"))),
        )

        assertEquals("99", merged.cards.single().packId)
    }
}
