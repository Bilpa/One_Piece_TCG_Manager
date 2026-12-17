package com.billp.onepiecetcgmanager.feature.catalog

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.core.ui.CARD_LIST_ITEM_TAG
import com.billp.onepiecetcgmanager.core.ui.CARD_TILE_TAG
import com.billp.onepiecetcgmanager.data.testCard
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardSort
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val zoro = testCard("en:OP01-001", name = "Roronoa Zoro")
    private val zoroJapanese = testCard("jp:OP01-001", name = "ロロノア・ゾロ")

    /** Paging data that has finished loading, so the screen leaves its loading state. */
    private fun loaded(cards: List<Card>): PagingData<Card> {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        return PagingData.from(cards, sourceLoadStates = LoadStates(done, done, done))
    }

    private fun show(
        uiState: CatalogUiState = CatalogUiState(status = CatalogStatus.READY),
        cards: List<Card> = emptyList(),
        searchText: String = "",
        actions: CatalogActions = CatalogActions(),
    ) {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                CatalogScreen(
                    uiState = uiState,
                    searchText = searchText,
                    cards = flowOf(loaded(cards)).collectAsLazyPagingItems(),
                    actions = actions,
                )
            }
        }
    }

    @Test
    fun cardsShowTheirLanguageAndOwnedQuantity() {
        show(
            uiState = CatalogUiState(ownedQuantities = mapOf(zoro.id to 3), status = CatalogStatus.READY),
            cards = listOf(zoro, zoroJapanese),
        )

        composeRule.onNodeWithText("Roronoa Zoro").assertIsDisplayed()
        composeRule.onNodeWithText("ロロノア・ゾロ").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.language_japanese), useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("3 copies owned", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun tappingACardReportsItsId() {
        val opened = mutableListOf<String>()
        show(cards = listOf(zoro, zoroJapanese), actions = CatalogActions(onCardClick = { opened += it }))

        composeRule.onNodeWithText("ロロノア・ゾロ").performClick()

        assertEquals(listOf(zoroJapanese.id), opened)
    }

    @Test
    fun preparingCatalogIsShownWhileTheImportRuns() {
        show(uiState = CatalogUiState(status = CatalogStatus.PREPARING))

        composeRule.onNodeWithText(string(R.string.catalog_preparing)).assertIsDisplayed()
    }

    @Test
    fun failedImportOffersARetry() {
        var retried = false
        show(
            uiState = CatalogUiState(status = CatalogStatus.FAILED),
            actions = CatalogActions(onRetryImport = { retried = true }),
        )

        composeRule.onNodeWithText(string(R.string.catalog_import_failed)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.action_retry)).performClick()

        assertEquals(true, retried)
    }

    @Test
    fun noMatchesOffersToClearTheFilters() {
        var cleared = 0
        show(
            uiState = CatalogUiState(filters = CatalogFilters(colors = setOf(CardColor.Red)), status = CatalogStatus.READY),
            actions = CatalogActions(onClearFilters = { cleared++ }),
        )

        composeRule.onNodeWithText(string(R.string.catalog_no_matches)).assertIsDisplayed()
        // Both the filter bar and the empty state offer to clear; use the empty state's button.
        composeRule.onAllNodesWithText(string(R.string.filter_clear))[1].performClick()

        assertEquals(1, cleared)
    }

    @Test
    fun typingInTheSearchFieldReportsTheText() {
        val typed = mutableListOf<String>()
        show(actions = CatalogActions(onSearchTextChange = { typed += it }))

        composeRule.onNodeWithText(string(R.string.catalog_search_hint)).performTextInput("zoro")

        assertEquals(listOf("zoro"), typed)
    }

    @Test
    fun choosingAColorTogglesIt() {
        val toggled = mutableListOf<CardColor>()
        show(cards = listOf(zoro), actions = CatalogActions(onColorToggled = { toggled += it }))

        composeRule.onNodeWithText(string(R.string.filter_color)).performClick()
        composeRule.onNodeWithText(string(R.string.color_green)).performClick()

        assertEquals(listOf<CardColor>(CardColor.Green), toggled)
    }

    @Test
    fun selectedColorIsShownOnItsChip() {
        show(uiState = CatalogUiState(filters = CatalogFilters(colors = setOf(CardColor.Red)), status = CatalogStatus.READY))

        composeRule.onNodeWithText("${string(R.string.filter_color)}: ${string(R.string.color_red)}").assertIsDisplayed()
    }

    @Test
    fun choosingASortOrderReportsIt() {
        val sorts = mutableListOf<CardSort>()
        show(cards = listOf(zoro), actions = CatalogActions(onSortSelected = { sorts += it }))

        composeRule.onNodeWithText(string(R.string.sort_with_value, string(R.string.sort_number)))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(string(R.string.sort_name)).performClick()

        assertEquals(listOf(CardSort.NAME), sorts)
    }

    @Test
    fun listModeShowsARowPerCardWithItsSetCode() {
        show(
            uiState = CatalogUiState(
                sets = listOf(CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")),
                status = CatalogStatus.READY,
                displayMode = CardDisplayMode.LIST,
            ),
            cards = listOf(zoro, zoroJapanese),
        )

        composeRule.onAllNodesWithTag(CARD_LIST_ITEM_TAG).assertCountEquals(2)
        composeRule.onAllNodesWithTag(CARD_TILE_TAG).assertCountEquals(0)
        composeRule.onNodeWithText("OP-01 · OP01-001", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun theToggleSwitchesFromGridToList() {
        val modes = mutableListOf<CardDisplayMode>()
        show(cards = listOf(zoro), actions = CatalogActions(onDisplayModeSelected = { modes += it }))

        composeRule.onNodeWithContentDescription(string(R.string.show_as_list)).performClick()

        assertEquals(listOf(CardDisplayMode.LIST), modes)
    }

    @Test
    fun theToggleSwitchesFromListToGrid() {
        val modes = mutableListOf<CardDisplayMode>()
        show(
            uiState = CatalogUiState(status = CatalogStatus.READY, displayMode = CardDisplayMode.LIST),
            cards = listOf(zoro),
            actions = CatalogActions(onDisplayModeSelected = { modes += it }),
        )

        composeRule.onNodeWithContentDescription(string(R.string.show_as_grid)).performClick()

        assertEquals(listOf(CardDisplayMode.GRID), modes)
    }

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)
}
