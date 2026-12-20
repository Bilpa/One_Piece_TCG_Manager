package com.billp.onepiecetcgmanager.feature.scanner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.component.MessageWithAction
import com.billp.onepiecetcgmanager.core.designsystem.component.SearchField
import com.billp.onepiecetcgmanager.core.ui.CardListItem
import com.billp.onepiecetcgmanager.core.ui.shortLabel
import com.billp.onepiecetcgmanager.domain.model.Card

/**
 * Searches the catalog for the scanned card when it is not among the candidates. Picking a card
 * reports it to [onCardPicked]; it is added only once the user confirms it on the scanner. Back, or
 * the back arrow, closes the search.
 */
@Composable
fun ManualCardSearch(
    state: ManualSearchUiState,
    results: LazyPagingItems<Card>,
    onTextChange: (String) -> Unit,
    onCardPicked: (Card) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val setLabels = remember(state.sets) { state.sets.associate { it.id to it.shortLabel() } }
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp),
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back),
                )
            }
            SearchField(
                text = state.text,
                onTextChange = onTextChange,
                placeholder = stringResource(R.string.catalog_search_hint),
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = stringResource(R.string.scanner_search_guidance),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (results.itemCount == 0 && results.loadState.refresh is LoadState.NotLoading) {
            MessageWithAction(message = stringResource(R.string.catalog_no_matches))
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 8.dp), modifier = Modifier.fillMaxSize()) {
                items(count = results.itemCount, key = results.itemKey { it.id }) { index ->
                    results[index]?.let { card ->
                        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        CardListItem(
                            card = card,
                            setLabel = card.setId?.let(setLabels::get),
                            ownedQuantity = state.ownedQuantities[card.id] ?: 0,
                            onClick = { onCardPicked(card) },
                        )
                    }
                }
            }
        }
    }
}
