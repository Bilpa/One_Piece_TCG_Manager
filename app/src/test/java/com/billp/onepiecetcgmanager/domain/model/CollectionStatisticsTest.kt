package com.billp.onepiecetcgmanager.domain.model

import com.billp.onepiecetcgmanager.domain.fake.testCard
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class CollectionStatisticsTest {

    private val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")
    private val threeCaptains = CardSet("en:569010", CardLanguage.ENGLISH, "ST-10", "The Three Captains")
    private val romanceDawnJapanese = CardSet("jp:550101", CardLanguage.JAPANESE, "OP-01", "ROMANCE DAWN")
    private val sets = listOf(threeCaptains, romanceDawn, romanceDawnJapanese)

    private val zoro = testCard(id = "en:OP01-001", colors = listOf(CardColor.Red), rarity = Rarity.Leader)
    private val zoroAltArt = testCard(id = "en:OP01-001_p1", colors = listOf(CardColor.Red), rarity = Rarity.Leader)
    private val law = testCard(
        id = "en:OP01-002",
        colors = listOf(CardColor.Green, CardColor.Red),
        rarity = Rarity.SuperRare,
    )
    // A reprint of an OP-01 card that belongs to ST-10.
    private val namiReprint = testCard(
        id = "en:OP01-016_p3",
        setId = threeCaptains.id,
        colors = listOf(CardColor.Unknown("Silver")),
        rarity = null,
    )
    private val zoroJapanese = testCard(
        id = "jp:OP01-001",
        setId = romanceDawnJapanese.id,
        colors = listOf(CardColor.Red),
        rarity = Rarity.Unknown("Mythic"),
    )

    private fun owned(card: Card, quantity: Int, condition: CardCondition = CardCondition.UNKNOWN) =
        CollectionEntryWithCard(
            entry = CollectionEntry(
                id = "${card.id}/$condition",
                cardId = card.id,
                quantity = Quantity(quantity),
                condition = condition,
                dateAdded = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
            card = card,
        )

    private val entries = listOf(
        owned(zoro, 2, CardCondition.NEAR_MINT),
        owned(zoro, 1, CardCondition.DAMAGED),
        owned(zoroAltArt, 1),
        owned(law, 3, CardCondition.NEAR_MINT),
        owned(namiReprint, 1, CardCondition.LIGHTLY_PLAYED),
        owned(zoroJapanese, 4),
    )

    private val counts = mapOf(romanceDawn.id to 121, threeCaptains.id to 19, romanceDawnJapanese.id to 121)

    private val statistics = entries.statistics(sets, counts)

    @Test
    fun summaryCoversTheWholeCollection() {
        assertEquals(CollectionSummary(distinctCards = 5, totalCopies = 12), statistics.summary)
    }

    @Test
    fun copiesAreCountedPerLanguageInLanguageOrder() {
        assertEquals(
            listOf(StatisticCount(CardLanguage.ENGLISH, 8), StatisticCount(CardLanguage.JAPANESE, 4)),
            statistics.byLanguage,
        )
    }

    @Test
    fun raritiesFollowTheRaritySortWithMissingRaritiesLast() {
        assertEquals(
            listOf<StatisticCount<Rarity?>>(
                StatisticCount(Rarity.SuperRare, 3),
                StatisticCount(Rarity.Leader, 4),
                StatisticCount(Rarity.Unknown("Mythic"), 4),
                StatisticCount(null, 1),
            ),
            statistics.byRarity,
        )
    }

    @Test
    fun aCardOfSeveralColorsCountsTowardEachAndUnknownColorsComeLast() {
        assertEquals(
            listOf(
                StatisticCount<CardColor>(CardColor.Red, 11),
                StatisticCount(CardColor.Green, 3),
                StatisticCount(CardColor.Unknown("Silver"), 1),
            ),
            statistics.byColor,
        )
    }

    @Test
    fun conditionsAreCountedPerEntryWithNotSpecifiedLast() {
        assertEquals(
            listOf(
                StatisticCount(CardCondition.NEAR_MINT, 5),
                StatisticCount(CardCondition.LIGHTLY_PLAYED, 1),
                StatisticCount(CardCondition.DAMAGED, 1),
                StatisticCount(CardCondition.UNKNOWN, 5),
            ),
            statistics.byCondition,
        )
    }

    @Test
    fun setCompletionCountsDistinctCardNumbersOfTheSetInCatalogOrder() {
        assertEquals(
            listOf(
                // The reprint counts for the set it belongs to, not for the original card's set.
                SetCompletion(threeCaptains, ownedCardNumbers = 1, totalCardNumbers = 19),
                // The alternate art and both conditions of OP01-001 count once, with OP01-002.
                SetCompletion(romanceDawn, ownedCardNumbers = 2, totalCardNumbers = 121),
                SetCompletion(romanceDawnJapanese, ownedCardNumbers = 1, totalCardNumbers = 121),
            ),
            statistics.sets,
        )
        assertEquals(2f / 121, statistics.sets[1].fraction)
    }

    @Test
    fun onlySetsWithOwnedCardsAreListed() {
        val englishOnly = listOf(owned(zoro, 1)).statistics(sets, counts)

        assertEquals(listOf(romanceDawn), englishOnly.sets.map { it.set })
    }

    @Test
    fun setCompletionNeverExceedsTheWholeSet() {
        val stale = entries.statistics(sets, mapOf(romanceDawn.id to 1))

        assertEquals(SetCompletion(romanceDawn, 2, 2), stale.sets.single { it.set == romanceDawn })
        assertEquals(SetCompletion(threeCaptains, 1, 1), stale.sets.single { it.set == threeCaptains })
    }

    @Test
    fun anEmptyCollectionHasEmptyStatistics() {
        val empty = emptyList<CollectionEntryWithCard>().statistics(sets, counts)

        assertEquals(CollectionSummary(0, 0), empty.summary)
        assertEquals(emptyList<SetCompletion>(), empty.sets)
        assertEquals(emptyList<StatisticCount<CardLanguage>>(), empty.byLanguage)
    }
}
