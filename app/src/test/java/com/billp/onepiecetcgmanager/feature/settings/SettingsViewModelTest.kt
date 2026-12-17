package com.billp.onepiecetcgmanager.feature.settings

import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCatalogImportRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeUserPreferencesRepository
import com.billp.onepiecetcgmanager.domain.fake.MutableClock
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogCheck
import com.billp.onepiecetcgmanager.domain.model.CatalogCheckOutcome
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.model.CatalogUpdateStatus
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.ImageStorageUsage
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import com.billp.onepiecetcgmanager.domain.repository.CatalogUpdateRepository
import com.billp.onepiecetcgmanager.domain.repository.ImageStorageRepository
import com.billp.onepiecetcgmanager.domain.usecase.CatalogImportLock
import com.billp.onepiecetcgmanager.domain.usecase.CheckForCatalogUpdate
import com.billp.onepiecetcgmanager.domain.usecase.EnsureCatalogImported
import com.billp.onepiecetcgmanager.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val installed = Instant.parse("2026-12-10T12:00:00Z")
    private val published = Instant.parse("2026-12-16T12:00:00Z")
    private val clock = MutableClock(Instant.parse("2026-12-17T10:00:00Z"))

    private val catalog = FakeCardCatalogRepository(
        versions = mapOf(CardLanguage.ENGLISH to CatalogVersion(CardLanguage.ENGLISH, installed)),
    )
    private val preferences = FakeUserPreferencesRepository()
    private val importLock = CatalogImportLock()
    private val updates = FakeUpdateRepository()
    private val storage = FakeImageStorageRepository()

    /** Imports a newer English catalog into [catalog] when asked to update. */
    private inner class FakeUpdateRepository : CatalogUpdateRepository {
        var gate: CompletableDeferred<Unit>? = null
        var failure: Exception? = null
        var calls = 0

        override suspend fun updateFromRemote(): List<CatalogImportResult> {
            calls++
            gate?.await()
            failure?.let { throw it }
            val version = CatalogVersion(CardLanguage.ENGLISH, published)
            catalog.versions = mapOf(CardLanguage.ENGLISH to version)
            return listOf(
                CatalogImportResult.Imported(CardLanguage.ENGLISH, version, cardCount = 10, archivedCount = 0),
                CatalogImportResult.UpToDate(CardLanguage.JAPANESE, CatalogVersion(CardLanguage.JAPANESE, installed)),
            )
        }
    }

    private class FakeImageStorageRepository : ImageStorageRepository {
        var usage = ImageStorageUsage(savedBytes = 3_000, cachedBytes = 50_000, cacheLimitBytes = 250_000_000)
        var clearGate: CompletableDeferred<Unit>? = null

        override suspend fun usage(): ImageStorageUsage = usage

        override suspend fun clearCache() {
            clearGate?.await()
            usage = usage.copy(cachedBytes = 0)
        }
    }

    private val checkForCatalogUpdate = CheckForCatalogUpdate(updates, preferences, importLock, clock)

    private fun TestScope.viewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(
            preferencesRepository = preferences,
            checkForCatalogUpdate = checkForCatalogUpdate,
            ensureCatalogImported = EnsureCatalogImported(FakeCatalogImportRepository(), importLock),
            catalogRepository = catalog,
            imageStorageRepository = storage,
            applicationScope = backgroundScope,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        viewModel.onScreenShown()
        return viewModel
    }

    @Test
    fun showsPreferencesInstalledCatalogsAndImageStorage() = runTest {
        val viewModel = viewModel()

        val state = viewModel.uiState.value
        assertEquals(ThemeMode.DARK, state.themeMode)
        assertEquals(
            mapOf(
                CardLanguage.ENGLISH to CatalogVersion(CardLanguage.ENGLISH, installed),
                CardLanguage.JAPANESE to null,
            ),
            state.installedCatalogs,
        )
        assertNull(state.lastCatalogCheck)
        assertEquals(storage.usage, state.imageStorage)
        assertTrue(state.canClearCache)
    }

    @Test
    fun imageSizesAreReadAgainEachTimeTheScreenIsShown() = runTest {
        val viewModel = viewModel()
        storage.usage = storage.usage.copy(cachedBytes = 80_000)

        viewModel.onScreenShown()

        assertEquals(80_000L, viewModel.uiState.value.imageStorage?.cachedBytes)
    }

    @Test
    fun selectingAThemeStoresIt() = runTest {
        val viewModel = viewModel()

        viewModel.onThemeModeSelected(ThemeMode.LIGHT)

        assertEquals(ThemeMode.LIGHT, viewModel.uiState.value.themeMode)
    }

    @Test
    fun checkingForUpdatesShowsProgressThenTheResultAndNewVersion() = runTest {
        updates.gate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.onCheckForUpdates()
        runCurrent()
        assertTrue(viewModel.uiState.value.isCheckingForUpdates)

        updates.gate!!.complete(Unit)
        runCurrent()
        val state = viewModel.uiState.value
        assertEquals(CatalogCheckOutcome.UPDATED, (state.updateStatus as CatalogUpdateStatus.Finished).outcome)
        assertEquals(CatalogCheck(clock.now, CatalogCheckOutcome.UPDATED), state.lastCatalogCheck)
        assertEquals(clock.now, state.lastCatalogUpdateAt)
        assertEquals(published, state.installedCatalogs[CardLanguage.ENGLISH]?.generatedAt)
    }

    @Test
    fun aSecondRequestWhileCheckingIsIgnored() = runTest {
        updates.gate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.onCheckForUpdates()
        runCurrent()
        viewModel.onCheckForUpdates()
        updates.gate!!.complete(Unit)
        runCurrent()

        assertEquals(1, updates.calls)
    }

    @Test
    fun aCheckThatFailsUnexpectedlyReturnsToIdle() = runTest {
        updates.failure = IOException("Disk full")
        val viewModel = viewModel()

        viewModel.onCheckForUpdates()
        runCurrent()

        assertEquals(CatalogUpdateStatus.Idle, viewModel.uiState.value.updateStatus)
        assertNull(viewModel.uiState.value.lastCatalogCheck)
    }

    @Test
    fun clearingTheCacheShowsProgressThenTheNewSizes() = runTest {
        storage.clearGate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.onClearCache()
        assertTrue(viewModel.uiState.value.isClearingCache)
        assertFalse(viewModel.uiState.value.canClearCache)

        storage.clearGate!!.complete(Unit)
        val state = viewModel.uiState.value
        assertFalse(state.isClearingCache)
        assertEquals(0L, state.imageStorage?.cachedBytes)
        assertEquals(3_000L, state.imageStorage?.savedBytes)
        assertFalse(state.canClearCache)
    }
}
