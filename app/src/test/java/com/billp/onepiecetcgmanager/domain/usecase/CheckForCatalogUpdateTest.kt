package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.fake.FakeUserPreferencesRepository
import com.billp.onepiecetcgmanager.domain.fake.MutableClock
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogCheck
import com.billp.onepiecetcgmanager.domain.model.CatalogCheckOutcome
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.model.CatalogUpdateStatus
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.checkOutcome
import com.billp.onepiecetcgmanager.domain.repository.CatalogUpdateRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class CheckForCatalogUpdateTest {

    private val version = Instant.parse("2026-12-14T12:00:00Z")
    private val clock = MutableClock(Instant.parse("2026-12-17T10:00:00Z"))
    private val preferences = FakeUserPreferencesRepository()
    private val importLock = CatalogImportLock()

    private class FakeUpdateRepository(var results: List<CatalogImportResult>) : CatalogUpdateRepository {
        var calls = 0
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun updateFromRemote(): List<CatalogImportResult> {
            calls++
            gate?.await()
            return results
        }
    }

    private fun imported(language: CardLanguage) =
        CatalogImportResult.Imported(language, CatalogVersion(language, version), cardCount = 10, archivedCount = 0)

    private fun upToDate(language: CardLanguage) =
        CatalogImportResult.UpToDate(language, CatalogVersion(language, version))

    private fun failed(language: CardLanguage) = CatalogImportResult.Failed(language, "No connection")

    @Test
    fun recordsTheCheckAndReportsItsOutcome() = runTest {
        val results = listOf(imported(CardLanguage.ENGLISH), upToDate(CardLanguage.JAPANESE))
        val check = CheckForCatalogUpdate(FakeUpdateRepository(results), preferences, importLock, clock)

        assertEquals(results, check())

        assertEquals(CatalogUpdateStatus.Finished(results, CatalogCheckOutcome.UPDATED), check.status.value)
        assertEquals(CatalogCheck(clock.now, CatalogCheckOutcome.UPDATED), preferences.preferences.value.lastCatalogCheck)
        assertEquals(clock.now, preferences.preferences.value.lastCatalogUpdateAt)
    }

    @Test
    fun waitsForAnotherImportToFinish() = runTest {
        val repository = FakeUpdateRepository(listOf(upToDate(CardLanguage.ENGLISH), upToDate(CardLanguage.JAPANESE)))
        val check = CheckForCatalogUpdate(repository, preferences, importLock, clock)
        val otherImport = CompletableDeferred<Unit>()
        launch { importLock.withLock { otherImport.await() } }
        runCurrent()

        launch { check() }
        runCurrent()
        assertEquals(CatalogUpdateStatus.Checking, check.status.value)
        assertEquals(0, repository.calls)

        otherImport.complete(Unit)
        runCurrent()
        assertEquals(1, repository.calls)
        assertEquals(CatalogCheckOutcome.UP_TO_DATE, (check.status.value as CatalogUpdateStatus.Finished).outcome)
    }

    @Test
    fun aCancelledCheckIsNotRecorded() = runTest {
        val repository = FakeUpdateRepository(listOf(imported(CardLanguage.ENGLISH)))
        repository.gate = CompletableDeferred()
        val check = CheckForCatalogUpdate(repository, preferences, importLock, clock)

        val job = launch { check() }
        runCurrent()
        job.cancel()
        runCurrent()

        assertEquals(CatalogUpdateStatus.Idle, check.status.value)
        assertNull(preferences.preferences.value.lastCatalogCheck)
    }

    @Test
    fun theOutcomeSummarizesEveryLanguage() {
        val unsupported = CatalogImportResult.UnsupportedFormat(CardLanguage.JAPANESE, "3.0")

        assertEquals(
            CatalogCheckOutcome.UPDATED,
            listOf(imported(CardLanguage.ENGLISH), failed(CardLanguage.JAPANESE)).checkOutcome(),
        )
        assertEquals(
            CatalogCheckOutcome.FAILED,
            listOf(upToDate(CardLanguage.ENGLISH), failed(CardLanguage.JAPANESE)).checkOutcome(),
        )
        assertEquals(CatalogCheckOutcome.FAILED, listOf(upToDate(CardLanguage.ENGLISH), unsupported).checkOutcome())
        assertEquals(
            CatalogCheckOutcome.UP_TO_DATE,
            listOf(upToDate(CardLanguage.ENGLISH), upToDate(CardLanguage.JAPANESE)).checkOutcome(),
        )
    }
}
