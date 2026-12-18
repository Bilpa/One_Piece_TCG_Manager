package com.billp.onepiecetcgmanager.domain.repository

import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CatalogCheck
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import com.billp.onepiecetcgmanager.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

/** Stores the user's preferences on the device. */
interface UserPreferencesRepository {

    /** The current preferences; defaults until something has been stored. */
    val preferences: Flow<UserPreferences>

    suspend fun setThemeMode(mode: ThemeMode)

    /** Records [check] as the latest catalog check, and as the latest update if it updated the catalog. */
    suspend fun recordCatalogCheck(check: CatalogCheck)

    suspend fun setCatalogDisplayMode(mode: CardDisplayMode)

    suspend fun setCollectionDisplayMode(mode: CardDisplayMode)
}
