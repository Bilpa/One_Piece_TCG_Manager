package com.billp.onepiecetcgmanager.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CatalogCheck
import com.billp.onepiecetcgmanager.domain.model.CatalogCheckOutcome
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import com.billp.onepiecetcgmanager.domain.model.UserPreferences
import com.billp.onepiecetcgmanager.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.Instant
import javax.inject.Inject

/**
 * Keeps the preferences in a Preferences DataStore. Enums are stored by name, so an unknown or
 * missing value reads as the default.
 */
class DataStoreUserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesRepository {

    override val preferences: Flow<UserPreferences> = dataStore.data
        // An unreadable file falls back to the defaults rather than failing every screen.
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it.toUserPreferences() }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun recordCatalogCheck(check: CatalogCheck) {
        dataStore.edit {
            it[CATALOG_CHECKED_AT] = check.checkedAt.toEpochMilli()
            it[CATALOG_CHECK_OUTCOME] = check.outcome.name
            if (check.outcome == CatalogCheckOutcome.UPDATED) {
                it[CATALOG_UPDATED_AT] = check.checkedAt.toEpochMilli()
            }
        }
    }

    override suspend fun setCatalogDisplayMode(mode: CardDisplayMode) {
        dataStore.edit { it[CATALOG_DISPLAY_MODE] = mode.name }
    }

    override suspend fun setCollectionDisplayMode(mode: CardDisplayMode) {
        dataStore.edit { it[COLLECTION_DISPLAY_MODE] = mode.name }
    }

    private fun Preferences.toUserPreferences(): UserPreferences {
        val defaults = UserPreferences()
        val checkedAt = this[CATALOG_CHECKED_AT]
        val outcome = enumValueOrNull<CatalogCheckOutcome>(this[CATALOG_CHECK_OUTCOME])
        return UserPreferences(
            themeMode = enumValueOrNull<ThemeMode>(this[THEME_MODE]) ?: defaults.themeMode,
            lastCatalogCheck = if (checkedAt != null && outcome != null) {
                CatalogCheck(Instant.ofEpochMilli(checkedAt), outcome)
            } else {
                null
            },
            lastCatalogUpdateAt = this[CATALOG_UPDATED_AT]?.let(Instant::ofEpochMilli),
            catalogDisplayMode = enumValueOrNull<CardDisplayMode>(this[CATALOG_DISPLAY_MODE])
                ?: defaults.catalogDisplayMode,
            collectionDisplayMode = enumValueOrNull<CardDisplayMode>(this[COLLECTION_DISPLAY_MODE])
                ?: defaults.collectionDisplayMode,
        )
    }

    private inline fun <reified T : Enum<T>> enumValueOrNull(name: String?): T? =
        enumValues<T>().firstOrNull { it.name == name }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CATALOG_CHECKED_AT = longPreferencesKey("catalog_checked_at")
        val CATALOG_CHECK_OUTCOME = stringPreferencesKey("catalog_check_outcome")
        val CATALOG_UPDATED_AT = longPreferencesKey("catalog_updated_at")
        val CATALOG_DISPLAY_MODE = stringPreferencesKey("catalog_display_mode")
        val COLLECTION_DISPLAY_MODE = stringPreferencesKey("collection_display_mode")
    }
}
