package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.CatalogCheck
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.model.CatalogUpdateStatus
import com.billp.onepiecetcgmanager.domain.model.checkOutcome
import com.billp.onepiecetcgmanager.domain.repository.CatalogUpdateRepository
import com.billp.onepiecetcgmanager.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Checks for a newer published catalog and imports it, for the Settings action and the periodic
 * background check alike. Waits for any other import to finish first, then records when the
 * check ran and its outcome.
 */
@Singleton
class CheckForCatalogUpdate @Inject constructor(
    private val updateRepository: CatalogUpdateRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val importLock: CatalogImportLock,
    private val clock: Clock,
) {
    private val mutableStatus = MutableStateFlow<CatalogUpdateStatus>(CatalogUpdateStatus.Idle)

    /** The latest check's progress, whichever trigger started it. */
    val status: StateFlow<CatalogUpdateStatus> = mutableStatus.asStateFlow()

    suspend operator fun invoke(): List<CatalogImportResult> {
        mutableStatus.value = CatalogUpdateStatus.Checking
        try {
            val results = importLock.withLock { updateRepository.updateFromRemote() }
            val outcome = results.checkOutcome()
            preferencesRepository.recordCatalogCheck(CatalogCheck(clock.instant(), outcome))
            mutableStatus.value = CatalogUpdateStatus.Finished(results, outcome)
            return results
        } catch (e: Throwable) {
            // Cancelled, or the outcome could not be recorded: no result to show.
            mutableStatus.value = CatalogUpdateStatus.Idle
            throw e
        }
    }
}
