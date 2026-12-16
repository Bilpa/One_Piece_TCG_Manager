package com.billp.onepiecetcgmanager.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "card_sets", indices = [Index("language")])
data class CardSetEntity(
    @PrimaryKey val id: String,
    val language: String,
    val code: String?,
    val name: String,
)
