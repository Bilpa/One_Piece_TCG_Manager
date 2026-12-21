package com.billp.onepiecetcgmanager.feature.scanner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.util.lerp
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.ui.CardImage
import com.billp.onepiecetcgmanager.core.ui.LanguageBadge
import com.billp.onepiecetcgmanager.core.ui.label
import com.billp.onepiecetcgmanager.data.scanner.CARD_HEIGHT_TO_WIDTH
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.isVariant
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/** The test tag of the candidate carousel. */
const val SCAN_CAROUSEL_TAG = "scan_carousel"

/** The test tag of each candidate in the carousel. */
const val SCAN_CANDIDATE_TAG = "scan_candidate"

/** The centred card's share of the carousel's width; the rest shows its neighbours. */
private const val CENTRED_CARD_WIDTH_FRACTION = 0.62f

/** The centred card's largest share of the carousel's height. */
private const val CENTRED_CARD_HEIGHT_FRACTION = 0.92f

/** How much smaller and fainter the neighbours of the centred card are. */
private const val NEIGHBOUR_SCALE = 0.85f
private const val NEIGHBOUR_ALPHA = 0.6f

/**
 * The candidates' artwork, one large card in the centre with its neighbours at the sides. The
 * centred card is the selection: swiping, or tapping a neighbour, centres another card and reports
 * its index to [onSelected]. It starts on [selectedIndex].
 */
@Composable
internal fun CandidateCarousel(
    candidates: List<Card>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = selectedIndex) { candidates.size }
    val currentOnSelected by rememberUpdatedState(onSelected)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { currentOnSelected(it) }
    }
    val scope = rememberCoroutineScope()
    val selectLabel = stringResource(R.string.scanner_select_candidate)

    BoxWithConstraints(modifier.testTag(SCAN_CAROUSEL_TAG)) {
        val cardWidth = min(
            maxWidth * CENTRED_CARD_WIDTH_FRACTION,
            maxHeight * CENTRED_CARD_HEIGHT_FRACTION / CARD_HEIGHT_TO_WIDTH,
        )
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = (maxWidth - cardWidth) / 2),
            pageSpacing = 12.dp,
            verticalAlignment = Alignment.CenterVertically,
            key = { page -> candidates[page].id },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val card = candidates[page]
            val isCentred = page == pagerState.currentPage
            CardImage(
                card = card,
                contentDescription = "${card.name}, ${card.cardNumber}, ${card.language.label()}",
                modifier = Modifier
                    .width(cardWidth)
                    .graphicsLayer {
                        val distance = pagerState.getOffsetDistanceInPages(page).absoluteValue.coerceAtMost(1f)
                        val scale = lerp(1f, NEIGHBOUR_SCALE, distance)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(1f, NEIGHBOUR_ALPHA, distance)
                    }
                    .semantics { selected = isCentred }
                    .testTag(SCAN_CANDIDATE_TAG)
                    .clickable(enabled = !isCentred, onClickLabel = selectLabel) {
                        scope.launch { pagerState.animateScrollToPage(page) }
                    },
            )
        }
    }
}

/** The selected candidate, the copies to add and the actions under the carousel. */
@Composable
internal fun ScanResultPanel(state: ScannerUiState.Identified, actions: ScannerActions) {
    val card = state.selectedCard ?: return
    val candidates = state.identification.candidates
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = state.identification.readText?.let { stringResource(R.string.scanner_read, it) }.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.scanner_candidate_position, state.selectedIndex + 1, candidates.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = card.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = listOfNotNull(
                    card.cardNumber,
                    card.rarity?.label(),
                    if (card.isVariant) stringResource(R.string.scanner_alternate_art) else null,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
            )
            LanguageBadge(card.language)
        }
        val owned = state.ownedQuantities[card.id] ?: 0
        Text(
            text = if (owned > 0) {
                pluralStringResource(R.plurals.scanner_owned, owned, owned)
            } else {
                stringResource(R.string.scanner_not_owned)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuantityStepper(quantity = state.quantity, onQuantityChange = actions.onQuantityChange)
            Button(
                onClick = actions.onAddToCollection,
                enabled = !state.isAdding,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.scanner_add), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = actions.onScanAgain, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.scanner_retake), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = actions.onSearchManually, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.scanner_search_manually), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** What was read and found nothing, with a way back to the camera. */
@Composable
internal fun NoMatchPanel(state: ScannerUiState.Identified, actions: ScannerActions) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.identification.readText?.let { read ->
            Text(
                text = stringResource(R.string.scanner_read, read),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.scanner_no_match),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = actions.onScanAgain) { Text(stringResource(R.string.scanner_retake)) }
            OutlinedButton(onClick = actions.onSearchManually) {
                Text(stringResource(R.string.scanner_search_manually))
            }
        }
    }
}

/** − copies + in an outlined pill, from 1 to [MAX_SCAN_QUANTITY]. */
@Composable
private fun QuantityStepper(quantity: Int, onQuantityChange: (Int) -> Unit) {
    Surface(
        shape = ButtonDefaults.shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onQuantityChange(quantity - 1) }, enabled = quantity > 1) {
                Icon(
                    painterResource(R.drawable.ic_remove),
                    contentDescription = stringResource(R.string.scanner_quantity_decrease),
                )
            }
            Text(
                text = pluralStringResource(R.plurals.scanner_quantity, quantity, quantity),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            IconButton(onClick = { onQuantityChange(quantity + 1) }, enabled = quantity < MAX_SCAN_QUANTITY) {
                Icon(
                    painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.scanner_quantity_increase),
                )
            }
        }
    }
}
