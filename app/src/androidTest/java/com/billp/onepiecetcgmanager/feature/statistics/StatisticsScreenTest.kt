package com.billp.onepiecetcgmanager.feature.statistics

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CollectionStatistics
import com.billp.onepiecetcgmanager.domain.model.CollectionSummary
import com.billp.onepiecetcgmanager.domain.model.Rarity
import com.billp.onepiecetcgmanager.domain.model.SetCompletion
import com.billp.onepiecetcgmanager.domain.model.StatisticCount
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StatisticsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")

    private val statistics = CollectionStatistics(
        summary = CollectionSummary(distinctCards = 3, totalCopies = 5),
        byLanguage = listOf(StatisticCount(CardLanguage.ENGLISH, 5)),
        byRarity = listOf(StatisticCount(Rarity.Leader, 4), StatisticCount(null, 1)),
        byColor = listOf(StatisticCount(CardColor.Red, 5), StatisticCount(CardColor.Green, 2)),
        byCondition = listOf(StatisticCount(CardCondition.NEAR_MINT, 2), StatisticCount(CardCondition.UNKNOWN, 3)),
        sets = listOf(SetCompletion(romanceDawn, ownedCardNumbers = 2, totalCardNumbers = 121)),
    )

    private fun show(uiState: StatisticsUiState, onBack: () -> Unit = {}) {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                StatisticsScreen(uiState = uiState, onBack = onBack)
            }
        }
    }

    @Test
    fun showsTheTotalsAndEachBreakdown() {
        show(StatisticsUiState.Loaded(statistics))

        composeRule.onNodeWithText("3 cards · 5 copies").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.statistics_languages)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("English: 5 copies").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Leader: 4 copies").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("${string(R.string.statistics_no_rarity)}: 1 copy")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Green: 2 copies").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.statistics_colors_note)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("${string(R.string.condition_not_specified)}: 3 copies")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun showsSetCompletionByCardNumber() {
        show(StatisticsUiState.Loaded(statistics))

        composeRule.onNodeWithContentDescription("OP-01 Romance Dawn: 2 of 121 card numbers")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.statistics_sets_note)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun anEmptyCollectionHasNothingToCount() {
        show(StatisticsUiState.Loaded(statistics.copy(summary = CollectionSummary(0, 0))))

        composeRule.onNodeWithText(string(R.string.statistics_empty)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.statistics_languages)).assertDoesNotExist()
    }

    @Test
    fun unreadableCollectionShowsAnError() {
        show(StatisticsUiState.LoadFailed)

        composeRule.onNodeWithText(string(R.string.statistics_load_failed)).assertIsDisplayed()
    }

    @Test
    fun backArrowGoesBack() {
        var backs = 0
        show(StatisticsUiState.Loaded(statistics), onBack = { backs++ })

        composeRule.onNodeWithContentDescription(string(R.string.action_back)).performClick()

        assertEquals(1, backs)
    }

    private fun string(@StringRes id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
}
