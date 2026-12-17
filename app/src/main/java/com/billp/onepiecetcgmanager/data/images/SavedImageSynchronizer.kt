package com.billp.onepiecetcgmanager.data.images

import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** What one synchronization did. A run with failures should be retried later. */
data class SavedImageSyncResult(
    val downloaded: Int,
    val deleted: Int,
    val failed: Int,
)

/**
 * Brings the saved images in line with the collection: downloads the images of owned cards that
 * are missing and deletes the images of cards no longer owned.
 */
@Singleton
class SavedImageSynchronizer @Inject constructor(
    private val collectionRepository: CollectionRepository,
    private val imageStore: CardImageStore,
    private val downloader: ImageDownloader,
) {

    /** Runs never overlap, so one run cannot delete what another has just checked. */
    private val mutex = Mutex()

    suspend fun synchronize(): SavedImageSyncResult = mutex.withLock {
        val ownedCards = collectionRepository.observeEntries().first()
            .map { it.card }
            .distinctBy { it.id }
        val ownedIds = ownedCards.mapTo(HashSet()) { it.id }
        val savedIds = imageStore.savedCardIds()

        val unowned = savedIds - ownedIds
        unowned.forEach { imageStore.delete(it) }

        var downloaded = 0
        var failed = 0
        for (card in ownedCards) {
            val url = card.imageUrl
            if (url == null || card.id in savedIds) continue
            try {
                imageStore.save(card.id) { file -> downloader.download(url, file) }
                downloaded++
            } catch (_: IOException) {
                failed++
            }
        }
        SavedImageSyncResult(downloaded = downloaded, deleted = unowned.size, failed = failed)
    }
}
