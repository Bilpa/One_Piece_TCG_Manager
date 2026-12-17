package com.billp.onepiecetcgmanager.app

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.ui.CARD_TILE_TAG
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnePieceTcgManagerAppTest {

    // The real activity, since screens get their ViewModels from Hilt.
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun startsOnCollection() {
        composeRule.onNodeWithText(string(R.string.nav_collection)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.collection_placeholder)).assertIsDisplayed()
    }

    @Test
    fun tabsShowTheirScreens() {
        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()
        composeRule.onNodeWithText(string(R.string.nav_catalog)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.catalog_search_hint)).assertIsDisplayed()

        composeRule.onNodeWithText(string(R.string.nav_settings)).performClick()
        composeRule.onNodeWithText(string(R.string.nav_settings)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.settings_placeholder)).assertIsDisplayed()
    }

    @Test
    fun backFromAnotherTabReturnsToCollection() {
        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()
        composeRule.onNodeWithText(string(R.string.nav_settings)).performClick()

        Espresso.pressBack()

        composeRule.onNodeWithText(string(R.string.nav_collection)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.collection_placeholder)).assertIsDisplayed()
    }

    @Test
    fun cardDetailsOpenInsideTheCatalogTab() {
        openFirstCatalogCard()

        composeRule.onNodeWithText(string(R.string.card_details_add)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.nav_catalog)).assertIsSelected()

        Espresso.pressBack()

        composeRule.onNodeWithText(string(R.string.nav_catalog)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.catalog_search_hint)).assertIsDisplayed()
    }

    @Test
    fun backButtonOfCardDetailsReturnsToTheCatalog() {
        openFirstCatalogCard()

        composeRule.onNodeWithContentDescription(string(R.string.action_back)).performClick()

        composeRule.onNodeWithText(string(R.string.catalog_search_hint)).assertIsDisplayed()
    }

    @Test
    fun theCatalogTabKeepsOpenCardDetailsWhenSwitchingTabs() {
        openFirstCatalogCard()

        composeRule.onNodeWithText(string(R.string.nav_collection)).performClick()
        composeRule.onNodeWithText(string(R.string.collection_placeholder)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()

        composeRule.onNodeWithText(string(R.string.card_details_add)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tappingTheCurrentTabAgainReturnsToItsFirstScreen() {
        openFirstCatalogCard()
        composeRule.onNodeWithText(string(R.string.card_details_add)).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()

        composeRule.onNodeWithText(string(R.string.catalog_search_hint)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.nav_catalog)).assertIsSelected()
    }

    /** Opens the Catalog tab and the first card, waiting for a first-launch catalog import. */
    private fun openFirstCatalogCard() {
        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithTag(CARD_TILE_TAG).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag(CARD_TILE_TAG).onFirst().performClick()
    }

    private fun string(@StringRes id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
}
