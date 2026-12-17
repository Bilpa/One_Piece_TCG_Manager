package com.billp.onepiecetcgmanager.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.billp.onepiecetcgmanager.data.local.entity.CardSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CardSetDao {

    @Query("SELECT * FROM card_sets WHERE language = :language ORDER BY id")
    fun observeSets(language: String): Flow<List<CardSetEntity>>

    @Query("SELECT * FROM card_sets WHERE id = :id")
    suspend fun getSet(id: String): CardSetEntity?

    @Upsert
    suspend fun upsertSets(sets: List<CardSetEntity>)
}
