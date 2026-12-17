package com.billp.onepiecetcgmanager.data.di

import com.billp.onepiecetcgmanager.data.catalog.AssetCatalogSnapshotSource
import com.billp.onepiecetcgmanager.data.catalog.CatalogImporter
import com.billp.onepiecetcgmanager.data.catalog.CatalogSnapshotSource
import com.billp.onepiecetcgmanager.domain.repository.CatalogImportRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class CatalogModule {

    /** The snapshot bundled with the app; downloaded snapshots are given per import. */
    @Binds
    abstract fun bindCatalogSnapshotSource(source: AssetCatalogSnapshotSource): CatalogSnapshotSource

    @Binds
    abstract fun bindCatalogImportRepository(importer: CatalogImporter): CatalogImportRepository
}
