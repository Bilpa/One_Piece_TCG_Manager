package com.billp.onepiecetcgmanager.data.images.di

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.billp.onepiecetcgmanager.core.common.di.IoDispatcher
import com.billp.onepiecetcgmanager.data.images.CardImageMapper
import com.billp.onepiecetcgmanager.data.images.CardImageStore
import com.billp.onepiecetcgmanager.data.images.ImageDownloader
import com.billp.onepiecetcgmanager.data.images.LocalImageStorageRepository
import com.billp.onepiecetcgmanager.data.images.OkHttpImageDownloader
import com.billp.onepiecetcgmanager.data.images.SavedImageSyncRequester
import com.billp.onepiecetcgmanager.data.images.WorkManagerSavedImageSyncRequester
import com.billp.onepiecetcgmanager.domain.repository.ImageStorageRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import javax.inject.Singleton

/** Size limit of the downloaded card image cache: 250 MB, as Android displays sizes. */
private const val IMAGE_CACHE_MAX_BYTES = 250_000_000L

/** Folder under the app's cache directory; the system may clear it when storage runs low. */
internal const val IMAGE_CACHE_DIRECTORY = "card_images"

/** Folder under the app's files directory for the images of owned cards. */
internal const val SAVED_IMAGE_DIRECTORY = "card_images"

@Module
@InstallIn(SingletonComponent::class)
object ImageModule {

    @Provides
    @Singleton
    fun provideImageLoader(
        @ApplicationContext context: Context,
        okHttpClient: OkHttpClient,
        cardImageStore: CardImageStore,
        diskCache: DiskCache,
    ): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(CardImageMapper(cardImageStore))
                add(OkHttpNetworkFetcherFactory(callFactory = { okHttpClient }))
            }
            .diskCache { diskCache }
            .build()

    /** Shared by the image loader and the storage screen, which reports its size and clears it. */
    @Provides
    @Singleton
    fun provideImageDiskCache(@ApplicationContext context: Context): DiskCache =
        DiskCache.Builder()
            .directory(context.cacheDir.resolve(IMAGE_CACHE_DIRECTORY).toOkioPath())
            .maxSizeBytes(IMAGE_CACHE_MAX_BYTES)
            .build()

    @Provides
    @Singleton
    fun provideCardImageStore(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): CardImageStore = CardImageStore(context.filesDir.resolve(SAVED_IMAGE_DIRECTORY), ioDispatcher)

    @Provides
    fun provideImageStorageRepository(repository: LocalImageStorageRepository): ImageStorageRepository =
        repository

    @Provides
    fun provideImageDownloader(downloader: OkHttpImageDownloader): ImageDownloader = downloader

    @Provides
    fun provideSavedImageSyncRequester(
        requester: WorkManagerSavedImageSyncRequester,
    ): SavedImageSyncRequester = requester
}
