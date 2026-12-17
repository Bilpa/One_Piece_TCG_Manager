package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.model.CatalogImportStatus
import com.billp.onepiecetcgmanager.domain.repository.CatalogImportRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Imports the catalog snapshot for every supported language when it is newer than the installed
 * catalog. Runs at app start, so a newer snapshot bundled with an app update is picked up
 * automatically. A failure in one language does not stop the others.
 */
@Singleton
class EnsureCatalogImported @Inject constructor(
    private val repository: CatalogImportRepository,
    private val importLock: CatalogImportLock,
) {
    private val mutableStatus = MutableStateFlow<CatalogImportStatus>(CatalogImportStatus.Idle)

    /** The latest import's progress, for loading and error UI. */
    val status: StateFlow<CatalogImportStatus> = mutableStatus.asStateFlow()

    /**
     * Runs after any other import, including a catalog update; a later call finds the catalog up
     * to date.
     */
    suspend operator fun invoke(): List<CatalogImportResult> = importLock.withLock {
        mutableStatus.value = CatalogImportStatus.Importing
        try {
            val results = CardLanguage.entries.map { language -> importLanguage(language) }
            mutableStatus.value = CatalogImportStatus.Finished(results)
            results
        } catch (e: CancellationException) {
            mutableStatus.value = CatalogImportStatus.Idle
            throw e
        }
    }

    private suspend fun importLanguage(language: CardLanguage): CatalogImportResult =
        try {
            repository.importSnapshot(language)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CatalogImportResult.Failed(language, e.message ?: e::class.java.simpleName)
        }
}
