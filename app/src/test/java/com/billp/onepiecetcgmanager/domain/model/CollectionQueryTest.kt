package com.billp.onepiecetcgmanager.domain.model

import com.billp.onepiecetcgmanager.domain.fake.testCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CollectionQueryTest {

    private val zoro = testCard(id = "en:OP01-001", name = "Roronoa Zoro", rarity = Rarity.Leader)
    private val law = testCard(
        id = "en:OP01-002",
        name = "Trafalgar Law",
        rarity = Rarity.SuperRare,
        cardType = CardType.Character,
        colors = listOf(CardColor.Green, CardColor.Red),
    )
    private val nami = testCard(
        id = "en:ST01-007",
        name = "nami",
        setId = "en:569001",
        rarity = Rarity.Unknown("Mythic"),
        cardType = CardType.Character,
        colors = listOf(CardColor.Blue),
    )
    private val zoroJapanese = testCard(id = "jp:OP01-001", name = "ロロノア・ゾロ", setId = "jp:550101", rarity = null)

    private fun owned(
        card: Card,
        addedSecond: Long,
        quantity: Int = 1,
        condition: CardCondition = CardCondition.UNKNOWN,
        isFavorite: Boolean = false,
    ) =
        CollectionEntryWithCard(
            entry = CollectionEntry(
                id = "${card.id}/$condition",
                cardId = card.id,
                quantity = Quantity(quantity),
                condition = condition,
                isFavorite = isFavorite,
                dateAdded = Instant.ofEpochSecond(addedSecond),
                updatedAt = Instant.ofEpochSecond(addedSecond),
            ),
            card = card,
        )

    private val zoroOwned = owned(zoro, addedSecond = 1, quantity = 2)
    private val zoroDamaged = owned(zoro, addedSecond = 5, condition = CardCondition.DAMAGED)
    private val lawOwned = owned(law, addedSecond = 3, condition = CardCondition.NEAR_MINT, isFavorite = true)
    private val namiOwned = owned(nami, addedSecond = 2)
    private val zoroJapaneseOwned = owned(zoroJapanese, addedSecond = 4, quantity = 3)
    private val all = listOf(zoroOwned, zoroDamaged, lawOwned, namiOwned, zoroJapaneseOwned)

    private fun ids(query: CollectionQuery) = all.filterAndSort(query).map { it.entry.id }

    @Test
    fun defaultOrderIsNewestFirst() {
        assertEquals(
            listOf(zoroDamaged, zoroJapaneseOwned, lawOwned, namiOwned, zoroOwned).map { it.entry.id },
            ids(CollectionQuery()),
        )
    }

    @Test
    fun textMatchesNameOrNumberIgnoringCaseAndSpaces() {
        assertEquals(listOf(lawOwned.entry.id), ids(CollectionQuery(text = "  LAW ")))
        assertEquals(listOf(namiOwned.entry.id), ids(CollectionQuery(text = "st01")))
        assertEquals(listOf(zoroJapaneseOwned.entry.id), ids(CollectionQuery(text = "ゾロ")))
    }

    @Test
    fun filtersCombine() {
        assertEquals(
            listOf(zoroJapaneseOwned.entry.id),
            ids(CollectionQuery(language = CardLanguage.JAPANESE)),
        )
        assertEquals(listOf(namiOwned.entry.id), ids(CollectionQuery(setId = "en:569001")))
        assertEquals(
            listOf(lawOwned.entry.id),
            ids(CollectionQuery(colors = setOf(CardColor.Green), cardTypes = setOf(CardType.Character))),
        )
        assertEquals(
            listOf(lawOwned.entry.id, namiOwned.entry.id),
            ids(CollectionQuery(rarities = setOf(Rarity.SuperRare, Rarity.Unknown("Mythic")), sort = CollectionSort.NUMBER)),
        )
    }

    @Test
    fun favoritesOnlyKeepsFavoriteEntries() {
        assertEquals(listOf(lawOwned.entry.id), ids(CollectionQuery(favoritesOnly = true)))
    }

    @Test
    fun conditionFilterMatchesTheEntrysCondition() {
        assertEquals(listOf(zoroDamaged.entry.id), ids(CollectionQuery(conditions = setOf(CardCondition.DAMAGED))))
        assertEquals(
            listOf(zoroDamaged.entry.id, lawOwned.entry.id),
            ids(CollectionQuery(conditions = setOf(CardCondition.DAMAGED, CardCondition.NEAR_MINT))),
        )
        // "Not specified" is a choice of its own.
        assertEquals(
            listOf(zoroJapaneseOwned.entry.id, namiOwned.entry.id, zoroOwned.entry.id),
            ids(CollectionQuery(conditions = setOf(CardCondition.UNKNOWN))),
        )
        assertEquals(
            emptyList<String>(),
            ids(CollectionQuery(conditions = setOf(CardCondition.DAMAGED), favoritesOnly = true)),
        )
    }

    @Test
    fun numberSortBreaksTiesByCardIdThenCondition() {
        assertEquals(
            listOf(zoroDamaged, zoroOwned, zoroJapaneseOwned, lawOwned, namiOwned).map { it.entry.id },
            ids(CollectionQuery(sort = CollectionSort.NUMBER)),
        )
    }

    @Test
    fun nameSortIgnoresCase() {
        assertEquals(
            listOf(namiOwned, zoroDamaged, zoroOwned, lawOwned, zoroJapaneseOwned).map { it.entry.id },
            ids(CollectionQuery(sort = CollectionSort.NAME)),
        )
    }

    @Test
    fun raritySortPutsUnknownAndMissingRaritiesLast() {
        assertEquals(
            listOf(lawOwned, zoroDamaged, zoroOwned, zoroJapaneseOwned, namiOwned).map { it.entry.id },
            ids(CollectionQuery(sort = CollectionSort.RARITY)),
        )
    }

    @Test
    fun summaryCountsDistinctCardsAndAllCopies() {
        assertEquals(CollectionSummary(distinctCards = 4, totalCopies = 8), all.summarize())
        assertFalse(all.summarize().isEmpty)
        assertTrue(emptyList<CollectionEntryWithCard>().summarize().isEmpty)
    }
}
