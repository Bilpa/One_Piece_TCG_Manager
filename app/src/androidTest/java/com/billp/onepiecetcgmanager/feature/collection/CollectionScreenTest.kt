package com.billp.onepiecetcgmanager.feature.collection

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.core.ui.CARD_LIST_ITEM_TAG
import com.billp.onepiecetcgmanager.core.ui.CARD_TILE_TAG
import com.billp.onepiecetcgmanager.data.testCard
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.CollectionEntryWithCard
import com.billp.onepiecetcgmanager.domain.model.CollectionSort
import com.billp.onepiecetcgmanager.domain.model.CollectionSummary
import com.billp.onepiecetcgmanager.domain.model.Quantity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class CollectionScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val zoro = testCard("en:OP01-001", name = "Roronoa Zoro")
    private val law = testCard("en:OP01-002", name = "Trafalgar Law")

    private fun owned(
        card: Card,
        quantity: Int,
        condition: CardCondition = CardCondition.UNKNOWN,
        isFavorite: Boolean = false,
    ) = CollectionEntryWithCard(
        entry = CollectionEntry(
            id = "${card.id}/$condition",
            cardId = card.id,
            quantity = Quantity(quantity),
            condition = condition,
            isFavorite = isFavorite,
            dateAdded = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
        ),
        card = card,
    )

    private fun loaded(
        entries: List<CollectionEntryWithCard>,
        summary: CollectionSummary = CollectionSummary(entries.size, entries.sumOf { it.entry.quantity.value }),
        filters: CollectionFilters = CollectionFilters(),
        sets: List<CardSet> = emptyList(),
        displayMode: CardDisplayMode = CardDisplayMode.GRID,
    ) = CollectionUiState.Loaded(entries, summary, filters, sets, displayMode)

    private fun show(
        uiState: CollectionUiState,
        searchText: String = "",
        actions: CollectionActions = CollectionActions(),
    ) {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                CollectionScreen(uiState = uiState, searchText = searchText, actions = actions)
            }
        }
    }

    @Test
    fun showsEntriesWithTheirQuantityAndTheSummary() {
        show(loaded(listOf(owned(zoro, 3), owned(law, 1))))

        composeRule.onNodeWithText("Roronoa Zoro").assertIsDisplayed()
        composeRule.onNodeWithText("Trafalgar Law").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("3 copies owned", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("2 cards · 4 copies").assertIsDisplayed()
    }

    @Test
    fun tilesShowAKnownConditionAsItsAbbreviation() {
        // Two tiles fit side by side even on the smallest supported screen.
        show(loaded(listOf(owned(zoro, 2, CardCondition.NEAR_MINT), owned(law, 1, CardCondition.DAMAGED))))

        composeRule.onNodeWithText("NM", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("DMG", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.condition_near_mint), useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun tilesWithoutAConditionHaveNoConditionBadge() {
        show(loaded(listOf(owned(zoro, 2), owned(law, 1))))

        composeRule.onAllNodesWithContentDescription(string(R.string.condition_unknown), useUnmergedTree = true)
            .assertCountEquals(0)
        composeRule.onAllNodesWithText("NM", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun listRowsShowAKnownConditionAsItsAbbreviation() {
        show(loaded(listOf(owned(zoro, 2, CardCondition.LIGHTLY_PLAYED), owned(law, 1)), displayMode = CardDisplayMode.LIST))

        composeRule.onNodeWithText("LP", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription(string(R.string.condition_unknown), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun onlyFavoriteTilesShowAHeart() {
        show(loaded(listOf(owned(zoro, 2, isFavorite = true), owned(law, 1))))

        composeRule.onAllNodesWithContentDescription(string(R.string.card_favorite), useUnmergedTree = true)
            .assertCountEquals(1)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun onlyFavoriteListRowsShowAHeart() {
        show(loaded(listOf(owned(zoro, 2), owned(law, 1, isFavorite = true)), displayMode = CardDisplayMode.LIST))

        composeRule.onAllNodesWithContentDescription(string(R.string.card_favorite), useUnmergedTree = true)
            .assertCountEquals(1)
            .onFirst()
            .assertIsDisplayed()
    }

    @Test
    fun statisticsButtonOpensTheStatistics() {
        var opened = 0
        show(loaded(listOf(owned(zoro, 1))), actions = CollectionActions(onStatisticsClick = { opened++ }))

        composeRule.onNodeWithText(string(R.string.statistics_title)).performClick()

        assertEquals(1, opened)
    }

    @Test
    fun tappingAnEntryOpensItsCard() {
        val opened = mutableListOf<String>()
        show(loaded(listOf(owned(zoro, 1), owned(law, 1))), actions = CollectionActions(onCardClick = { opened += it }))

        composeRule.onNodeWithText("Trafalgar Law").performClick()

        assertEquals(listOf(law.id), opened)
    }

    @Test
    fun emptyCollectionOffersToBrowseTheCatalog() {
        var browsed = false
        show(loaded(emptyList()), actions = CollectionActions(onBrowseCatalog = { browsed = true }))

        composeRule.onNodeWithText(string(R.string.collection_empty)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.collection_search_hint)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.collection_browse_catalog)).performClick()

        assertTrue(browsed)
    }

    @Test
    fun noMatchesOffersToClearTheFilters() {
        var cleared = 0
        show(
            loaded(
                entries = emptyList(),
                summary = CollectionSummary(distinctCards = 2, totalCopies = 4),
                filters = CollectionFilters(colors = setOf(CardColor.Blue)),
            ),
            actions = CollectionActions(onClearFilters = { cleared++ }),
        )

        composeRule.onNodeWithText(string(R.string.collection_no_matches)).assertIsDisplayed()
        // Both the filter bar and the empty state offer to clear; use the empty state's button.
        composeRule.onAllNodesWithText(string(R.string.filter_clear))[1].performClick()

        assertEquals(1, cleared)
    }

    @Test
    fun typingInTheSearchFieldReportsTheText() {
        val typed = mutableListOf<String>()
        show(loaded(listOf(owned(zoro, 1))), actions = CollectionActions(onSearchTextChange = { typed += it }))

        composeRule.onNodeWithText(string(R.string.collection_search_hint)).performTextInput("law")

        assertEquals(listOf("law"), typed)
    }

    @Test
    fun favoritesChipTogglesTheFavoritesFilter() {
        var toggled = 0
        show(loaded(listOf(owned(zoro, 1))), actions = CollectionActions(onFavoritesOnlyToggled = { toggled++ }))

        composeRule.onNodeWithText(string(R.string.filter_favorites)).performScrollTo().performClick()

        assertEquals(1, toggled)
    }

    @Test
    fun conditionMenuOffersNotSpecifiedAndEachGrade() {
        val conditions = mutableListOf<CardCondition>()
        show(loaded(listOf(owned(zoro, 1))), actions = CollectionActions(onConditionToggled = { conditions += it }))

        composeRule.onNodeWithText(string(R.string.filter_condition)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.condition_not_specified)).performClick()
        composeRule.onNodeWithText(string(R.string.condition_damaged)).performClick()

        assertEquals(listOf(CardCondition.UNKNOWN, CardCondition.DAMAGED), conditions)
    }

    @Test
    fun sortMenuOffersDateAdded() {
        val sorts = mutableListOf<CollectionSort>()
        show(loaded(listOf(owned(zoro, 1))), actions = CollectionActions(onSortSelected = { sorts += it }))

        val sortChip = InstrumentationRegistry.getInstrumentation().targetContext
            .getString(R.string.sort_with_value, string(R.string.sort_date_added))
        composeRule.onNodeWithText(sortChip).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.sort_name)).performClick()

        assertEquals(listOf(CollectionSort.NAME), sorts)
    }

    @Test
    fun unreadableCollectionShowsAnError() {
        show(CollectionUiState.LoadFailed)

        composeRule.onNodeWithText(string(R.string.collection_load_failed)).assertIsDisplayed()
    }

    @Test
    fun listModeShowsARowPerEntryWithItsSetCodeAndQuantity() {
        show(
            loaded(
                listOf(owned(zoro, 3), owned(law, 1)),
                sets = listOf(CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")),
                displayMode = CardDisplayMode.LIST,
            ),
        )

        composeRule.onAllNodesWithTag(CARD_LIST_ITEM_TAG).assertCountEquals(2)
        composeRule.onAllNodesWithTag(CARD_TILE_TAG).assertCountEquals(0)
        composeRule.onNodeWithText("OP-01 · OP01-001", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("3 copies owned", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun theToggleSwitchesFromGridToList() {
        val modes = mutableListOf<CardDisplayMode>()
        show(loaded(listOf(owned(zoro, 1))), actions = CollectionActions(onDisplayModeSelected = { modes += it }))

        composeRule.onNodeWithContentDescription(string(R.string.show_as_list)).performClick()

        assertEquals(listOf(CardDisplayMode.LIST), modes)
    }

    @Test
    fun theToggleSwitchesFromListToGrid() {
        val modes = mutableListOf<CardDisplayMode>()
        show(
            loaded(listOf(owned(zoro, 1)), displayMode = CardDisplayMode.LIST),
            actions = CollectionActions(onDisplayModeSelected = { modes += it }),
        )

        composeRule.onNodeWithContentDescription(string(R.string.show_as_grid)).performClick()

        assertEquals(listOf(CardDisplayMode.GRID), modes)
    }

    private fun string(@StringRes id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
}
