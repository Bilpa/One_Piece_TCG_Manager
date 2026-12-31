package com.billp.onepiecetcgmanager.domain.model

/**
 * Search, filters and sort order for the user's collection. Empty sets and null values do not
 * filter. Ties in every order are broken by card number, card ID and condition.
 */
data class CollectionQuery(
    val text: String = "",
    val language: CardLanguage? = null,
    val setId: String? = null,
    val colors: Set<CardColor> = emptySet(),
    val rarities: Set<Rarity> = emptySet(),
    val cardTypes: Set<CardType> = emptySet(),
    val favoritesOnly: Boolean = false,
    val conditions: Set<CardCondition> = emptySet(),
    val sort: CollectionSort = CollectionSort.DATE_ADDED,
)

enum class CollectionSort {
    /** Newest first. */
    DATE_ADDED,
    NUMBER,
    NAME,
    RARITY,
}

/** Totals over the whole collection, whatever the query. */
data class CollectionSummary(
    /** Different cards owned; copies of one card in several conditions count once. */
    val distinctCards: Int,
    val totalCopies: Int,
) {
    val isEmpty: Boolean get() = totalCopies == 0
}

/** Collection entries matching a [CollectionQuery], with the [summary] of the whole collection. */
data class CollectionView(
    val entries: List<CollectionEntryWithCard>,
    val summary: CollectionSummary,
)

fun List<CollectionEntryWithCard>.summarize(): CollectionSummary = CollectionSummary(
    distinctCards = map { it.card.id }.distinct().size,
    totalCopies = sumOf { it.entry.quantity.value },
)

/**
 * The entries matching [query], in its order. The search text matches the card name or number,
 * ignoring case and surrounding spaces; a card matches a filter set when it has any of its values,
 * and an entry matches the condition filter when it is in one of the selected conditions.
 */
fun List<CollectionEntryWithCard>.filterAndSort(query: CollectionQuery): List<CollectionEntryWithCard> {
    val text = query.text.trim()
    return filter { (entry, card) ->
        (
            text.isEmpty() ||
                card.name.contains(text, ignoreCase = true) ||
                card.cardNumber.contains(text, ignoreCase = true)
            ) &&
            (query.language == null || card.language == query.language) &&
            (query.setId == null || card.setId == query.setId) &&
            (query.colors.isEmpty() || card.colors.any { it in query.colors }) &&
            (query.rarities.isEmpty() || card.rarity in query.rarities) &&
            (query.cardTypes.isEmpty() || card.cardType in query.cardTypes) &&
            (!query.favoritesOnly || entry.isFavorite) &&
            (query.conditions.isEmpty() || entry.condition in query.conditions)
    }.sortedWith(query.sort.comparator())
}

private fun CollectionSort.comparator(): Comparator<CollectionEntryWithCard> {
    val tieBreak = compareBy<CollectionEntryWithCard>(
        { it.card.cardNumber },
        { it.card.id },
        { it.entry.condition.ordinal },
    )
    return when (this) {
        CollectionSort.DATE_ADDED -> compareByDescending<CollectionEntryWithCard> { it.entry.dateAdded }.then(tieBreak)
        CollectionSort.NUMBER -> tieBreak
        CollectionSort.NAME ->
            compareBy<CollectionEntryWithCard, String>(String.CASE_INSENSITIVE_ORDER) { it.card.name }.then(tieBreak)
        CollectionSort.RARITY ->
            compareBy<CollectionEntryWithCard> { it.card.rarity?.sortRank ?: Rarity.UNKNOWN_SORT_RANK }.then(tieBreak)
    }
}
