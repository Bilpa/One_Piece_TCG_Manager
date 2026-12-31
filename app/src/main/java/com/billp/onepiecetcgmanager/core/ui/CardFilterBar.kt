package com.billp.onepiecetcgmanager.core.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.component.DropdownFilterChip
import com.billp.onepiecetcgmanager.core.designsystem.component.MultipleChoiceMenuItem
import com.billp.onepiecetcgmanager.core.designsystem.component.SingleChoiceMenuItem
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.Rarity

/**
 * A scrollable row of card filters: [leadingContent], then language, set, color, rarity and type,
 * followed by [trailingContent] (for example more filters and a sort control) and, when
 * [showClear], a clear button.
 *
 * @param sets The sets to offer; sets of several languages are labeled with their language.
 */
@Composable
fun CardFilterBar(
    language: CardLanguage?,
    onLanguageSelected: (CardLanguage?) -> Unit,
    sets: List<CardSet>,
    selectedSetId: String?,
    onSetSelected: (String?) -> Unit,
    colors: Set<CardColor>,
    onColorToggled: (CardColor) -> Unit,
    rarities: Set<Rarity>,
    onRarityToggled: (Rarity) -> Unit,
    cardTypes: Set<CardType>,
    onCardTypeToggled: (CardType) -> Unit,
    showClear: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    leadingContent: @Composable () -> Unit = {},
    trailingContent: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingContent()
        LanguageFilter(language, onLanguageSelected)
        SetFilter(sets, selectedSetId, onSetSelected)
        MultipleChoiceFilter(
            name = stringResource(R.string.filter_color),
            options = CardColor.knownValues(),
            selected = colors,
            onToggled = onColorToggled,
            optionLabel = { it.label() },
        )
        MultipleChoiceFilter(
            name = stringResource(R.string.filter_rarity),
            options = Rarity.knownValues().sortedBy { it.sortRank },
            selected = rarities,
            onToggled = onRarityToggled,
            optionLabel = { it.label() },
        )
        MultipleChoiceFilter(
            name = stringResource(R.string.filter_type),
            options = CardType.knownValues(),
            selected = cardTypes,
            onToggled = onCardTypeToggled,
            optionLabel = { it.label() },
        )
        trailingContent()
        if (showClear) {
            AssistChip(
                onClick = onClearFilters,
                label = { Text(stringResource(R.string.filter_clear)) },
            )
        }
    }
}

@Composable
private fun LanguageFilter(
    language: CardLanguage?,
    onLanguageSelected: (CardLanguage?) -> Unit,
) {
    val name = stringResource(R.string.filter_language)
    DropdownFilterChip(
        label = language?.let { stringResource(R.string.filter_with_value, name, it.label()) } ?: name,
        selected = language != null,
    ) { dismiss ->
        SingleChoiceMenuItem(
            text = stringResource(R.string.filter_language_all),
            selected = language == null,
            onClick = { onLanguageSelected(null); dismiss() },
        )
        CardLanguage.entries.forEach { option ->
            SingleChoiceMenuItem(
                text = option.label(),
                selected = language == option,
                onClick = { onLanguageSelected(option); dismiss() },
            )
        }
    }
}

@Composable
private fun SetFilter(
    sets: List<CardSet>,
    selectedSetId: String?,
    onSetSelected: (String?) -> Unit,
) {
    val name = stringResource(R.string.filter_set)
    val severalLanguages = sets.map { it.language }.distinct().size > 1
    val selectedSet = sets.firstOrNull { it.id == selectedSetId }
    DropdownFilterChip(
        label = selectedSet?.let { stringResource(R.string.filter_with_value, name, it.label(severalLanguages)) }
            ?: name,
        selected = selectedSetId != null,
    ) { dismiss ->
        SingleChoiceMenuItem(
            text = stringResource(R.string.filter_set_all),
            selected = selectedSetId == null,
            onClick = { onSetSelected(null); dismiss() },
        )
        sets.forEach { set ->
            SingleChoiceMenuItem(
                text = set.label(severalLanguages),
                selected = set.id == selectedSetId,
                onClick = { onSetSelected(set.id); dismiss() },
            )
        }
    }
}

/** A filter where any number of [options] can be selected; the menu stays open while toggling. */
@Composable
internal fun <T> MultipleChoiceFilter(
    name: String,
    options: List<T>,
    selected: Set<T>,
    onToggled: (T) -> Unit,
    optionLabel: @Composable (T) -> String,
) {
    val label = when (selected.size) {
        0 -> name
        1 -> stringResource(R.string.filter_with_value, name, optionLabel(selected.first()))
        else -> stringResource(R.string.filter_with_count, name, selected.size)
    }
    DropdownFilterChip(label = label, selected = selected.isNotEmpty()) {
        options.forEach { option ->
            MultipleChoiceMenuItem(
                text = optionLabel(option),
                checked = option in selected,
                onClick = { onToggled(option) },
            )
        }
    }
}
