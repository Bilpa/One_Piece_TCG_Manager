package com.billp.onepiecetcgmanager.domain.fake

import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CatalogCheck
import com.billp.onepiecetcgmanager.domain.model.CatalogCheckOutcome
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import com.billp.onepiecetcgmanager.domain.model.UserPreferences
import com.billp.onepiecetcgmanager.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class FakeUserPreferencesRepository(initial: UserPreferences = UserPreferences()) : UserPreferencesRepository {

    private val state = MutableStateFlow(initial)

    override val preferences: StateFlow<UserPreferences> = state

    override suspend fun setThemeMode(mode: ThemeMode) {
        state.update { it.copy(themeMode = mode) }
    }

    override suspend fun recordCatalogCheck(check: CatalogCheck) {
        state.update {
            it.copy(
                lastCatalogCheck = check,
                lastCatalogUpdateAt = if (check.outcome == CatalogCheckOutcome.UPDATED) {
                    check.checkedAt
                } else {
                    it.lastCatalogUpdateAt
                },
            )
        }
    }

    override suspend fun setCatalogDisplayMode(mode: CardDisplayMode) {
        state.update { it.copy(catalogDisplayMode = mode) }
    }

    override suspend fun setCollectionDisplayMode(mode: CardDisplayMode) {
        state.update { it.copy(collectionDisplayMode = mode) }
    }
}
