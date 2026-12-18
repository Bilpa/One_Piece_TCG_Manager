package com.billp.onepiecetcgmanager.feature.carddetails

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.data.testCard
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardDetails
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class CardDetailsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")
    private val zoro = testCard("en:OP01-001", name = "Roronoa Zoro")

    private fun entry(quantity: Int) = CollectionEntry(
        id = "a",
        cardId = zoro.id,
        quantity = Quantity(quantity),
        condition = CardCondition.UNKNOWN,
        dateAdded = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    private fun show(uiState: CardDetailsUiState, actions: CardDetailsActions = CardDetailsActions()) {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                CardDetailsScreen(uiState = uiState, actions = actions)
            }
        }
    }

    private fun loaded(vararg entries: CollectionEntry, pendingRemoval: CollectionEntry? = null, updateFailed: Boolean = false) =
        CardDetailsUiState.Loaded(CardDetails(zoro, romanceDawn, entries.toList()), pendingRemoval, updateFailed)

    @Test
    fun showsTheCardsAttributesAndLeavesOutMissingOnes() {
        show(loaded())

        composeRule.onNodeWithText("Roronoa Zoro").assertIsDisplayed()
        composeRule.onNodeWithText("OP-01 Romance Dawn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.card_details_power)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("5000").assertIsDisplayed()
        // The test card has no cost or counter.
        composeRule.onNodeWithText(string(R.string.card_details_cost)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.card_details_counter)).assertDoesNotExist()
    }

    @Test
    fun tappingTheArtworkZoomsInAndTappingAgainZoomsOut() {
        show(loaded())
        composeRule.onNodeWithTag(ZOOMED_CARD_TAG).assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Roronoa Zoro").performClick()
        composeRule.onNodeWithTag(ZOOMED_CARD_TAG).assertIsDisplayed()

        composeRule.onNodeWithTag(ZOOMED_CARD_TAG).performClick()
        composeRule.onNodeWithTag(ZOOMED_CARD_TAG).assertDoesNotExist()
    }

    @Test
    fun addDialogAddsTheChosenNumberOfCopies() {
        val added = mutableListOf<Int>()
        show(loaded(), CardDetailsActions(onAddToCollection = { added += it }))
        composeRule.onNodeWithText(string(R.string.card_details_not_owned)).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText(string(R.string.card_details_add)).performScrollTo().performClick()
        composeRule.onNodeWithContentDescription(string(R.string.card_details_more)).performClick()
        composeRule.onNodeWithContentDescription(string(R.string.card_details_more)).performClick()
        composeRule.onNodeWithText(string(R.string.action_add)).performClick()

        assertEquals(listOf(3), added)
        composeRule.onNodeWithText(string(R.string.card_details_add_quantity)).assertDoesNotExist()
    }

    @Test
    fun stepperChangesTheEntryByOne() {
        val entry = entry(2)
        val incremented = mutableListOf<CollectionEntry>()
        val decremented = mutableListOf<CollectionEntry>()
        show(
            loaded(entry),
            CardDetailsActions(onIncrement = { incremented += it }, onDecrement = { decremented += it }),
        )

        composeRule.onNodeWithText("2 copies").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.card_details_add_copy)).performScrollTo().performClick()
        composeRule.onNodeWithContentDescription(string(R.string.card_details_remove_copy)).performScrollTo().performClick()

        assertEquals(listOf(entry), incremented)
        assertEquals(listOf(entry), decremented)
    }

    @Test
    fun ownedCardShowsTheStepperInsteadOfTheAddButton() {
        show(loaded(entry(2)))

        composeRule.onNodeWithText("2 copies").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.card_details_add)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.card_details_not_owned)).assertDoesNotExist()
        // A single unassessed entry needs no condition label.
        composeRule.onNodeWithText(string(R.string.condition_unknown)).assertDoesNotExist()
    }

    @Test
    fun entriesInSeveralConditionsAreLabeled() {
        val nearMint = entry(1).copy(id = "b", condition = CardCondition.NEAR_MINT)
        show(loaded(entry(2), nearMint))

        composeRule.onNodeWithText(string(R.string.condition_unknown)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.condition_near_mint)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("2 copies").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1 copy").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun lastCopyOffersRemovalInsteadOfDecrement() {
        val entry = entry(1)
        val removed = mutableListOf<CollectionEntry>()
        show(loaded(entry), CardDetailsActions(onRemove = { removed += it }))

        composeRule.onNodeWithContentDescription(string(R.string.card_details_remove_copy)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(string(R.string.card_details_remove_entry)).performScrollTo().performClick()

        assertEquals(listOf(entry), removed)
    }

    @Test
    fun removalAsksForConfirmation() {
        val entry = entry(3)
        var confirmed = false
        show(loaded(entry, pendingRemoval = entry), CardDetailsActions(onConfirmRemoval = { confirmed = true }))

        composeRule.onNodeWithText(string(R.string.card_details_remove_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.action_remove)).performClick()

        assertTrue(confirmed)
    }

    @Test
    fun failedUpdateShowsAMessage() {
        var shown = false
        show(loaded(updateFailed = true), CardDetailsActions(onUpdateFailureShown = { shown = true }))

        composeRule.onNodeWithText(string(R.string.card_details_update_failed)).assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 10_000) { shown }
    }

    @Test
    fun unknownCardShowsNotFound() {
        var wentBack = false
        show(CardDetailsUiState.NotFound, CardDetailsActions(onBack = { wentBack = true }))

        composeRule.onNodeWithText(string(R.string.card_details_not_found)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.action_back)).performClick()

        assertTrue(wentBack)
    }

    private fun string(@StringRes id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
}
