package com.billp.onepiecetcgmanager.data.catalog.remote

import com.billp.onepiecetcgmanager.core.common.di.IoDispatcher
import com.billp.onepiecetcgmanager.data.catalog.FileCatalogSnapshotSource
import com.billp.onepiecetcgmanager.data.catalog.PunkRecordsMapper
import com.billp.onepiecetcgmanager.data.catalog.SnapshotImporter
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import com.billp.onepiecetcgmanager.domain.repository.CatalogUpdateRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import javax.inject.Inject

/** The folder where downloaded snapshots are kept until they are imported. */
data class CatalogUpdateStaging(val directory: File)

/**
 * Updates the catalog from the latest published Punk Records snapshot. Only each language's
 * manifest is downloaded first; the rest of a language is downloaded only when its snapshot is
 * newer than the installed one. A language is imported only after all its files have downloaded,
 * so a failed download leaves its catalog unchanged.
 */
class RemoteCatalogUpdater @Inject constructor(
    private val downloader: RemoteCatalogSnapshotDownloader,
    private val importer: SnapshotImporter,
    private val catalogRepository: CardCatalogRepository,
    private val staging: CatalogUpdateStaging,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CatalogUpdateRepository {

    override suspend fun updateFromRemote(): List<CatalogImportResult> {
        val commit = try {
            downloader.latestCommit()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return CardLanguage.entries.map { CatalogImportResult.Failed(it, e.reason()) }
        }
        return try {
            // Leftovers of an update interrupted by the process being stopped.
            withContext(ioDispatcher) { staging.directory.deleteRecursively() }
            val directory = staging.directory.resolve(commit)
            CardLanguage.entries.map { language -> update(language, commit, directory) }
        } finally {
            withContext(NonCancellable + ioDispatcher) { staging.directory.deleteRecursively() }
        }
    }

    private suspend fun update(language: CardLanguage, commit: String, directory: File): CatalogImportResult =
        try {
            val manifest = downloader.downloadManifest(commit, language, directory)
            val installed = catalogRepository.installedVersion(language)
            when {
                !PunkRecordsMapper.isSupportedFormat(manifest.version) ->
                    CatalogImportResult.UnsupportedFormat(language, manifest.version)
                installed != null && !Instant.ofEpochSecond(manifest.generatedAt).isAfter(installed.generatedAt) ->
                    CatalogImportResult.UpToDate(language, installed)
                else -> {
                    downloader.downloadPacks(commit, language, directory)
                    importer.importSnapshot(language, FileCatalogSnapshotSource(directory))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CatalogImportResult.Failed(language, e.reason())
        }

    private fun Exception.reason(): String = message ?: this::class.java.simpleName
}
