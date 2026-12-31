package com.billp.onepiecetcgmanager.core.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardLanguage

/** Test tag of the owned quantity badge. */
const val CARD_OWNED_BADGE_TAG = "cardOwnedBadge"

/** The card's language as a short code, read out in full by accessibility services. */
@Composable
internal fun LanguageBadge(language: CardLanguage, modifier: Modifier = Modifier) {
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

/**
 * The condition of owned copies as its abbreviation, such as "NM", read out in full. Shows nothing
 * when the condition is not specified.
 */
@Composable
internal fun ConditionBadge(condition: CardCondition, modifier: Modifier = Modifier) {
    val abbreviation = condition.abbreviation() ?: return
    val description = condition.label()
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
        modifier = modifier.semantics { contentDescription = description },
    ) {
        Text(
            text = abbreviation,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}

/** A heart marking a favorite card, read out as "Favorite". */
@Composable
internal fun FavoriteBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
        modifier = modifier,
    ) {
        Icon(
            painterResource(R.drawable.ic_favorite),
            contentDescription = stringResource(R.string.card_favorite),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(2.dp)
                .size(16.dp),
        )
    }
}

/** Owned copies, such as "×3", read out as "3 copies owned". */
@Composable
internal fun OwnedBadge(quantity: Int, modifier: Modifier = Modifier) {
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
