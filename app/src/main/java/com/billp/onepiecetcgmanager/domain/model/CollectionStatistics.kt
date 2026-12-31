package com.billp.onepiecetcgmanager.domain.model

/** One group of a breakdown and the owned copies in it. */
data class StatisticCount<T>(val value: T, val copies: Int)

/**
 * How much of a set is owned, in distinct card numbers: every printing of one number in the set,
 * alternate arts included, counts once, and owning any of them counts the number.
 */
data class SetCompletion(
    val set: CardSet,
    val ownedCardNumbers: Int,
    val totalCardNumbers: Int,
) {
    /** Owned share from 0 to 1. */
    val fraction: Float
        get() = if (totalCardNumbers == 0) 0f else ownedCardNumbers.toFloat() / totalCardNumbers
}

/**
 * Totals and breakdowns of the whole collection. Breakdowns count copies, leave out empty groups
 * and keep a fixed order; a card of several colors counts toward each of them.
 *
 * @property byRarity In rarity sort order; null for cards without a rarity, at the end.
 * @property sets Only sets the user owns cards from, in the catalog's set order.
 */
data class CollectionStatistics(
    val summary: CollectionSummary,
    val byLanguage: List<StatisticCount<CardLanguage>>,
    val byRarity: List<StatisticCount<Rarity?>>,
    val byColor: List<StatisticCount<CardColor>>,
    val byCondition: List<StatisticCount<CardCondition>>,
    val sets: List<SetCompletion>,
)

/**
 * The statistics of these entries.
 *
 * @param sets Catalog sets in display order; owned cards of sets not listed are left out of set
 * completion.
 * @param setCardNumberCounts Distinct card numbers per set ID in the catalog.
 */
fun List<CollectionEntryWithCard>.statistics(
    sets: List<CardSet>,
    setCardNumberCounts: Map<String, Int>,
): CollectionStatistics {
    val ownedNumbersBySet = filter { it.card.setId != null }
        .groupBy { it.card.setId }
        .mapValues { (_, entries) -> entries.map { it.card.cardNumber }.distinct().size }
    return CollectionStatistics(
        summary = summarize(),
        byLanguage = copiesBy { listOf(it.card.language) }.sortedBy { it.value.ordinal },
        byRarity = copiesBy { listOf(it.card.rarity) }.sortedWith(
            compareBy<StatisticCount<Rarity?>> { it.value?.sortRank ?: Int.MAX_VALUE }
                .thenBy { it.value?.sourceValue },
        ),
        byColor = copiesBy { it.card.colors }.sortedWith(
            compareBy<StatisticCount<CardColor>> { count ->
                CardColor.knownValues().indexOf(count.value).takeIf { it >= 0 } ?: Int.MAX_VALUE
            }.thenBy { it.value.sourceValue },
        ),
        byCondition = copiesBy { listOf(it.entry.condition) }.sortedBy { it.value.ordinal },
        sets = sets.mapNotNull { set ->
            val owned = ownedNumbersBySet[set.id] ?: return@mapNotNull null
            // A catalog count below the owned count would be stale; never show more than 100 %.
            SetCompletion(set, owned, maxOf(owned, setCardNumberCounts[set.id] ?: 0))
        },
    )
}

private fun <T> List<CollectionEntryWithCard>.copiesBy(
    keys: (CollectionEntryWithCard) -> List<T>,
): List<StatisticCount<T>> {
    val copies = LinkedHashMap<T, Int>()
    for (item in this) {
        for (key in keys(item).distinct()) {
            copies[key] = (copies[key] ?: 0) + item.entry.quantity.value
        }
    }
    return copies.map { (value, count) -> StatisticCount(value, count) }
}
