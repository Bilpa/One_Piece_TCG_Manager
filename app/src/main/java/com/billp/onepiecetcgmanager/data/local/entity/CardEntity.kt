package com.billp.onepiecetcgmanager.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * A catalog card printing. Rarity and type are stored as the source's raw strings so values
 * unknown to this app version survive.
 */
@Entity(
    tableName = "cards",
    indices = [
        Index("cardNumber"),
        Index("name"),
        Index("language"),
        Index("setId"),
    ],
)
data class CardEntity(
    @PrimaryKey val id: String,
    val cardNumber: String,
    /** [com.billp.onepiecetcgmanager.domain.model.CardLanguage] name. */
    val language: String,
    val name: String,
    val setId: String?,
    val rarity: String?,
    val cardType: String?,
    val cost: Int?,
    val power: Int?,
    val counter: Int?,
    val effectText: String?,
    val imageUrl: String?,
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean,
)

/** One color of a card. [position] keeps the source order of multi-color cards. */
@Entity(
    tableName = "card_colors",
    primaryKeys = ["cardId", "color"],
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("color")],
)
data class CardColorEntity(
    val cardId: String,
    /** The source's raw color value, e.g. `Red`. */
    val color: String,
    val position: Int,
)

/** The number of distinct card numbers in one set. */
data class SetCardNumberCount(
    val setId: String,
    val cardNumbers: Int,
)

data class CardWithColors(
    @Embedded val card: CardEntity,
    @Relation(parentColumn = "id", entityColumn = "cardId")
    val colors: List<CardColorEntity>,
)
