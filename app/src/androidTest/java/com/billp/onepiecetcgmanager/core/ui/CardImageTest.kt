package com.billp.onepiecetcgmanager.core.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.data.testCard
import com.billp.onepiecetcgmanager.domain.model.Card
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class CardImageTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val card = testCard("en:OP01-001", name = "Roronoa Zoro")

    private fun show(card: Card, contentDescription: String? = null) {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                CardImage(card = card, contentDescription = contentDescription)
            }
        }
    }

    @Test
    fun cardWithoutImageShowsThePlaceholder() {
        show(card)

        composeRule.onNodeWithTag(CARD_IMAGE_PLACEHOLDER_TAG, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun contentDescriptionDescribesTheImage() {
        show(card, contentDescription = "Roronoa Zoro, OP01-001")

        composeRule.onNodeWithContentDescription("Roronoa Zoro, OP01-001").assertIsDisplayed()
    }

    @Test
    fun placeholderIsReplacedOnceTheImageLoads() {
        val image = File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "card-image-test.png")
        image.outputStream().use { output ->
            Bitmap.createBitmap(63, 88, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, output)
        }

        show(card.copy(imageUrl = image.absolutePath))

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(CARD_IMAGE_PLACEHOLDER_TAG, useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }
        image.delete()
    }
}
