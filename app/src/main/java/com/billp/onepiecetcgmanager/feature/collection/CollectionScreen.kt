package com.billp.onepiecetcgmanager.feature.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.core.designsystem.component.DisplayModeToggle
import com.billp.onepiecetcgmanager.core.designsystem.component.MessageWithAction
import com.billp.onepiecetcgmanager.core.designsystem.component.SearchField
import com.billp.onepiecetcgmanager.core.designsystem.component.SortChip
import com.billp.onepiecetcgmanager.core.ui.CardFilterBar
import com.billp.onepiecetcgmanager.core.ui.CardListItem
import com.billp.onepiecetcgmanager.core.ui.CONDITION_CHOICES
import com.billp.onepiecetcgmanager.core.ui.CardTile
import com.billp.onepiecetcgmanager.core.ui.MultipleChoiceFilter
import com.billp.onepiecetcgmanager.core.ui.choiceLabel
import com.billp.onepiecetcgmanager.core.ui.shortLabel
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CollectionEntryWithCard
import com.billp.onepiecetcgmanager.domain.model.CollectionSort
import com.billp.onepiecetcgmanager.domain.model.CollectionSummary
import com.billp.onepiecetcgmanager.domain.model.Rarity

/** Narrowest card tile; the grid fits as many columns as the width allows. */
private val MIN_TILE_WIDTH = 104.dp

/** The user's owned cards, connected to its [CollectionViewModel]. */
@Composable
fun CollectionScreen(
    onCardClick: (cardId: String) -> Unit,
    onBrowseCatalog: () -> Unit,
    onStatisticsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchText by viewModel.searchText.collectAsStateWithLifecycle()
    CollectionScreen(
        uiState = uiState,
        searchText = searchText,
        actions = CollectionActions(
            onSearchTextChange = viewModel::onSearchTextChange,
            onLanguageSelected = viewModel::onLanguageSelected,
            onSetSelected = viewModel::onSetSelected,
            onColorToggled = viewModel::onColorToggled,
            onRarityToggled = viewModel::onRarityToggled,
            onCardTypeToggled = viewModel::onCardTypeToggled,
            onFavoritesOnlyToggled = viewModel::onFavoritesOnlyToggled,
            onConditionToggled = viewModel::onConditionToggled,
            onSortSelected = viewModel::onSortSelected,
            onClearFilters = viewModel::onClearFilters,
            onDisplayModeSelected = viewModel::onDisplayModeSelected,
            onCardClick = onCardClick,
            onBrowseCatalog = onBrowseCatalog,
            onStatisticsClick = onStatisticsClick,
        ),
        modifier = modifier,
    )
}

/** The user actions of the collection screen. */
data class CollectionActions(
    val onSearchTextChange: (String) -> Unit = {},
    val onLanguageSelected: (CardLanguage?) -> Unit = {},
    val onSetSelected: (String?) -> Unit = {},
    val onColorToggled: (CardColor) -> Unit = {},
    val onRarityToggled: (Rarity) -> Unit = {},
    val onCardTypeToggled: (CardType) -> Unit = {},
    val onFavoritesOnlyToggled: () -> Unit = {},
    val onConditionToggled: (CardCondition) -> Unit = {},
    val onSortSelected: (CollectionSort) -> Unit = {},
    val onStatisticsClick: () -> Unit = {},
    val onClearFilters: () -> Unit = {},
    val onDisplayModeSelected: (CardDisplayMode) -> Unit = {},
    val onCardClick: (cardId: String) -> Unit = {},
    val onBrowseCatalog: () -> Unit = {},
)

/** The user's owned cards. */
@Composable
fun CollectionScreen(
    uiState: CollectionUiState,
    searchText: String,
    actions: CollectionActions,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        CollectionUiState.Loading ->
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        CollectionUiState.LoadFailed ->
            MessageWithAction(message = stringResource(R.string.collection_load_failed), modifier = modifier)
        is CollectionUiState.Loaded ->
            if (uiState.summary.isEmpty) {
                MessageWithAction(
                    message = stringResource(R.string.collection_empty),
                    actionLabel = stringResource(R.string.collection_browse_catalog),
                    onAction = actions.onBrowseCatalog,
                    modifier = modifier,
                )
            } else {
                LoadedCollection(uiState, searchText, actions, modifier)
            }
    }
}

