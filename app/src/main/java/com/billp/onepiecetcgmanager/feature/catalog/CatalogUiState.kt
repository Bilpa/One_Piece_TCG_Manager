package com.billp.onepiecetcgmanager.feature.catalog

import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardSort
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.Rarity

/** Catalog filters other than the search text, which is debounced separately. */
data class CatalogFilters(
    val language: CardLanguage? = null,
    val setId: String? = null,
    val colors: Set<CardColor> = emptySet(),
    val rarities: Set<Rarity> = emptySet(),
    val cardTypes: Set<CardType> = emptySet(),
    val sort: CardSort = CardSort.NUMBER,
) {
    /** True when any filter narrows the results; the sort order does not count. */
    val isActive: Boolean
        get() = language != null || setId != null || colors.isNotEmpty() ||
            rarities.isNotEmpty() || cardTypes.isNotEmpty()

    fun toQuery(text: String) = CardQuery(
        text = text,
        language = language,
        setId = setId,
        colors = colors,
        rarities = rarities,
        cardTypes = cardTypes,
        sort = sort,
    )
}

/** Whether the catalog is available, from the import that runs at app start. */
enum class CatalogStatus {
    /** The catalog is being imported; it may still be empty. */
    PREPARING,

    /** The import finished; an empty list means nothing matches. */
    READY,

    /** The import failed for at least one language; it can be retried. */
    FAILED,
}

data class CatalogUiState(
    val filters: CatalogFilters = CatalogFilters(),
    /** Sets offered by the set filter: those of the selected language, or all of them. */
    val sets: List<CardSet> = emptyList(),
    /** Owned copies per card ID. */
    val ownedQuantities: Map<String, Int> = emptyMap(),
    val status: CatalogStatus = CatalogStatus.PREPARING,
    val displayMode: CardDisplayMode = CardDisplayMode.GRID,
)
