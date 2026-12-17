package com.billp.onepiecetcgmanager.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RaritySortRankTest {

    @Test
    fun knownRaritiesSortFromCommonToPromo() {
        val ordered = listOf(
            Rarity.Common,
            Rarity.Uncommon,
            Rarity.Rare,
            Rarity.SuperRare,
            Rarity.SecretRare,
            Rarity.Special,
            Rarity.TreasureRare,
            Rarity.Leader,
            Rarity.Promo,
        )

        assertEquals(ordered, Rarity.knownValues().sortedBy { it.sortRank })
        assertEquals(ordered.indices.toList(), ordered.map { it.sortRank })
    }

    @Test
    fun unknownRaritiesSortAfterEveryKnownRarity() {
        val unknown = Rarity.Unknown("Mythic")

        assertEquals(Rarity.UNKNOWN_SORT_RANK, unknown.sortRank)
        Rarity.knownValues().forEach { known -> assert(known.sortRank < unknown.sortRank) }
    }
}