@Composable
private fun LoadedCollection(
    uiState: CollectionUiState.Loaded,
    searchText: String,
    actions: CollectionActions,
    modifier: Modifier = Modifier,
) {
    val hasQuery = searchText.isNotBlank() || uiState.filters.isActive
    val isList = uiState.displayMode == CardDisplayMode.LIST
    // Each layout keeps its own scroll position while the other is shown.
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    Column(modifier.fillMaxSize()) {
        SearchField(
            text = searchText,
            onTextChange = actions.onSearchTextChange,
            placeholder = stringResource(R.string.collection_search_hint),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp),
        ) {
            Summary(uiState.summary, Modifier.weight(1f))
            TextButton(onClick = actions.onStatisticsClick) {
                Icon(
                    painterResource(R.drawable.ic_bar_chart),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.statistics_title))
            }
        }
        // The toggle stays in view while the chips scroll.
        Row(verticalAlignment = Alignment.CenterVertically) {
            CardFilterBar(
                language = uiState.filters.language,
                onLanguageSelected = actions.onLanguageSelected,
                sets = uiState.sets,
                selectedSetId = uiState.filters.setId,
                onSetSelected = actions.onSetSelected,
                colors = uiState.filters.colors,
                onColorToggled = actions.onColorToggled,
                rarities = uiState.filters.rarities,
                onRarityToggled = actions.onRarityToggled,
                cardTypes = uiState.filters.cardTypes,
                onCardTypeToggled = actions.onCardTypeToggled,
                showClear = hasQuery,
                onClearFilters = actions.onClearFilters,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 8.dp),
                leadingContent = {
                    FavoritesFilter(uiState.filters.favoritesOnly, actions.onFavoritesOnlyToggled)
                },
                trailingContent = {
                    MultipleChoiceFilter(
                        name = stringResource(R.string.filter_condition),
                        options = CONDITION_CHOICES,
                        selected = uiState.filters.conditions,
                        onToggled = actions.onConditionToggled,
                        optionLabel = { it.choiceLabel() },
                    )
                    SortChip(
                        selected = uiState.filters.sort,
                        options = CollectionSort.entries,
                        onSelected = actions.onSortSelected,
                        optionLabel = { it.label() },
                    )
                },
            )
            DisplayModeToggle(
                isList = isList,
                onToggle = {
                    actions.onDisplayModeSelected(if (isList) CardDisplayMode.GRID else CardDisplayMode.LIST)
                },
                modifier = Modifier.padding(end = 4.dp),
            )
        }
        if (uiState.entries.isEmpty()) {
            MessageWithAction(
                message = stringResource(R.string.collection_no_matches),
                actionLabel = stringResource(R.string.filter_clear),
                onAction = actions.onClearFilters,
            )
        } else {
            if (isList) {
                EntryList(uiState.entries, uiState.sets, listState, actions.onCardClick)
            } else {
                EntryGrid(uiState.entries, gridState, actions.onCardClick)
            }
        }
    }
}

@Composable
private fun Summary(summary: CollectionSummary, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(
            R.string.collection_summary,
            pluralStringResource(R.plurals.collection_summary_cards, summary.distinctCards, summary.distinctCards),
            pluralStringResource(R.plurals.collection_summary_copies, summary.totalCopies, summary.totalCopies),
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** One tile per entry, so copies of a card in different conditions are separate tiles. */
@Composable
private fun EntryGrid(
    entries: List<CollectionEntryWithCard>,
    state: LazyGridState,
    onCardClick: (cardId: String) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(MIN_TILE_WIDTH),
        state = state,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(entries, key = { it.entry.id }) { (entry, card) ->
            CardTile(
                card = card,
                ownedQuantity = entry.quantity.value,
                condition = entry.condition,
                isFavorite = entry.isFavorite,
                onClick = { onCardClick(card.id) },
            )
        }
    }
}

/** One row per entry, so copies of a card in different conditions are separate rows. */
@Composable
private fun EntryList(
    entries: List<CollectionEntryWithCard>,
    sets: List<CardSet>,
    state: LazyListState,
    onCardClick: (cardId: String) -> Unit,
) {
    val setLabels = remember(sets) { sets.associate { it.id to it.shortLabel() } }
    LazyColumn(
        state = state,
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(entries, key = { _, item -> item.entry.id }) { index, (entry, card) ->
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            CardListItem(
                card = card,
                setLabel = card.setId?.let(setLabels::get),
                ownedQuantity = entry.quantity.value,
                condition = entry.condition,
                isFavorite = entry.isFavorite,
                onClick = { onCardClick(card.id) },
            )
        }
    }
}

/** Switches between all cards and favorites only. */
@Composable
private fun FavoritesFilter(selected: Boolean, onToggle: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onToggle,
        label = { Text(stringResource(R.string.filter_favorites)) },
        leadingIcon = {
            Icon(
                painterResource(if (selected) R.drawable.ic_favorite else R.drawable.ic_favorite_border),
                contentDescription = null,
                modifier = Modifier.size(FilterChipDefaults.IconSize),
            )
        },
    )
}

@Composable
private fun CollectionSort.label(): String = stringResource(
    when (this) {
        CollectionSort.DATE_ADDED -> R.string.sort_date_added
        CollectionSort.NUMBER -> R.string.sort_number
        CollectionSort.NAME -> R.string.sort_name
        CollectionSort.RARITY -> R.string.sort_rarity
    },
)

@Preview
@Composable
private fun CollectionScreenEmptyPreview() {
    OnePieceTCGManagerTheme {
        Surface {
            CollectionScreen(
                uiState = CollectionUiState.Loaded(
                    entries = emptyList(),
                    summary = CollectionSummary(distinctCards = 0, totalCopies = 0),
                    filters = CollectionFilters(),
                    sets = emptyList(),
                ),
                searchText = "",
                actions = CollectionActions(),
            )
        }
    }
}
