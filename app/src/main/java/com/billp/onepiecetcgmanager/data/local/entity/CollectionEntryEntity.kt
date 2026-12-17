package com.billp.onepiecetcgmanager.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Owned copies of one card in one condition.
 *
 * The card reference uses RESTRICT: catalog cards are archived rather than deleted, and deleting a
 * referenced card must fail instead of silently removing the user's entries.
 */
@Entity(
    tableName = "collection_entries",
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["cardId", "condition"], unique = true),
        Index("isFavorite"),
        Index("dateAdded"),
    ],
)
data class CollectionEntryEntity(
    @PrimaryKey val id: String,
    val cardId: String,
    val quantity: Int,
    /** [com.billp.onepiecetcgmanager.domain.model.CardCondition] name. */
    val condition: String,
    val isFavorite: Boolean,
    /** Epoch milliseconds. */
    val dateAdded: Long,
    /** Epoch milliseconds. */
    val updatedAt: Long,
)

data class CollectionEntryWithCardRelation(
    @Embedded val entry: CollectionEntryEntity,
    @Relation(entity = CardEntity::class, parentColumn = "cardId", entityColumn = "id")
    val card: CardWithColors,
)

/** Total owned copies of one card. */
data class OwnedQuantity(
    val cardId: String,
    val quantity: Int,
)
