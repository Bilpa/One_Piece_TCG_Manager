package com.billp.onepiecetcgmanager.feature.scanner

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ManualCardSearchTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val law = Card(
        id = "en:OP01-002",
        cardNumber = "OP01-002",
        language = CardLanguage.ENGLISH,
        name = "Trafalgar Law",
        setId = "en:569101",
        rarity = null,
        cardType = null,
        colors = emptyList(),
        cost = null,
        power = null,
        counter = null,
        effectText = null,
        imageUrl = null,
    )
    private val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")

    private fun string(@StringRes id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun loaded(cards: List<Card>): PagingData<Card> {
        val done = LoadState.NotLoading(endOfPaginationReached = true)
        return PagingData.from(cards, sourceLoadStates = LoadStates(done, done, done))
    }

    private fun show(
        state: ManualSearchUiState = ManualSearchUiState(text = "OP01-002", sets = listOf(romanceDawn)),
        cards: List<Card> = listOf(law),
        onTextChange: (String) -> Unit = {},
        onCardPicked: (Card) -> Unit = {},
        onClose: () -> Unit = {},
    ) {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                ManualCardSearch(
                    state = state,
                    results = flowOf(loaded(cards)).collectAsLazyPagingItems(),
                    onTextChange = onTextChange,
                    onCardPicked = onCardPicked,
                    onClose = onClose,
                )
            }
        }
    }

    @Test
    fun startsWithWhatWasReadAndListsTheResults() {
        show(state = ManualSearchUiState(text = "OP01-002", sets = listOf(romanceDawn), ownedQuantities = mapOf(law.id to 2)))

        composeRule.onNode(hasSetTextAction() and hasText("OP01-002")).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_search_guidance)).assertIsDisplayed()
        composeRule.onNodeWithText("Trafalgar Law").assertIsDisplayed()
    }

    @Test
    fun typingIsReported() {
        val texts = mutableListOf<String>()
        show(onTextChange = { texts += it })

        composeRule.onNode(hasSetTextAction()).performTextReplacement("law")

        assertEquals("law", texts.last())
    }

    @Test
    fun pickingACardReportsIt() {
        var picked: Card? = null
        show(onCardPicked = { picked = it })

        composeRule.onNodeWithText("Trafalgar Law").performClick()

        assertEquals(law, picked)
    }

    @Test
    fun noResultsSaySo() {
        show(cards = emptyList())

        composeRule.onNodeWithText(string(R.string.catalog_no_matches)).assertIsDisplayed()
    }

    @Test
    fun theBackArrowAndBackCloseTheSearch() {
        var closed = 0
        show(onClose = { closed++ })

        composeRule.onNodeWithContentDescription(string(R.string.action_back)).performClick()
        Espresso.pressBack()

        assertEquals(2, closed)
    }
}
