package com.billp.onepiecetcgmanager.data.images

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Name of the unique work that synchronizes the saved images. */
const val SAVED_IMAGE_SYNC_WORK = "saved-card-images"

/** Delay before the first retry of a synchronization with failed downloads; it doubles each time. */
private const val RETRY_BACKOFF_SECONDS = 30L

/** Asks for the saved images to be synchronized in the background. */
fun interface SavedImageSyncRequester {
    fun requestSync()
}

/**
 * Runs the synchronization as unique work once a network is available. A new request replaces a
 * pending or running one, which would be working from an outdated collection.
 */
class WorkManagerSavedImageSyncRequester @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : SavedImageSyncRequester {

    override fun requestSync() {
        val request = OneTimeWorkRequestBuilder<SavedImageSyncWorker>()
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, RETRY_BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(SAVED_IMAGE_SYNC_WORK, ExistingWorkPolicy.REPLACE, request)
    }
}

/** Keeps the saved images in line with the collection while the app runs. */
class SavedImageSyncScheduler @Inject constructor(
    private val collectionRepository: CollectionRepository,
    private val imageStore: CardImageStore,
    private val requester: SavedImageSyncRequester,
) {

    /**
     * Requests a synchronization now, which also catches up on changes made while work could not
     * run, and again whenever a card is added to or leaves the collection. Never returns.
     */
    suspend fun keepImagesInSync() {
        // Reads the saved images early, so they are used from the first screen on.
        imageStore.savedCardIds()
        collectionRepository.observeOwnedQuantities()
            .map { it.keys }
            .distinctUntilChanged()
            .collect { requester.requestSync() }
    }
}
