package com.billp.onepiecetcgmanager.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.Rarity

/** Test tag of every card tile. */
const val CARD_TILE_TAG = "cardTile"

/** Test tag of the owned quantity badge. */
const val CARD_OWNED_BADGE_TAG = "cardOwnedBadge"

/**
 * A card in a grid: artwork with its language and, when owned, the owned quantity, followed by
 * the name and card number.
 *
 * @param ownedQuantity Owned copies; 0 when the card is not in the collection.
 * @param onClick Null when the tile cannot be opened.
 */
@Composable
fun CardTile(
    card: Card,
    ownedQuantity: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .testTag(CARD_TILE_TAG)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {},
    ) {
        Box {
            CardImage(card = card, contentDescription = null, modifier = Modifier.fillMaxWidth())
            LanguageBadge(card.language, Modifier.align(Alignment.TopStart).padding(4.dp))
            if (ownedQuantity > 0) {
                OwnedBadge(ownedQuantity, Modifier.align(Alignment.TopEnd).padding(4.dp))
            }
        }
        Text(
            text = card.name,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            text = card.cardNumber,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LanguageBadge(language: CardLanguage, modifier: Modifier = Modifier) {
    val description = language.label()
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
        modifier = modifier.semantics { contentDescription = description },
    ) {
        Text(
            text = language.shortLabel(),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun OwnedBadge(quantity: Int, modifier: Modifier = Modifier) {
    val description = pluralStringResource(R.plurals.card_owned_description, quantity, quantity)
    Badge(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier
            .testTag(CARD_OWNED_BADGE_TAG)
            .semantics { contentDescription = description },
    ) {
        Text(
            text = stringResource(R.string.card_owned_badge, quantity),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp),
        )
    }
}

@Preview
@Composable
private fun CardTilePreview() {
    OnePieceTCGManagerTheme {
        Surface {
            CardTile(
                card = Card(
                    id = "en:OP01-001",
                    cardNumber = "OP01-001",
                    language = CardLanguage.ENGLISH,
                    name = "Roronoa Zoro",
                    setId = "en:569101",
                    rarity = Rarity.Leader,
                    cardType = CardType.Leader,
                    colors = listOf(CardColor.Red),
                    cost = null,
                    power = 5000,
                    counter = null,
                    effectText = null,
                    imageUrl = null,
                    isArchived = false,
                ),
                ownedQuantity = 3,
                modifier = Modifier.padding(16.dp).width(120.dp),
            )
        }
    }
}
