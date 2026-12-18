package com.billp.onepiecetcgmanager.feature.scanner

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardIdentification
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.MatchMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScannerScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val zoro = Card(
        id = "en:OP01-025",
        cardNumber = "OP01-025",
        language = CardLanguage.ENGLISH,
        name = "Roronoa Zoro",
        setId = null,
        rarity = null,
        cardType = null,
        colors = emptyList(),
        cost = null,
        power = null,
        counter = null,
        effectText = null,
        imageUrl = null,
        isArchived = false,
    )

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun show(
        cameraStatus: CameraStatus = CameraStatus.READY,
        uiState: ScannerUiState = ScannerUiState.Ready,
        torch: TorchState = TorchState(),
        actions: ScannerActions = ScannerActions(),
    ) {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                ScannerScreen(uiState = uiState, cameraStatus = cameraStatus, torch = torch, actions = actions)
            }
        }
    }

    @Test
    fun cameraAccessIsExplainedBeforeItIsRequested() {
        var requested = false
        show(CameraStatus.PERMISSION_NOT_REQUESTED, actions = ScannerActions(onRequestPermission = { requested = true }))

        composeRule.onNodeWithText(string(R.string.scanner_permission_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_permission_message)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_permission_allow)).performClick()

        assertTrue(requested)
    }

    @Test
    fun aRefusedPermissionCanBeRequestedAgain() {
        var requested = false
        show(CameraStatus.PERMISSION_DENIED, actions = ScannerActions(onRequestPermission = { requested = true }))

        composeRule.onNodeWithText(string(R.string.scanner_permission_denied)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_permission_allow)).performClick()

        assertTrue(requested)
    }

    @Test
    fun aPermanentlyRefusedPermissionLeadsToTheSettings() {
        var opened = false
        show(CameraStatus.PERMISSION_PERMANENTLY_DENIED, actions = ScannerActions(onOpenSettings = { opened = true }))

        composeRule.onNodeWithText(string(R.string.scanner_permission_permanently_denied)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_open_settings)).performClick()

        assertTrue(opened)
    }

    @Test
    fun aDeviceWithoutACameraSaysSo() {
        show(CameraStatus.NO_CAMERA)

        composeRule.onNodeWithText(string(R.string.scanner_no_camera)).assertIsDisplayed()
        composeRule.onNodeWithTag(SCANNER_VIEWFINDER_TAG).assertDoesNotExist()
    }

    @Test
    fun aCameraThatCannotStartCanBeRetried() {
        var retried = false
        show(CameraStatus.UNAVAILABLE, actions = ScannerActions(onRetryCamera = { retried = true }))

        composeRule.onNodeWithText(string(R.string.scanner_camera_unavailable)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_try_again)).performClick()

        assertTrue(retried)
    }

    @Test
    fun theReadyCameraTakesAPhoto() {
        var taken = 0
        show(actions = ScannerActions(onTakePhoto = { taken++ }))

        composeRule.onNodeWithTag(SCANNER_VIEWFINDER_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_guidance)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.scanner_take_photo)).assertIsEnabled().performClick()

        assertEquals(1, taken)
    }

    @Test
    fun theLightToggleShowsOnlyWhenTheCameraHasALight() {
        var toggled = false
        show(torch = TorchState(isAvailable = true), actions = ScannerActions(onToggleTorch = { toggled = true }))

        composeRule.onNodeWithContentDescription(string(R.string.scanner_torch_on)).performClick()

        assertTrue(toggled)
    }

    @Test
    fun aLitTorchOffersToTurnItOff() {
        show(torch = TorchState(isAvailable = true, isOn = true))

        composeRule.onNodeWithContentDescription(string(R.string.scanner_torch_off)).assertIsDisplayed()
    }

    @Test
    fun aCameraWithoutALightHasNoToggle() {
        show(torch = TorchState(isAvailable = false))

        composeRule.onNodeWithContentDescription(string(R.string.scanner_torch_on)).assertDoesNotExist()
    }

    @Test
    fun theShutterIsDisabledWhileReading() {
        show(uiState = ScannerUiState.Processing)

        composeRule.onNodeWithText(string(R.string.scanner_processing)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.scanner_take_photo)).assertIsNotEnabled()
    }

    @Test
    fun aPhotoWithoutTextCanBeRetaken() {
        var again = false
        show(uiState = ScannerUiState.NoText, actions = ScannerActions(onScanAgain = { again = true }))

        composeRule.onNodeWithText(string(R.string.scanner_no_text)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_try_again)).performClick()

        assertTrue(again)
    }

    @Test
    fun aFailedScanCanBeRetried() {
        var again = false
        show(uiState = ScannerUiState.Failed, actions = ScannerActions(onScanAgain = { again = true }))

        composeRule.onNodeWithText(string(R.string.scanner_failed)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_try_again)).performClick()

        assertTrue(again)
    }

    @Test
    fun anIdentifiedCardShowsWhatWasReadAndTheBestMatch() {
        var again = false
        show(
            uiState = ScannerUiState.Identified(
                CardIdentification(listOf(zoro), "OP01-025", null, MatchMethod.CARD_NUMBER),
            ),
            actions = ScannerActions(onScanAgain = { again = true }),
        )

        composeRule.onNodeWithText(string(R.string.scanner_read, "OP01-025")).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_best_match, "Roronoa Zoro", "OP01-025")).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_scan_again)).performClick()

        assertTrue(again)
    }

    @Test
    fun textWithoutAMatchSaysSo() {
        show(uiState = ScannerUiState.Identified(CardIdentification(emptyList(), null, null, MatchMethod.NONE)))

        composeRule.onNodeWithText(string(R.string.scanner_no_match)).assertIsDisplayed()
    }
}
