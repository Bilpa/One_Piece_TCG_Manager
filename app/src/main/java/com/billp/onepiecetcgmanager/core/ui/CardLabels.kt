package com.billp.onepiecetcgmanager.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.Rarity

// Display names for card attributes. Values unknown to this app version show their source text.

@Composable
fun CardLanguage.label(): String = stringResource(
    when (this) {
        CardLanguage.ENGLISH -> R.string.language_english
        CardLanguage.JAPANESE -> R.string.language_japanese
    },
)

/** A two-letter language code such as "EN", for badges. */
@Composable
fun CardLanguage.shortLabel(): String = stringResource(
    when (this) {
        CardLanguage.ENGLISH -> R.string.language_english_short
        CardLanguage.JAPANESE -> R.string.language_japanese_short
    },
)

@Composable
fun CardColor.label(): String = when (this) {
    CardColor.Red -> stringResource(R.string.color_red)
    CardColor.Green -> stringResource(R.string.color_green)
    CardColor.Blue -> stringResource(R.string.color_blue)
    CardColor.Purple -> stringResource(R.string.color_purple)
    CardColor.Black -> stringResource(R.string.color_black)
    CardColor.Yellow -> stringResource(R.string.color_yellow)
    is CardColor.Unknown -> sourceValue
}

@Composable
fun Rarity.label(): String = when (this) {
    Rarity.Common -> stringResource(R.string.rarity_common)
    Rarity.Uncommon -> stringResource(R.string.rarity_uncommon)
    Rarity.Rare -> stringResource(R.string.rarity_rare)
    Rarity.SuperRare -> stringResource(R.string.rarity_super_rare)
    Rarity.SecretRare -> stringResource(R.string.rarity_secret_rare)
    Rarity.Leader -> stringResource(R.string.rarity_leader)
    Rarity.Special -> stringResource(R.string.rarity_special)
    Rarity.TreasureRare -> stringResource(R.string.rarity_treasure_rare)
    Rarity.Promo -> stringResource(R.string.rarity_promo)
    is Rarity.Unknown -> sourceValue
}

@Composable
fun CardType.label(): String = when (this) {
    CardType.Leader -> stringResource(R.string.card_type_leader)
    CardType.Character -> stringResource(R.string.card_type_character)
    CardType.Event -> stringResource(R.string.card_type_event)
    CardType.Stage -> stringResource(R.string.card_type_stage)
    is CardType.Unknown -> sourceValue
}

/** Conditions in the order they are offered: not specified first, then from best to worst. */
val CONDITION_CHOICES: List<CardCondition> = listOf(CardCondition.UNKNOWN) +
    CardCondition.entries.filter { it != CardCondition.UNKNOWN }

@Composable
fun CardCondition.label(): String = stringResource(
    when (this) {
        CardCondition.NEAR_MINT -> R.string.condition_near_mint
        CardCondition.LIGHTLY_PLAYED -> R.string.condition_lightly_played
        CardCondition.MODERATELY_PLAYED -> R.string.condition_moderately_played
        CardCondition.HEAVILY_PLAYED -> R.string.condition_heavily_played
        CardCondition.DAMAGED -> R.string.condition_damaged
        CardCondition.UNKNOWN -> R.string.condition_unknown
    },
)

/** The condition's name where the context says it is a condition: "Not specified" when unset. */
@Composable
fun CardCondition.choiceLabel(): String =
    if (this == CardCondition.UNKNOWN) stringResource(R.string.condition_not_specified) else label()

/** The condition's standard abbreviation such as "NM"; null when the condition is not specified. */
@Composable
fun CardCondition.abbreviation(): String? = when (this) {
    CardCondition.NEAR_MINT -> stringResource(R.string.condition_near_mint_short)
    CardCondition.LIGHTLY_PLAYED -> stringResource(R.string.condition_lightly_played_short)
    CardCondition.MODERATELY_PLAYED -> stringResource(R.string.condition_moderately_played_short)
    CardCondition.HEAVILY_PLAYED -> stringResource(R.string.condition_heavily_played_short)
    CardCondition.DAMAGED -> stringResource(R.string.condition_damaged_short)
    CardCondition.UNKNOWN -> null
}

/** The set's code such as "OP-01", or its name when the code is unknown. */
fun CardSet.shortLabel(): String = code ?: name

/** The set's code and name, plus its language when sets of several languages are listed together. */
@Composable
fun CardSet.label(withLanguage: Boolean = false): String {
    val name = code?.let { stringResource(R.string.set_with_code, it, name) } ?: name
    return if (withLanguage) stringResource(R.string.set_with_language, name, language.shortLabel()) else name
}
