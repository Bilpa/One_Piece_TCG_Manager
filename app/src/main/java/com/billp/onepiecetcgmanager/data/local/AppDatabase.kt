package com.billp.onepiecetcgmanager.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.billp.onepiecetcgmanager.data.local.dao.CardDao
import com.billp.onepiecetcgmanager.data.local.dao.CardSetDao
import com.billp.onepiecetcgmanager.data.local.dao.CatalogVersionDao
import com.billp.onepiecetcgmanager.data.local.dao.CollectionDao
import com.billp.onepiecetcgmanager.data.local.entity.CardColorEntity
import com.billp.onepiecetcgmanager.data.local.entity.CardEntity
import com.billp.onepiecetcgmanager.data.local.entity.CardSetEntity
import com.billp.onepiecetcgmanager.data.local.entity.CatalogVersionEntity
import com.billp.onepiecetcgmanager.data.local.entity.CollectionEntryEntity

@Database(
    entities = [
        CardEntity::class,
        CardColorEntity::class,
        CardSetEntity::class,
        CollectionEntryEntity::class,
        CatalogVersionEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao
    abstract fun cardSetDao(): CardSetDao
    abstract fun catalogVersionDao(): CatalogVersionDao
    abstract fun collectionDao(): CollectionDao

    companion object {
        const val NAME = "one_piece_tcg_manager.db"
    }
}
