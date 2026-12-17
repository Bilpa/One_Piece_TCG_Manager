package com.billp.onepiecetcgmanager.feature.settings

import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogCheck
import com.billp.onepiecetcgmanager.domain.model.CatalogUpdateStatus
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.ImageStorageUsage
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import com.billp.onepiecetcgmanager.domain.model.UserPreferences
import java.time.Instant

data class SettingsUiState(
    val themeMode: ThemeMode = UserPreferences().themeMode,
    /** The installed catalog per supported language; null for a language not installed yet. */
    val installedCatalogs: Map<CardLanguage, CatalogVersion?> = emptyMap(),
    val lastCatalogCheck: CatalogCheck? = null,
    val lastCatalogUpdateAt: Instant? = null,
    /** The current or latest update check, whether started here or in the background. */
    val updateStatus: CatalogUpdateStatus = CatalogUpdateStatus.Idle,
    /** Null while the sizes are being read. */
    val imageStorage: ImageStorageUsage? = null,
    val isClearingCache: Boolean = false,
) {
    val isCheckingForUpdates: Boolean get() = updateStatus is CatalogUpdateStatus.Checking

    val canClearCache: Boolean
        get() = !isClearingCache && imageStorage != null && imageStorage.cachedBytes > 0
}

data class SettingsActions(
    val onThemeModeSelected: (ThemeMode) -> Unit = {},
    val onCheckForUpdates: () -> Unit = {},
    val onClearCache: () -> Unit = {},
)
