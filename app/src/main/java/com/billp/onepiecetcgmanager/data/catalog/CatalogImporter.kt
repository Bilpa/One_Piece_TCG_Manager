package com.billp.onepiecetcgmanager.data.catalog

import android.util.Log
import com.billp.onepiecetcgmanager.core.common.di.IoDispatcher
import com.billp.onepiecetcgmanager.data.local.dao.CardDao
import com.billp.onepiecetcgmanager.data.local.dao.CardSetDao
import com.billp.onepiecetcgmanager.data.local.dao.CatalogVersionDao
import com.billp.onepiecetcgmanager.data.mapper.toDomain
import com.billp.onepiecetcgmanager.data.mapper.toEntity
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.repository.CatalogImportRepository
import com.billp.onepiecetcgmanager.domain.repository.TransactionRunner
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Imports a Punk Records snapshot into the catalog tables, from the snapshot bundled with the app
 * or from one given per import, such as a downloaded snapshot.
 *
 * Everything is written in one transaction: sets and cards are upserted, cards of the language
 * that the snapshot no longer contains are archived, and the snapshot version is recorded.
 * Collection entries are never touched.
 */
class CatalogImporter @Inject constructor(
    private val bundledSource: CatalogSnapshotSource,
    private val cardDao: CardDao,
    private val cardSetDao: CardSetDao,
    private val catalogVersionDao: CatalogVersionDao,
    private val transactionRunner: TransactionRunner,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CatalogImportRepository {

    override suspend fun importSnapshot(language: CardLanguage): CatalogImportResult =
        importSnapshot(language, bundledSource)

    /**
     * Imports [language] from [source] if its snapshot is newer than the installed catalog.
     * Callers must not run imports concurrently.
     */
    suspend fun importSnapshot(language: CardLanguage, source: CatalogSnapshotSource): CatalogImportResult =
        withContext(ioDispatcher) {
            try {
                import(language, PunkRecordsSnapshotReader(source))
            } catch (e: Exception) {
                Log.e(TAG, "Catalog import failed for $language", e)
                throw e
            }
        }

    private suspend fun import(language: CardLanguage, reader: PunkRecordsSnapshotReader): CatalogImportResult {
        val manifest = reader.readManifest(language)
        if (!PunkRecordsMapper.isSupportedFormat(manifest.version)) {
            Log.w(TAG, "Unsupported $language snapshot format ${manifest.version}")
            return CatalogImportResult.UnsupportedFormat(language, manifest.version)
        }
        check(manifest.language == PunkRecordsMapper.folder(language)) {
            "Snapshot manifest is for ${manifest.language}, expected ${PunkRecordsMapper.folder(language)}"
        }

        val snapshotVersion = PunkRecordsMapper.toVersion(language, manifest)
        val installed = catalogVersionDao.get(language.name)?.toDomain()
        if (installed != null && !snapshotVersion.generatedAt.isAfter(installed.generatedAt)) {
            return CatalogImportResult.UpToDate(language, installed)
        }

        val packs = reader.readPacks(language)
        val cardsByPack = packs.mapNotNull { pack ->
            val cards = reader.readPackCards(language, pack.id)
            if (cards == null) Log.w(TAG, "No data file for $language pack ${pack.id}; skipped")
            cards?.let { pack.id to it }
        }.toMap()
        val merged = PunkRecordsMapper.mergePacks(cardsByPack)
        merged.duplicates.forEach {
            Log.w(
                TAG,
                "Duplicate $language card ${it.sourceId}: kept pack ${it.keptFromPack}, " +
                    "ignored pack ${it.droppedFromPack}",
            )
        }

        val sets = packs.map { PunkRecordsMapper.toCardSet(language, it).toEntity() }
        val cards = merged.cards.map { PunkRecordsMapper.toCard(language, it).toEntity() }

        val archivedCount = transactionRunner.runInTransaction {
            cardDao.archiveAll(language.name)
            cardSetDao.upsertSets(sets)
            cardDao.upsertCardsWithColors(cards)
            catalogVersionDao.upsert(snapshotVersion.toEntity())
            cardDao.countArchived(language.name)
        }
        Log.i(
            TAG,
            "Imported $language catalog ${snapshotVersion.generatedAt}: ${cards.size} cards, " +
                "${sets.size} sets, $archivedCount archived",
        )
        return CatalogImportResult.Imported(language, snapshotVersion, cards.size, archivedCount)
    }

    private companion object {
        const val TAG = "CatalogImporter"
    }
}
