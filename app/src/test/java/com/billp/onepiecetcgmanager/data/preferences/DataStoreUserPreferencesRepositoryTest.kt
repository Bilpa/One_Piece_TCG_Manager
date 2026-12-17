package com.billp.onepiecetcgmanager.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.billp.onepiecetcgmanager.domain.model.CatalogCheck
import com.billp.onepiecetcgmanager.domain.model.CatalogCheckOutcome
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import com.billp.onepiecetcgmanager.domain.model.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant

class DataStoreUserPreferencesRepositoryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val file by lazy { temporaryFolder.root.resolve("user_preferences.preferences_pb") }

    private fun TestScope.dataStore() =
        PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })

    @Test
    fun defaultsUntilSomethingIsStored() = runTest {
        val repository = DataStoreUserPreferencesRepository(dataStore())

        assertEquals(UserPreferences(themeMode = ThemeMode.DARK), repository.preferences.first())
    }

    @Test
    fun storesTheThemeMode() = runTest {
        val repository = DataStoreUserPreferencesRepository(dataStore())

        repository.setThemeMode(ThemeMode.LIGHT)

        assertEquals(ThemeMode.LIGHT, repository.preferences.first().themeMode)
    }

    @Test
    fun anUpdatingCheckIsAlsoTheLatestUpdate() = runTest {
        val repository = DataStoreUserPreferencesRepository(dataStore())
        val updated = CatalogCheck(Instant.parse("2026-12-10T08:00:00Z"), CatalogCheckOutcome.UPDATED)
        val upToDate = CatalogCheck(Instant.parse("2026-12-17T08:00:00Z"), CatalogCheckOutcome.UP_TO_DATE)

        repository.recordCatalogCheck(updated)
        repository.recordCatalogCheck(upToDate)

        val preferences = repository.preferences.first()
        assertEquals(upToDate, preferences.lastCatalogCheck)
        assertEquals(updated.checkedAt, preferences.lastCatalogUpdateAt)
    }

    @Test
    fun anUnknownStoredValueReadsAsTheDefault() = runTest {
        val dataStore = dataStore()
        dataStore.edit { it[stringPreferencesKey("theme_mode")] = "SEPIA" }

        assertEquals(ThemeMode.DARK, DataStoreUserPreferencesRepository(dataStore).preferences.first().themeMode)
    }
}
