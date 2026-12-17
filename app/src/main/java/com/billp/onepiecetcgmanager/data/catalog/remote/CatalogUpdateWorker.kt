package com.billp.onepiecetcgmanager.data.catalog.remote

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.usecase.CheckForCatalogUpdate
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Name of the unique periodic work that checks for catalog updates. */
const val CATALOG_UPDATE_WORK = "catalog-update"

private const val CHECK_INTERVAL_DAYS = 7L

/** The first check waits a day, so a fresh install starts from its bundled catalog. */
private const val FIRST_CHECK_DELAY_DAYS = 1L

/** Delay before retrying a check that failed, for example on a flaky network; it doubles each time. */
private const val RETRY_BACKOFF_MINUTES = 15L

/**
 * Runs one catalog update check. Retries later when a language could not be downloaded or
 * imported; a snapshot in an unsupported format is not retried, as retrying would not help.
 */
@HiltWorker
class CatalogUpdateWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val checkForCatalogUpdate: CheckForCatalogUpdate,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val results = checkForCatalogUpdate()
        return if (results.any { it is CatalogImportResult.Failed }) Result.retry() else Result.success()
    }
}

/** Schedules the weekly background catalog update check. */
class CatalogUpdateScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    /** Keeps an existing schedule, so app starts do not postpone the next check. */
    fun schedule() {
        val request = PeriodicWorkRequestBuilder<CatalogUpdateWorker>(CHECK_INTERVAL_DAYS, TimeUnit.DAYS)
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .setInitialDelay(FIRST_CHECK_DELAY_DAYS, TimeUnit.DAYS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, RETRY_BACKOFF_MINUTES, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(CATALOG_UPDATE_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
