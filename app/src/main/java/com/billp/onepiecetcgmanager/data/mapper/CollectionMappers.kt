package com.billp.onepiecetcgmanager.data.mapper

import com.billp.onepiecetcgmanager.data.local.entity.CollectionEntryEntity
import com.billp.onepiecetcgmanager.data.local.entity.CollectionEntryWithCardRelation
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.CollectionEntryWithCard
import com.billp.onepiecetcgmanager.domain.model.Quantity
import java.time.Instant

/** Timestamps are stored with millisecond precision. */
fun CollectionEntryEntity.toDomain(): CollectionEntry = CollectionEntry(
    id = id,
    cardId = cardId,
    quantity = Quantity(quantity),
    condition = CardCondition.valueOf(condition),
    isFavorite = isFavorite,
    dateAdded = Instant.ofEpochMilli(dateAdded),
    updatedAt = Instant.ofEpochMilli(updatedAt),
)

fun CollectionEntry.toEntity(): CollectionEntryEntity = CollectionEntryEntity(
    id = id,
    cardId = cardId,
    quantity = quantity.value,
    condition = condition.name,
    isFavorite = isFavorite,
    dateAdded = dateAdded.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
)

fun CollectionEntryWithCardRelation.toDomain(): CollectionEntryWithCard = CollectionEntryWithCard(
    entry = entry.toDomain(),
    card = card.toDomain(),
)
