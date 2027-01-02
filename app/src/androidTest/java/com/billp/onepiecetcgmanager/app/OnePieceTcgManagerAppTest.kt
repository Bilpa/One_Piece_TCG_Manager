package com.billp.onepiecetcgmanager.app

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.ui.CARD_LIST_ITEM_TAG
import com.billp.onepiecetcgmanager.core.ui.CARD_TILE_TAG
import com.billp.onepiecetcgmanager.feature.scanner.SCANNER_VIEWFINDER_TAG
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnePieceTcgManagerAppTest {

    // The real activity, since screens get their ViewModels from Hilt.
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** A card in a grid or a list, as the app shows whichever display mode was saved last. */
    private val cardItem = hasTestTag(CARD_TILE_TAG) or hasTestTag(CARD_LIST_ITEM_TAG)

    @Test
    fun startsOnCollection() {
        composeRule.onNodeWithText(string(R.string.nav_collection)).assertIsSelected()
        assertCollectionScreenShown()
    }

    @Test
    fun tabsShowTheirScreens() {
        composeRule.onNodeWithText(string(R.string.nav_scan)).performClick()
        composeRule.onNodeWithText(string(R.string.nav_scan)).assertIsSelected()
        assertScannerShown()

        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()
        composeRule.onNodeWithText(string(R.string.nav_catalog)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.catalog_search_hint)).assertIsDisplayed()

        composeRule.onNodeWithText(string(R.string.nav_settings)).performClick()
        composeRule.onNodeWithText(string(R.string.nav_settings)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.settings_section_appearance)).assertIsDisplayed()
    }

    @Test
    fun backFromAnotherTabReturnsToCollection() {
        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()
        composeRule.onNodeWithText(string(R.string.nav_settings)).performClick()

        Espresso.pressBack()

        composeRule.onNodeWithText(string(R.string.nav_collection)).assertIsSelected()
        assertCollectionScreenShown()
    }

    @Test
    fun cardDetailsOpenInsideTheCatalogTab() {
        openFirstCatalogCard()

        composeRule.onNodeWithText(string(R.string.card_details_owned_title)).performScrollTo().assertIsDisplayed()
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
        assertCollectionScreenShown()
        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()

        composeRule.onNodeWithText(string(R.string.card_details_owned_title)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tappingTheCurrentTabAgainReturnsToItsFirstScreen() {
        openFirstCatalogCard()
        composeRule.onNodeWithText(string(R.string.card_details_owned_title)).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()

        composeRule.onNodeWithText(string(R.string.catalog_search_hint)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.nav_catalog)).assertIsSelected()
    }

    @Test
    fun ownedCardOpensFromTheCollectionInsideTheCollectionTab() {
        openFirstCatalogCard()
        composeRule.onNodeWithText(string(R.string.card_details_add)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.action_add)).performClick()

        composeRule.onNodeWithText(string(R.string.nav_collection)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(cardItem).fetchSemanticsNodes().isNotEmpty()
        }
        // Newest first, so the first card is the one just added.
        composeRule.onAllNodes(cardItem).onFirst().performClick()
        waitForCardDetails()

        composeRule.onNodeWithContentDescription(string(R.string.card_details_add_copy)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.nav_collection)).assertIsSelected()
        removeAllCopiesOfOpenCard()
    }

    @Test
    fun statisticsOpenFromTheCollectionInsideTheCollectionTab() {
        openFirstCatalogCard()
        composeRule.onNodeWithText(string(R.string.card_details_add)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.action_add)).performClick()

        composeRule.onNodeWithText(string(R.string.nav_collection)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(cardItem).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(string(R.string.statistics_title)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(string(R.string.statistics_languages)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(string(R.string.nav_collection)).assertIsSelected()

        composeRule.onNodeWithContentDescription(string(R.string.action_back)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(cardItem).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(cardItem).onFirst().performClick()
        waitForCardDetails()
        removeAllCopiesOfOpenCard()
    }

    /** The collection shows either its empty state or its search field, depending on its content. */
    private fun assertCollectionScreenShown() {
        composeRule.onNode(
            hasText(string(R.string.collection_empty)) or hasText(string(R.string.collection_search_hint)),
        ).assertIsDisplayed()
    }

    /** The scanner asks for camera access, runs, or explains why not, depending on the device. */
    private fun assertScannerShown() {
        composeRule.onNode(
            hasText(string(R.string.scanner_permission_title)) or
                hasTestTag(SCANNER_VIEWFINDER_TAG) or
                hasText(string(R.string.scanner_no_camera)) or
                hasText(string(R.string.scanner_camera_unavailable)),
        ).assertIsDisplayed()
    }

    /** Removes the open card's unassessed copies, so the test leaves the collection as it found it. */
    private fun removeAllCopiesOfOpenCard() {
        val removeCopy = hasContentDescription(string(R.string.card_details_remove_copy))
        while (composeRule.onAllNodes(removeCopy).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNode(removeCopy).performScrollTo().performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithContentDescription(string(R.string.card_details_remove_entry))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(string(R.string.action_remove)).performClick()
        composeRule.onNodeWithText(string(R.string.card_details_not_owned)).performScrollTo().assertIsDisplayed()
    }

    /** Opens the Catalog tab and the first card, waiting for a first-launch catalog import. */
    private fun openFirstCatalogCard() {
        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodes(cardItem).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(cardItem).onFirst().performClick()
        waitForCardDetails()
    }

    /** Card details load from the database off the main thread, which Compose does not wait for. */
    private fun waitForCardDetails() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText(string(R.string.card_details_owned_title))).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun string(@StringRes id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
}
