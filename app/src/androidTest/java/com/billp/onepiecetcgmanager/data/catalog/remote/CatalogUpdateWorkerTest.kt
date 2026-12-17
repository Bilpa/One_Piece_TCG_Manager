package com.billp.onepiecetcgmanager.data.catalog.remote

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CatalogCheck
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import com.billp.onepiecetcgmanager.domain.model.UserPreferences
import com.billp.onepiecetcgmanager.domain.repository.CatalogUpdateRepository
import com.billp.onepiecetcgmanager.domain.repository.UserPreferencesRepository
import com.billp.onepiecetcgmanager.domain.usecase.CatalogImportLock
import com.billp.onepiecetcgmanager.domain.usecase.CheckForCatalogUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class CatalogUpdateWorkerTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val version = CatalogVersion(CardLanguage.ENGLISH, Instant.parse("2026-12-14T12:00:00Z"))

    private val preferences = object : UserPreferencesRepository {
        override val preferences: Flow<UserPreferences> = MutableStateFlow(UserPreferences())
        override suspend fun setThemeMode(mode: ThemeMode) = Unit
        override suspend fun recordCatalogCheck(check: CatalogCheck) = Unit
        override suspend fun setCatalogDisplayMode(mode: CardDisplayMode) = Unit
        override suspend fun setCollectionDisplayMode(mode: CardDisplayMode) = Unit
    }

    private fun worker(vararg results: CatalogImportResult): CatalogUpdateWorker {
        val updates = object : CatalogUpdateRepository {
            override suspend fun updateFromRemote(): List<CatalogImportResult> = results.toList()
        }
        val check = CheckForCatalogUpdate(updates, preferences, CatalogImportLock(), Clock.systemUTC())
        return TestListenableWorkerBuilder<CatalogUpdateWorker>(context)
            .setWorkerFactory(
                object : WorkerFactory() {
                    override fun createWorker(
                        appContext: Context,
                        workerClassName: String,
                        workerParameters: WorkerParameters,
                    ): ListenableWorker = CatalogUpdateWorker(appContext, workerParameters, check)
                },
            )
            .build()
    }

    @Test
    fun succeedsWhenEveryLanguageWasChecked() = runTest {
        val result = worker(
            CatalogImportResult.Imported(CardLanguage.ENGLISH, version, cardCount = 10, archivedCount = 0),
            CatalogImportResult.UpToDate(CardLanguage.JAPANESE, version.copy(language = CardLanguage.JAPANESE)),
        ).doWork()

        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun asksToBeRetriedWhenALanguageFailed() = runTest {
        val result = worker(
            CatalogImportResult.Failed(CardLanguage.ENGLISH, "No connection"),
            CatalogImportResult.UpToDate(CardLanguage.JAPANESE, version.copy(language = CardLanguage.JAPANESE)),
        ).doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
    }

    @Test
    fun anUnsupportedFormatIsNotRetried() = runTest {
        val result = worker(
            CatalogImportResult.UnsupportedFormat(CardLanguage.ENGLISH, "3.0"),
            CatalogImportResult.UpToDate(CardLanguage.JAPANESE, version.copy(language = CardLanguage.JAPANESE)),
        ).doWork()

        assertEquals(ListenableWorker.Result.success(), result)
    }
}
