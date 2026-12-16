package com.billp.onepiecetcgmanager.data.mapper

import com.billp.onepiecetcgmanager.data.local.entity.CardColorEntity
import com.billp.onepiecetcgmanager.data.local.entity.CardEntity
import com.billp.onepiecetcgmanager.data.local.entity.CardSetEntity
import com.billp.onepiecetcgmanager.data.local.entity.CardWithColors
import com.billp.onepiecetcgmanager.data.local.entity.CatalogVersionEntity
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.Rarity
import java.time.Instant

fun CardWithColors.toDomain(): Card = Card(
    id = card.id,
    cardNumber = card.cardNumber,
    language = CardLanguage.valueOf(card.language),
    name = card.name,
    setId = card.setId,
    rarity = card.rarity?.let(Rarity::fromSource),
    cardType = card.cardType?.let(CardType::fromSource),
    colors = colors.sortedBy { it.position }.map { CardColor.fromSource(it.color) },
    cost = card.cost,
    power = card.power,
    counter = card.counter,
    effectText = card.effectText,
    imageUrl = card.imageUrl,
    isArchived = card.isArchived,
)

fun Card.toEntity(): CardWithColors = CardWithColors(
    card = CardEntity(
        id = id,
        cardNumber = cardNumber,
        language = language.name,
        name = name,
        setId = setId,
        rarity = rarity?.sourceValue,
        cardType = cardType?.sourceValue,
        cost = cost,
        power = power,
        counter = counter,
        effectText = effectText,
        imageUrl = imageUrl,
        isArchived = isArchived,
    ),
    colors = colors
        .map { it.sourceValue }
        .distinct()
        .mapIndexed { index, color -> CardColorEntity(cardId = id, color = color, position = index) },
)

fun CardSetEntity.toDomain(): CardSet = CardSet(
    id = id,
    language = CardLanguage.valueOf(language),
    code = code,
    name = name,
)

fun CardSet.toEntity(): CardSetEntity = CardSetEntity(
    id = id,
    language = language.name,
    code = code,
    name = name,
)

fun CatalogVersionEntity.toDomain(): CatalogVersion = CatalogVersion(
    language = CardLanguage.valueOf(language),
    generatedAt = Instant.ofEpochMilli(generatedAt),
)

fun CatalogVersion.toEntity(): CatalogVersionEntity = CatalogVersionEntity(
    language = language.name,
    generatedAt = generatedAt.toEpochMilli(),
)
