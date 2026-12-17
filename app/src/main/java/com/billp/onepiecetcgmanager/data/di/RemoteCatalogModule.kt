package com.billp.onepiecetcgmanager.data.di

import android.content.Context
import com.billp.onepiecetcgmanager.data.catalog.remote.CatalogUpdateStaging
import com.billp.onepiecetcgmanager.data.catalog.remote.PunkRecordsRemote
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.HttpUrl.Companion.toHttpUrl

/** Folder under the app's cache directory for downloaded snapshots awaiting import. */
private const val CATALOG_UPDATE_DIRECTORY = "catalog-update"

@Module
@InstallIn(SingletonComponent::class)
object RemoteCatalogModule {

    @Provides
    fun providePunkRecordsRemote(): PunkRecordsRemote = PunkRecordsRemote(
        apiBaseUrl = "https://api.github.com/repos/buhbbl/punk-records".toHttpUrl(),
        rawBaseUrl = "https://raw.githubusercontent.com/buhbbl/punk-records".toHttpUrl(),
        branch = "main",
    )

    @Provides
    fun provideCatalogUpdateStaging(@ApplicationContext context: Context): CatalogUpdateStaging =
        CatalogUpdateStaging(context.cacheDir.resolve(CATALOG_UPDATE_DIRECTORY))
}
