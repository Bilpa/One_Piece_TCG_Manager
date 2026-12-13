package com.billp.onepiecetcgmanager.app

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnePieceTcgManagerAppTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                OnePieceTcgManagerApp()
            }
        }
    }

    @Test
    fun startsOnCollection() {
        composeRule.onNodeWithText(string(R.string.nav_collection)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.collection_placeholder)).assertIsDisplayed()
    }

    @Test
    fun tabsShowTheirScreens() {
        composeRule.onNodeWithText(string(R.string.nav_catalog)).performClick()
        composeRule.onNodeWithText(string(R.string.nav_catalog)).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.catalog_placeholder)).assertIsDisplayed()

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

    private fun string(@StringRes id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
}
