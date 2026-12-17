package com.billp.onepiecetcgmanager.data.images

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Runs one synchronization of the saved images, asking to be retried when a download failed. */
@HiltWorker
class SavedImageSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val synchronizer: SavedImageSynchronizer,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val result = synchronizer.synchronize()
        return if (result.failed > 0) Result.retry() else Result.success()
    }
}
