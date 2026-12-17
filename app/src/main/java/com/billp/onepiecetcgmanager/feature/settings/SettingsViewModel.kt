package com.billp.onepiecetcgmanager.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billp.onepiecetcgmanager.core.common.di.ApplicationScope
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogUpdateStatus
import com.billp.onepiecetcgmanager.domain.model.ImageStorageUsage
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import com.billp.onepiecetcgmanager.domain.repository.ImageStorageRepository
import com.billp.onepiecetcgmanager.domain.repository.UserPreferencesRepository
import com.billp.onepiecetcgmanager.domain.usecase.CheckForCatalogUpdate
import com.billp.onepiecetcgmanager.domain.usecase.EnsureCatalogImported
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val checkForCatalogUpdate: CheckForCatalogUpdate,
    ensureCatalogImported: EnsureCatalogImported,
    private val catalogRepository: CardCatalogRepository,
    private val imageStorageRepository: ImageStorageRepository,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    private val imageStorage = MutableStateFlow<ImageStorageUsage?>(null)
    private val isClearingCache = MutableStateFlow(false)

    /** Read again whenever an import or update check changes state, so it is current afterwards. */
    private val installedCatalogs = combine(ensureCatalogImported.status, checkForCatalogUpdate.status) { _, _ -> }
        .map { CardLanguage.entries.associateWith { catalogRepository.installedVersion(it) } }
        .distinctUntilChanged()

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        installedCatalogs,
        checkForCatalogUpdate.status,
        imageStorage,
        isClearingCache,
    ) { preferences, catalogs, updateStatus, storage, clearing ->
        SettingsUiState(
            themeMode = preferences.themeMode,
            installedCatalogs = catalogs,
            lastCatalogCheck = preferences.lastCatalogCheck,
            lastCatalogUpdateAt = preferences.lastCatalogUpdateAt,
            updateStatus = updateStatus,
            imageStorage = storage,
            isClearingCache = clearing,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    /**
     * Reads the image sizes again. Called whenever the screen is shown, because images are cached
     * while browsing other tabs and this ViewModel outlives those visits.
     */
    fun onScreenShown() {
        viewModelScope.launch { refreshImageStorage() }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    /** Runs in the application's scope, so the check finishes even if the user leaves Settings. */
    fun onCheckForUpdates() {
        if (checkForCatalogUpdate.status.value is CatalogUpdateStatus.Checking) return
        applicationScope.launch {
            try {
                checkForCatalogUpdate()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The check failed before it had a result to record; its status returns to idle.
            }
        }
    }

    fun onClearCache() {
        if (isClearingCache.value) return
        isClearingCache.value = true
        viewModelScope.launch {
            try {
                try {
                    imageStorageRepository.clearCache()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // The sizes read next show what could not be cleared.
                }
                refreshImageStorage()
            } finally {
                isClearingCache.value = false
            }
        }
    }

    private suspend fun refreshImageStorage() {
        try {
            imageStorage.value = imageStorageRepository.usage()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Keeps the last known sizes; an unreadable size is not worth an error message.
        }
    }
}
