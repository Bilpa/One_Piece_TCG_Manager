package com.billp.onepiecetcgmanager.domain.usecase

import app.cash.turbine.test
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.model.CatalogImportStatus
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.repository.CatalogImportRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Instant

class EnsureCatalogImportedTest {

    private val version = Instant.parse("2026-12-14T12:00:00Z")

    private class FakeImportRepository(
        private val outcomes: Map<CardLanguage, () -> CatalogImportResult>,
    ) : CatalogImportRepository {
        val imported = mutableListOf<CardLanguage>()
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun importSnapshot(language: CardLanguage): CatalogImportResult {
            gate?.await()
            imported += language
            return outcomes.getValue(language)()
        }
    }

    private fun imported(language: CardLanguage) =
        CatalogImportResult.Imported(language, CatalogVersion(language, version), cardCount = 10, archivedCount = 0)

    @Test
    fun importsEveryLanguageAndReportsFinished() = runTest {
        val repository = FakeImportRepository(
            mapOf(
                CardLanguage.ENGLISH to { imported(CardLanguage.ENGLISH) },
                CardLanguage.JAPANESE to {
                    CatalogImportResult.UpToDate(CardLanguage.JAPANESE, CatalogVersion(CardLanguage.JAPANESE, version))
                },
            ),
        )
        val ensureImported = EnsureCatalogImported(repository, CatalogImportLock())

        val results = ensureImported()

        assertEquals(listOf(CardLanguage.ENGLISH, CardLanguage.JAPANESE), repository.imported)
        val status = ensureImported.status.value as CatalogImportStatus.Finished
        assertEquals(results, status.results)
        assertFalse(status.hasFailures)
    }

    @Test
    fun aFailingLanguageIsReportedAndTheOthersStillImport() = runTest {
        val repository = FakeImportRepository(
            mapOf(
                CardLanguage.ENGLISH to { throw IOException("Broken asset") },
                CardLanguage.JAPANESE to { imported(CardLanguage.JAPANESE) },
            ),
        )
        val ensureImported = EnsureCatalogImported(repository, CatalogImportLock())

        val results = ensureImported()

        assertEquals(
            listOf(CatalogImportResult.Failed(CardLanguage.ENGLISH, "Broken asset"), imported(CardLanguage.JAPANESE)),
            results,
        )
        assertTrue((ensureImported.status.value as CatalogImportStatus.Finished).hasFailures)
    }

    @Test
    fun unsupportedFormatCountsAsAFailure() {
        val status = CatalogImportStatus.Finished(
            listOf(CatalogImportResult.UnsupportedFormat(CardLanguage.ENGLISH, "3.0")),
        )

        assertTrue(status.hasFailures)
    }

    @Test
    fun statusMovesFromIdleThroughImportingToFinished() = runTest {
        val repository = FakeImportRepository(
            mapOf(
                CardLanguage.ENGLISH to { imported(CardLanguage.ENGLISH) },
                CardLanguage.JAPANESE to { imported(CardLanguage.JAPANESE) },
            ),
        ).apply { gate = CompletableDeferred() }
        val ensureImported = EnsureCatalogImported(repository, CatalogImportLock())

        ensureImported.status.test {
            assertEquals(CatalogImportStatus.Idle, awaitItem())

            launch { ensureImported() }
            assertEquals(CatalogImportStatus.Importing, awaitItem())

            repository.gate!!.complete(Unit)
            assertTrue(awaitItem() is CatalogImportStatus.Finished)
        }
    }
}
