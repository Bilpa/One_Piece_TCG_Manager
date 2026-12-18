package com.billp.onepiecetcgmanager.core.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.data.testCard
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.Rarity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CardListItemTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val card = testCard(
        "en:OP01-025",
        name = "Roronoa Zoro",
        rarity = Rarity.SuperRare,
        cardType = CardType.Character,
    )

    private fun show(
        card: Card = this.card,
        setLabel: String? = "OP-01",
        ownedQuantity: Int = 0,
        onClick: (() -> Unit)? = null,
        trailingContent: (@Composable () -> Unit)? = null,
    ) {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                CardListItem(
                    card = card,
                    setLabel = setLabel,
                    ownedQuantity = ownedQuantity,
                    onClick = onClick,
                    trailingContent = trailingContent,
                )
            }
        }
    }

    @Test
    fun showsTheCardsDetails() {
        show(ownedQuantity = 2)

        composeRule.onNodeWithText("Roronoa Zoro", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("OP-01 · OP01-025", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Super Rare · Character", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("EN", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("×2", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("2 copies owned", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun hidesTheOwnedQuantityWhenNotOwned() {
        show(ownedQuantity = 0)

        composeRule.onNodeWithTag(CARD_OWNED_BADGE_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun showsOnlyTheCardNumberWhenTheSetIsUnknown() {
        show(setLabel = null)

        composeRule.onNodeWithText("OP01-025", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun omitsUnknownRarityAndType() {
        show(card = card.copy(rarity = null, cardType = CardType.Character))

        composeRule.onNodeWithText("Character", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun showsTrailingContent() {
        show(trailingContent = { Text("$1.50") })

        composeRule.onNodeWithText("$1.50", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun clickOpensTheCard() {
        var clicked = false
        show(onClick = { clicked = true })

        composeRule.onNodeWithTag(CARD_LIST_ITEM_TAG).performClick()

        assertTrue(clicked)
    }
}
