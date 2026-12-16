package com.billp.onepiecetcgmanager.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.billp.onepiecetcgmanager.data.local.entity.CatalogVersionEntity

@Dao
interface CatalogVersionDao {

    @Query("SELECT * FROM catalog_versions WHERE language = :language")
    suspend fun get(language: String): CatalogVersionEntity?

    @Upsert
    suspend fun upsert(version: CatalogVersionEntity)
}
