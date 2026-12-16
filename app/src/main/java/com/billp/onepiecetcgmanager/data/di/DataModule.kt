package com.billp.onepiecetcgmanager.data.di

import android.content.Context
import androidx.room.Room
import com.billp.onepiecetcgmanager.data.local.AppDatabase
import com.billp.onepiecetcgmanager.data.local.dao.CardDao
import com.billp.onepiecetcgmanager.data.local.dao.CardSetDao
import com.billp.onepiecetcgmanager.data.local.dao.CatalogVersionDao
import com.billp.onepiecetcgmanager.data.local.dao.CollectionDao
import com.billp.onepiecetcgmanager.data.repository.RoomCardCatalogRepository
import com.billp.onepiecetcgmanager.data.repository.RoomCollectionRepository
import com.billp.onepiecetcgmanager.data.repository.RoomTransactionRunner
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import com.billp.onepiecetcgmanager.domain.repository.TransactionRunner
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /** Room opens the database lazily, on the first query, off the main thread. */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()

    @Provides
    fun provideCardDao(database: AppDatabase): CardDao = database.cardDao()

    @Provides
    fun provideCardSetDao(database: AppDatabase): CardSetDao = database.cardSetDao()

    @Provides
    fun provideCatalogVersionDao(database: AppDatabase): CatalogVersionDao = database.catalogVersionDao()

    @Provides
    fun provideCollectionDao(database: AppDatabase): CollectionDao = database.collectionDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindCardCatalogRepository(repository: RoomCardCatalogRepository): CardCatalogRepository

    @Binds
    @Singleton
    abstract fun bindCollectionRepository(repository: RoomCollectionRepository): CollectionRepository

    @Binds
    @Singleton
    abstract fun bindTransactionRunner(runner: RoomTransactionRunner): TransactionRunner
}
