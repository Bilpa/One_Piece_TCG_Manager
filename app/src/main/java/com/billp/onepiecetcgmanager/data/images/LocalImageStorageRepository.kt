package com.billp.onepiecetcgmanager.data.images

import coil3.disk.DiskCache
import com.billp.onepiecetcgmanager.core.common.di.IoDispatcher
import com.billp.onepiecetcgmanager.domain.model.ImageStorageUsage
import com.billp.onepiecetcgmanager.domain.repository.ImageStorageRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Reports and clears the saved images in [CardImageStore] and the image loader's [DiskCache]. */
class LocalImageStorageRepository @Inject constructor(
    private val imageStore: CardImageStore,
    private val diskCache: DiskCache,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ImageStorageRepository {

    override suspend fun usage(): ImageStorageUsage = ImageStorageUsage(
        savedBytes = imageStore.sizeBytes(),
        cachedBytes = withContext(ioDispatcher) { diskCache.size },
        cacheLimitBytes = diskCache.maxSize,
    )

    override suspend fun clearCache() {
        withContext(ioDispatcher) { diskCache.clear() }
    }
}
