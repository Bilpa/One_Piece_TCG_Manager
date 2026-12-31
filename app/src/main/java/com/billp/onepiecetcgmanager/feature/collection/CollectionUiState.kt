package com.billp.onepiecetcgmanager.feature.collection

import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CollectionEntryWithCard
import com.billp.onepiecetcgmanager.domain.model.CollectionQuery
import com.billp.onepiecetcgmanager.domain.model.CollectionSort
import com.billp.onepiecetcgmanager.domain.model.CollectionSummary
import com.billp.onepiecetcgmanager.domain.model.Rarity

/** Collection filters other than the search text. */
data class CollectionFilters(
    val language: CardLanguage? = null,
    val setId: String? = null,
    val colors: Set<CardColor> = emptySet(),
    val rarities: Set<Rarity> = emptySet(),
    val cardTypes: Set<CardType> = emptySet(),
    val favoritesOnly: Boolean = false,
    val conditions: Set<CardCondition> = emptySet(),
    val sort: CollectionSort = CollectionSort.DATE_ADDED,
) {
    /** True when any filter narrows the entries; the sort order does not count. */
    val isActive: Boolean
        get() = language != null || setId != null || colors.isNotEmpty() ||
            rarities.isNotEmpty() || cardTypes.isNotEmpty() || favoritesOnly || conditions.isNotEmpty()

    fun toQuery(text: String) = CollectionQuery(
        text = text,
        language = language,
        setId = setId,
        colors = colors,
        rarities = rarities,
        cardTypes = cardTypes,
        favoritesOnly = favoritesOnly,
        conditions = conditions,
        sort = sort,
    )
}

sealed interface CollectionUiState {

    data object Loading : CollectionUiState

    /** The collection could not be read. */
    data object LoadFailed : CollectionUiState

    /**
     * @property entries The entries matching the search and filters, in the chosen order.
     * @property summary Totals over the whole collection; empty means nothing is owned yet.
     * @property sets Sets offered by the set filter: those of owned cards, in the selected
     * language when one is selected.
     */
    data class Loaded(
        val entries: List<CollectionEntryWithCard>,
        val summary: CollectionSummary,
        val filters: CollectionFilters,
        val sets: List<CardSet>,
        val displayMode: CardDisplayMode = CardDisplayMode.GRID,
    ) : CollectionUiState
}
