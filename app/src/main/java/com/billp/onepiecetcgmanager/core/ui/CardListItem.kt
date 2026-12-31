package com.billp.onepiecetcgmanager.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.Rarity

/** Test tag of every card list row. */
const val CARD_LIST_ITEM_TAG = "cardListItem"

private val THUMBNAIL_WIDTH = 56.dp

/**
 * A card in a list: a thumbnail, then the name, set and card number with the language, rarity and
 * type, and at the end the owned quantity when the card is owned.
 *
 * @param setLabel The card's set as shown to the user, such as "OP-01"; null when unknown.
 * @param ownedQuantity Owned copies; 0 when the card is not in the collection.
 * @param condition The condition of the copies the row stands for; null for a catalog card.
 * @param isFavorite Whether to mark the card as a favorite.
 * @param onClick Null when the row cannot be opened.
 * @param trailingContent Extra details shown before the owned quantity.
 */
@Composable
fun CardListItem(
    card: Card,
    setLabel: String?,
    ownedQuantity: Int,
    modifier: Modifier = Modifier,
    condition: CardCondition? = null,
    isFavorite: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val separator = stringResource(R.string.card_details_separator)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(CARD_LIST_ITEM_TAG)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CardImage(
            card = card,
            contentDescription = null,
            showPlaceholderText = false,
            modifier = Modifier.width(THUMBNAIL_WIDTH),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = card.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = listOfNotNull(setLabel, card.cardNumber).joinToString(separator),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                LanguageBadge(card.language)
                condition?.let { ConditionBadge(it) }
                if (isFavorite) FavoriteBadge()
            }
            val rarityAndType = listOfNotNull(card.rarity?.label(), card.cardType?.label())
            if (rarityAndType.isNotEmpty()) {
                Text(
                    text = rarityAndType.joinToString(separator),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailingContent?.invoke()
        if (ownedQuantity > 0) {
            OwnedBadge(ownedQuantity)
        }
    }
}

@Preview
@Composable
private fun CardListItemPreview() {
    OnePieceTCGManagerTheme {
        Surface {
            CardListItem(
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
                setLabel = "OP-01",
                ownedQuantity = 3,
            )
        }
    }
}
