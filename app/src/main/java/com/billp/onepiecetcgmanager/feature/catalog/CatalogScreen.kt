package com.billp.onepiecetcgmanager.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.core.designsystem.component.DisplayModeToggle
import com.billp.onepiecetcgmanager.core.designsystem.component.MessageWithAction
import com.billp.onepiecetcgmanager.core.designsystem.component.SearchField
import com.billp.onepiecetcgmanager.core.designsystem.component.SortChip
import com.billp.onepiecetcgmanager.core.ui.CardFilterBar
import com.billp.onepiecetcgmanager.core.ui.CardListItem
import com.billp.onepiecetcgmanager.core.ui.CardTile
import com.billp.onepiecetcgmanager.core.ui.shortLabel
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardSort
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.Rarity
import kotlinx.coroutines.flow.flowOf

/** Narrowest card tile; the grid fits as many columns as the width allows. */
private val MIN_TILE_WIDTH = 104.dp

/** Browse and search all catalog cards, connected to its [CatalogViewModel]. */
@Composable
fun CatalogScreen(
    onCardClick: (cardId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CatalogViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchText by viewModel.searchText.collectAsStateWithLifecycle()
    val cards = viewModel.cards.collectAsLazyPagingItems()
    CatalogScreen(
        uiState = uiState,
        searchText = searchText,
        cards = cards,
        actions = CatalogActions(
            onSearchTextChange = viewModel::onSearchTextChange,
            onLanguageSelected = viewModel::onLanguageSelected,
            onSetSelected = viewModel::onSetSelected,
            onColorToggled = viewModel::onColorToggled,
            onRarityToggled = viewModel::onRarityToggled,
            onCardTypeToggled = viewModel::onCardTypeToggled,
            onSortSelected = viewModel::onSortSelected,
            onClearFilters = viewModel::onClearFilters,
            onDisplayModeSelected = viewModel::onDisplayModeSelected,
            onRetryImport = viewModel::onRetryImport,
            onCardClick = onCardClick,
        ),
        modifier = modifier,
    )
}

/** The user actions of the catalog screen. */
data class CatalogActions(
    val onSearchTextChange: (String) -> Unit = {},
    val onLanguageSelected: (CardLanguage?) -> Unit = {},
    val onSetSelected: (String?) -> Unit = {},
    val onColorToggled: (CardColor) -> Unit = {},
    val onRarityToggled: (Rarity) -> Unit = {},
    val onCardTypeToggled: (CardType) -> Unit = {},
    val onSortSelected: (CardSort) -> Unit = {},
    val onClearFilters: () -> Unit = {},
    val onDisplayModeSelected: (CardDisplayMode) -> Unit = {},
    val onRetryImport: () -> Unit = {},
    val onCardClick: (cardId: String) -> Unit = {},
)

/** Browse and search all catalog cards. */
@Composable
fun CatalogScreen(
    uiState: CatalogUiState,
    searchText: String,
    cards: LazyPagingItems<Card>,
    actions: CatalogActions,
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
            placeholder = stringResource(R.string.catalog_search_hint),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        )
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
                trailingContent = {
                    SortChip(
                        selected = uiState.filters.sort,
                        options = CardSort.entries,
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
        when {
            cards.itemCount > 0 -> {
                CatalogStatusBanner(uiState.status, actions.onRetryImport)
                if (isList) {
                    CardList(cards, uiState.sets, uiState.ownedQuantities, listState, actions.onCardClick)
                } else {
                    CardGrid(cards, uiState.ownedQuantities, gridState, actions.onCardClick)
                }
            }
            uiState.status == CatalogStatus.PREPARING -> Preparing()
            // A query against the local database; brief enough to show nothing meanwhile.
            cards.loadState.refresh is LoadState.Loading -> Unit
            cards.loadState.refresh is LoadState.Error ->
                MessageWithAction(
                    message = stringResource(R.string.catalog_load_failed),
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = cards::retry,
                )
            uiState.status == CatalogStatus.FAILED ->
                MessageWithAction(
                    message = stringResource(R.string.catalog_import_failed),
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = actions.onRetryImport,
                )
            hasQuery ->
                MessageWithAction(
                    message = stringResource(R.string.catalog_no_matches),
                    actionLabel = stringResource(R.string.filter_clear),
                    onAction = actions.onClearFilters,
                )
            else -> MessageWithAction(message = stringResource(R.string.catalog_empty))
        }
    }
}

@Composable
private fun CardSort.label(): String = stringResource(
    when (this) {
        CardSort.NUMBER -> R.string.sort_number
        CardSort.NAME -> R.string.sort_name
        CardSort.RARITY -> R.string.sort_rarity
    },
)

/** Shown above the cards while an import updates them, or when part of the catalog failed. */
@Composable
private fun CatalogStatusBanner(status: CatalogStatus, onRetryImport: () -> Unit) {
    when (status) {
        CatalogStatus.PREPARING -> LinearProgressIndicator(Modifier.fillMaxWidth())
        CatalogStatus.FAILED -> Surface(color = MaterialTheme.colorScheme.errorContainer) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.catalog_import_failed_partial),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRetryImport) { Text(stringResource(R.string.action_retry)) }
            }
        }
        CatalogStatus.READY -> Unit
    }
}

@Composable
private fun CardGrid(
    cards: LazyPagingItems<Card>,
    ownedQuantities: Map<String, Int>,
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
        items(count = cards.itemCount, key = cards.itemKey { it.id }) { index ->
            cards[index]?.let { card ->
                CardTile(
                    card = card,
                    ownedQuantity = ownedQuantities[card.id] ?: 0,
                    onClick = { onCardClick(card.id) },
                )
            }
        }
    }
}

@Composable
private fun CardList(
    cards: LazyPagingItems<Card>,
    sets: List<CardSet>,
    ownedQuantities: Map<String, Int>,
    state: LazyListState,
    onCardClick: (cardId: String) -> Unit,
) {
    val setLabels = remember(sets) { sets.associate { it.id to it.shortLabel() } }
    LazyColumn(
        state = state,
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(count = cards.itemCount, key = cards.itemKey { it.id }) { index ->
            cards[index]?.let { card ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                CardListItem(
                    card = card,
                    setLabel = card.setId?.let(setLabels::get),
                    ownedQuantity = ownedQuantities[card.id] ?: 0,
                    onClick = { onCardClick(card.id) },
                )
            }
        }
    }
}

@Composable
private fun Preparing() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        CircularProgressIndicator()
        Text(
            text = stringResource(R.string.catalog_preparing),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun CatalogScreenNoMatchesPreview() {
    OnePieceTCGManagerTheme {
        Surface {
            CatalogScreen(
                uiState = CatalogUiState(
                    filters = CatalogFilters(colors = setOf(CardColor.Red)),
                    status = CatalogStatus.READY,
                ),
                searchText = "zoro",
                cards = flowOf(PagingData.empty<Card>()).collectAsLazyPagingItems(),
                actions = CatalogActions(),
            )
        }
    }
}
