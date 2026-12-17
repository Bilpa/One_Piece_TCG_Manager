package com.billp.onepiecetcgmanager.feature.settings

import android.content.Context
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.core.ui.label
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogCheck
import com.billp.onepiecetcgmanager.domain.model.CatalogCheckOutcome
import com.billp.onepiecetcgmanager.domain.model.CatalogUpdateStatus
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.ImageStorageUsage
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Preferences, catalog updates, image storage and app information. */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appVersion = remember(context) { context.appVersionName() }
    LaunchedEffect(viewModel) { viewModel.onScreenShown() }
    SettingsScreen(
        uiState = uiState,
        appVersion = appVersion,
        actions = SettingsActions(
            onThemeModeSelected = viewModel::onThemeModeSelected,
            onCheckForUpdates = viewModel::onCheckForUpdates,
            onClearCache = viewModel::onClearCache,
        ),
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    appVersion: String,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
            ThemePicker(selected = uiState.themeMode, onSelected = actions.onThemeModeSelected)
        }
        HorizontalDivider()
        SettingsSection(title = stringResource(R.string.settings_section_catalog)) {
            CatalogSection(uiState, onCheckForUpdates = actions.onCheckForUpdates)
        }
        HorizontalDivider()
        SettingsSection(title = stringResource(R.string.settings_section_storage)) {
            ImageStorageSection(uiState, onClearCache = actions.onClearCache)
        }
        HorizontalDivider()
        SettingsSection(title = stringResource(R.string.settings_section_about)) {
            Text(stringResource(R.string.settings_about_version, appVersion))
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}

@Composable
private fun ThemePicker(selected: ThemeMode, onSelected: (ThemeMode) -> Unit) {
    Column(Modifier.selectableGroup()) {
        ThemeMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = mode == selected,
                        onClick = { onSelected(mode) },
                        role = Role.RadioButton,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The row handles the click, so the whole row is one target for accessibility.
                RadioButton(selected = mode == selected, onClick = null)
                Text(text = mode.label(), modifier = Modifier.padding(start = 16.dp))
            }
        }
    }
}

@Composable
private fun ThemeMode.label(): String = stringResource(
    when (this) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.DARK -> R.string.settings_theme_dark
        ThemeMode.LIGHT -> R.string.settings_theme_light
    },
)

@Composable
private fun CatalogSection(uiState: SettingsUiState, onCheckForUpdates: () -> Unit) {
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val dateTimeFormatter = remember { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT) }
    fun Instant.format(formatter: DateTimeFormatter) = formatter.format(atZone(ZoneId.systemDefault()))

    Text(stringResource(R.string.settings_catalog_source), fontWeight = FontWeight.Medium)
    uiState.installedCatalogs.forEach { (language, version) ->
        Text(
            stringResource(
                R.string.settings_catalog_version,
                language.label(),
                version?.generatedAt?.format(dateFormatter) ?: stringResource(R.string.settings_catalog_not_installed),
            ),
        )
    }
    Text(
        text = uiState.lastCatalogCheck
            ?.let { stringResource(R.string.settings_catalog_last_checked, it.checkedAt.format(dateTimeFormatter)) }
            ?: stringResource(R.string.settings_catalog_never_checked),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    uiState.lastCatalogUpdateAt?.let {
        Text(
            text = stringResource(R.string.settings_catalog_last_updated, it.format(dateTimeFormatter)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onCheckForUpdates, enabled = !uiState.isCheckingForUpdates) {
            Text(stringResource(R.string.settings_catalog_check))
        }
        if (uiState.isCheckingForUpdates) {
            CircularProgressIndicator(modifier = Modifier.padding(start = 16.dp).size(24.dp), strokeWidth = 2.dp)
        }
    }
    UpdateStatusText(uiState.updateStatus)
    Text(
        text = stringResource(R.string.settings_catalog_automatic),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = stringResource(R.string.settings_catalog_attribution),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun UpdateStatusText(status: CatalogUpdateStatus) {
    val message = when (status) {
        CatalogUpdateStatus.Idle -> return
        CatalogUpdateStatus.Checking -> stringResource(R.string.settings_catalog_checking)
        is CatalogUpdateStatus.Finished -> when (status.outcome) {
            CatalogCheckOutcome.UPDATED -> stringResource(R.string.settings_catalog_result_updated)
            CatalogCheckOutcome.UP_TO_DATE -> stringResource(R.string.settings_catalog_result_up_to_date)
            CatalogCheckOutcome.FAILED -> stringResource(R.string.settings_catalog_result_failed)
        }
    }
    val failed = status is CatalogUpdateStatus.Finished && status.outcome == CatalogCheckOutcome.FAILED
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ImageStorageSection(uiState: SettingsUiState, onClearCache: () -> Unit) {
    val context = LocalContext.current
    val storage = uiState.imageStorage
    if (storage == null) {
        Text(stringResource(R.string.settings_storage_calculating))
    } else {
        Text(stringResource(R.string.settings_storage_saved, context.formatSize(storage.savedBytes)))
        Text(
            stringResource(
                R.string.settings_storage_cached,
                context.formatSize(storage.cachedBytes),
                context.formatSize(storage.cacheLimitBytes),
            ),
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onClearCache, enabled = uiState.canClearCache) {
            Text(stringResource(R.string.settings_storage_clear))
        }
        if (uiState.isClearingCache) {
            CircularProgressIndicator(modifier = Modifier.padding(start = 16.dp).size(24.dp), strokeWidth = 2.dp)
        }
    }
    Text(
        text = stringResource(R.string.settings_storage_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun Context.formatSize(bytes: Long): String = Formatter.formatShortFileSize(this, bytes)

private fun Context.appVersionName(): String =
    packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

@Preview
@Composable
private fun SettingsScreenPreview() {
    val version = Instant.parse("2026-12-14T12:00:00Z")
    OnePieceTCGManagerTheme {
        Surface {
            SettingsScreen(
                uiState = SettingsUiState(
                    installedCatalogs = mapOf(
                        CardLanguage.ENGLISH to CatalogVersion(CardLanguage.ENGLISH, version),
                        CardLanguage.JAPANESE to null,
                    ),
                    lastCatalogCheck = CatalogCheck(version, CatalogCheckOutcome.UP_TO_DATE),
                    updateStatus = CatalogUpdateStatus.Checking,
                    imageStorage = ImageStorageUsage(
                        savedBytes = 3_400_000,
                        cachedBytes = 52_000_000,
                        cacheLimitBytes = 250_000_000,
                    ),
                ),
                appVersion = "1.0",
                actions = SettingsActions(),
            )
        }
    }
}
