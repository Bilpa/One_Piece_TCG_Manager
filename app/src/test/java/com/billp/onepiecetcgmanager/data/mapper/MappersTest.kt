package com.billp.onepiecetcgmanager.data.mapper

import com.billp.onepiecetcgmanager.data.local.entity.CardColorEntity
import com.billp.onepiecetcgmanager.data.repository.containsPattern
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.model.Rarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class MappersTest {

    private val card = Card(
        id = "jp:OP05-119_p1",
        cardNumber = "OP05-119",
        language = CardLanguage.JAPANESE,
        name = "モンキー・D・ルフィ",
        setId = "jp:550105",
        rarity = Rarity.Unknown("SuperParallel"),
        cardType = CardType.Unknown("Don"),
        colors = listOf(CardColor.Yellow, CardColor.Unknown("Rainbow"), CardColor.Red),
        cost = 10,
        power = 12000,
        counter = null,
        effectText = "Effect",
        imageUrl = "https://example.com/OP05-119_p1.png",
        isArchived = true,
    )

    @Test
    fun cardRoundTripsIncludingUnknownValuesAndColorOrder() {
        assertEquals(card, card.toEntity().toDomain())
    }

    @Test
    fun cardStoresSourceValues() {
        val entity = card.toEntity()

        assertEquals("JAPANESE", entity.card.language)
        assertEquals("SuperParallel", entity.card.rarity)
        assertEquals(listOf("Yellow", "Rainbow", "Red"), entity.colors.map { it.color })
        assertEquals(listOf(0, 1, 2), entity.colors.map { it.position })
    }

    @Test
    fun duplicateColorsAreStoredOnce() {
        val entity = card.copy(colors = listOf(CardColor.Red, CardColor.Red)).toEntity()

        assertEquals(listOf(CardColorEntity(card.id, "Red", 0)), entity.colors)
    }

    @Test
    fun colorsAreReadInPositionOrderWhateverTheRowOrder() {
        val entity = card.toEntity().let { it.copy(colors = it.colors.reversed()) }

        assertEquals(card.colors, entity.toDomain().colors)
    }

    @Test
    fun missingRarityAndTypeStayNull() {
        val plain = card.copy(rarity = null, cardType = null)

        assertEquals(plain, plain.toEntity().toDomain())
    }

    @Test
    fun setAndVersionRoundTrip() {
        val set = CardSet(id = "en:569101", language = CardLanguage.ENGLISH, code = "OP-01", name = "Romance Dawn")
        val version = CatalogVersion(CardLanguage.ENGLISH, Instant.parse("2026-12-01T03:00:00Z"))

        assertEquals(set, set.toEntity().toDomain())
        assertEquals(version, version.toEntity().toDomain())
    }

    @Test
    fun collectionEntryRoundTripsWithMillisecondTimestamps() {
        val entry = CollectionEntry(
            id = "entry-1",
            cardId = card.id,
            quantity = Quantity(3),
            condition = CardCondition.LIGHTLY_PLAYED,
            isFavorite = true,
            dateAdded = Instant.parse("2026-12-14T10:00:00.123Z"),
            updatedAt = Instant.parse("2026-12-15T11:30:00.456Z"),
        )

        assertEquals(entry, entry.toEntity().toDomain())
        assertEquals("LIGHTLY_PLAYED", entry.toEntity().condition)
    }

    @Test
    fun timestampsAreTruncatedToMilliseconds() {
        val entry = CollectionEntry(
            id = "entry-1",
            cardId = card.id,
            quantity = Quantity.ONE,
            dateAdded = Instant.parse("2026-12-14T10:00:00.123456789Z"),
            updatedAt = Instant.parse("2026-12-14T10:00:00.123456789Z"),
        )

        assertEquals(Instant.parse("2026-12-14T10:00:00.123Z"), entry.toEntity().toDomain().dateAdded)
    }

    @Test
    fun searchPatternMatchesTextLiterally() {
        assertNull(containsPattern("  "))
        assertEquals("%OP01%", containsPattern("OP01"))
        assertEquals("%100\\%\\_a\\\\b%", containsPattern("100%_a\\b"))
    }
}
