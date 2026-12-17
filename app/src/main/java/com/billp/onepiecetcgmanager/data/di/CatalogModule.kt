package com.billp.onepiecetcgmanager.data.di

import com.billp.onepiecetcgmanager.data.catalog.AssetCatalogSnapshotSource
import com.billp.onepiecetcgmanager.data.catalog.CatalogImporter
import com.billp.onepiecetcgmanager.data.catalog.CatalogSnapshotSource
import com.billp.onepiecetcgmanager.data.catalog.SnapshotImporter
import com.billp.onepiecetcgmanager.data.catalog.remote.RemoteCatalogUpdater
import com.billp.onepiecetcgmanager.domain.repository.CatalogImportRepository
import com.billp.onepiecetcgmanager.domain.repository.CatalogUpdateRepository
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

    @Binds
    abstract fun bindSnapshotImporter(importer: CatalogImporter): SnapshotImporter

    @Binds
    abstract fun bindCatalogUpdateRepository(updater: RemoteCatalogUpdater): CatalogUpdateRepository
}
