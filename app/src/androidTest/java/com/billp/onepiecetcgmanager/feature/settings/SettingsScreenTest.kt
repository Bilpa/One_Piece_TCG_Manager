package com.billp.onepiecetcgmanager.feature.settings

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogCheckOutcome
import com.billp.onepiecetcgmanager.domain.model.CatalogUpdateStatus
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.ImageStorageUsage
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val storage = ImageStorageUsage(savedBytes = 3_000_000, cachedBytes = 50_000_000, cacheLimitBytes = 250_000_000)

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun show(uiState: SettingsUiState, actions: SettingsActions = SettingsActions()) {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                SettingsScreen(uiState = uiState, appVersion = "1.0", actions = actions)
            }
        }
    }

    @Test
    fun choosingAThemeReportsIt() {
        var selected: ThemeMode? = null
        show(SettingsUiState(themeMode = ThemeMode.DARK), SettingsActions(onThemeModeSelected = { selected = it }))

        composeRule.onNodeWithText(string(R.string.settings_theme_dark)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.settings_theme_light)).performClick()

        assertEquals(ThemeMode.LIGHT, selected)
    }

    @Test
    fun showsInstalledCatalogsAndMissingOnes() {
        show(
            SettingsUiState(
                installedCatalogs = mapOf(
                    CardLanguage.ENGLISH to CatalogVersion(CardLanguage.ENGLISH, Instant.parse("2026-12-14T12:00:00Z")),
                    CardLanguage.JAPANESE to null,
                ),
            ),
        )

        composeRule.onNodeWithText(
            string(R.string.settings_catalog_version, string(R.string.language_japanese), string(R.string.settings_catalog_not_installed)),
        ).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_catalog_never_checked)).assertIsDisplayed()
    }

    @Test
    fun checkForUpdatesReportsTheTap() {
        var checks = 0
        show(SettingsUiState(), SettingsActions(onCheckForUpdates = { checks++ }))

        composeRule.onNodeWithText(string(R.string.settings_catalog_check)).performScrollTo().performClick()

        assertEquals(1, checks)
    }

    @Test
    fun whileCheckingTheButtonIsDisabledAndProgressIsShown() {
        show(SettingsUiState(updateStatus = CatalogUpdateStatus.Checking))

        composeRule.onNodeWithText(string(R.string.settings_catalog_check)).performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText(string(R.string.settings_catalog_checking)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aFinishedCheckShowsItsResult() {
        show(SettingsUiState(updateStatus = CatalogUpdateStatus.Finished(emptyList(), CatalogCheckOutcome.FAILED)))

        composeRule.onNodeWithText(string(R.string.settings_catalog_result_failed)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_catalog_check)).assertIsEnabled()
    }

    @Test
    fun showsImageStorageAndClearsTheCache() {
        var cleared = false
        show(SettingsUiState(imageStorage = storage), SettingsActions(onClearCache = { cleared = true }))

        composeRule.onNodeWithText(string(R.string.settings_storage_clear)).performScrollTo().performClick()

        assertEquals(true, cleared)
    }

    @Test
    fun clearingIsUnavailableWhenNothingIsCached() {
        show(SettingsUiState(imageStorage = storage.copy(cachedBytes = 0)))

        composeRule.onNodeWithText(string(R.string.settings_storage_clear)).performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun showsTheAppVersion() {
        show(SettingsUiState())

        composeRule.onNodeWithText(string(R.string.settings_about_version, "1.0")).performScrollTo().assertIsDisplayed()
    }
}
