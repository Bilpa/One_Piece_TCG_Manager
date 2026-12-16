package com.billp.onepiecetcgmanager.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** The installed catalog snapshot for one language. */
@Entity(tableName = "catalog_versions")
data class CatalogVersionEntity(
    @PrimaryKey val language: String,
    /** The snapshot's generation time, epoch milliseconds. */
    val generatedAt: Long,
)
