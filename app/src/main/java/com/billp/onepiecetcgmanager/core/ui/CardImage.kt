package com.billp.onepiecetcgmanager.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.billp.onepiecetcgmanager.domain.model.Card

/** Width to height of a physical card (63 × 88 mm). */
const val CARD_ASPECT_RATIO = 63f / 88f

/** Test tag of the text shown while a card's artwork is unavailable. */
const val CARD_IMAGE_PLACEHOLDER_TAG = "cardImagePlaceholder"

/**
 * A card's artwork at card proportions, from the image saved on the device when the card is owned,
 * otherwise from the network or the image cache. The card's name and number are shown in its place
 * while the image loads, when there is no image, and when it cannot be loaded (for example offline).
 *
 * @param contentDescription Read by accessibility services; null when nearby text already
 * describes the card.
 * @param showPlaceholderText False for thumbnails too small for the name and number, which then
 * show an empty frame instead.
 */
@Composable
fun CardImage(
    card: Card,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    showPlaceholderText: Boolean = true,
) {
    var loaded by remember(card) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .semantics(mergeDescendants = true) {
                if (contentDescription != null) this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded && showPlaceholderText) {
            CardImagePlaceholder(card)
        }
        if (card.imageUrl != null) {
            AsyncImage(
                model = card,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onState = { state -> loaded = state is AsyncImagePainter.State.Success },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun CardImagePlaceholder(card: Card) {
    Column(
        modifier = Modifier
            .padding(8.dp)
            .testTag(CARD_IMAGE_PLACEHOLDER_TAG)
            // Visual stand-in only; the caller decides what the image says to accessibility services.
            .clearAndSetSemantics { },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = card.name,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = card.cardNumber,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
