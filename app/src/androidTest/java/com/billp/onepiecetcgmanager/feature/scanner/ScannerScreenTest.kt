package com.billp.onepiecetcgmanager.feature.scanner

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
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
        message: ScannerMessage? = null,
    ) {
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                ScannerScreen(
                    uiState = uiState,
                    cameraStatus = cameraStatus,
                    torch = torch,
                    actions = actions,
                    message = message,
                )
            }
        }
    }

    private val zoroAltArt = zoro.copy(id = "en:OP01-025_p1")
    private val zoroJapanese = zoro.copy(id = "jp:OP01-025", language = CardLanguage.JAPANESE, name = "ロロノア・ゾロ")

    /** A scan of OP01-025 with three printings, the first one selected. */
    private fun identifiedZoro(
        selectedIndex: Int = 0,
        quantity: Int = 1,
        ownedQuantities: Map<String, Int> = emptyMap(),
        isAdding: Boolean = false,
    ) = ScannerUiState.Identified(
        identification = CardIdentification(
            candidates = listOf(zoro, zoroAltArt, zoroJapanese),
            extractedCardNumber = "OP01-025",
            extractedName = null,
            matchMethod = MatchMethod.CARD_NUMBER,
        ),
        selectedIndex = selectedIndex,
        quantity = quantity,
        ownedQuantities = ownedQuantities,
        isAdding = isAdding,
    )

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
    fun theSelectedCandidateIsDescribedUnderTheCarousel() {
        show(uiState = identifiedZoro(ownedQuantities = mapOf(zoro.id to 2)))

        composeRule.onNodeWithTag(SCAN_CAROUSEL_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(SCANNER_VIEWFINDER_TAG).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.scanner_read, "OP01-025")).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_candidate_position, 1, 3)).assertIsDisplayed()
        composeRule.onNodeWithText("Roronoa Zoro").assertIsDisplayed()
        composeRule.onNodeWithText(plural(R.plurals.scanner_owned, 2)).assertIsDisplayed()
        composeRule.onAllNodesWithTag(SCAN_CANDIDATE_TAG)[0].assertIsSelected()
    }

    @Test
    fun anAlternateArtIsLabelled() {
        show(uiState = identifiedZoro(selectedIndex = 1))

        composeRule.onNodeWithText(string(R.string.scanner_alternate_art), substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.scanner_not_owned)).assertIsDisplayed()
    }

    @Test
    fun swipingTheCarouselSelectsTheNextCandidate() {
        val selected = mutableListOf<Int>()
        show(uiState = identifiedZoro(), actions = ScannerActions(onCandidateSelected = { selected += it }))

        // Less than one card's width; a longer swipe may move past several cards.
        composeRule.onNodeWithTag(SCAN_CAROUSEL_TAG).performTouchInput {
            swipeLeft(startX = centerX + width * 0.2f, endX = centerX - width * 0.2f, durationMillis = 500)
        }
        composeRule.waitForIdle()

        assertEquals(1, selected.last())
    }

    @Test
    fun tappingANeighbourSelectsIt() {
        val selected = mutableListOf<Int>()
        show(uiState = identifiedZoro(), actions = ScannerActions(onCandidateSelected = { selected += it }))

        composeRule.onAllNodesWithTag(SCAN_CANDIDATE_TAG)[1].performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        assertEquals(1, selected.last())
    }

    @Test
    fun theQuantityCanBeChangedWithinItsLimits() {
        val quantities = mutableListOf<Int>()
        show(uiState = identifiedZoro(), actions = ScannerActions(onQuantityChange = { quantities += it }))

        composeRule.onNodeWithText(plural(R.plurals.scanner_quantity, 1)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.scanner_quantity_decrease)).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(string(R.string.scanner_quantity_increase)).performClick()

        assertEquals(listOf(2), quantities)
    }

    @Test
    fun theMostCopiesCannotBeIncreased() {
        show(uiState = identifiedZoro(quantity = MAX_SCAN_QUANTITY))

        composeRule.onNodeWithContentDescription(string(R.string.scanner_quantity_increase)).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(string(R.string.scanner_quantity_decrease)).assertIsEnabled()
    }

    @Test
    fun addingAndRetakingAreReported() {
        var added = false
        var retaken = false
        show(
            uiState = identifiedZoro(),
            actions = ScannerActions(onAddToCollection = { added = true }, onScanAgain = { retaken = true }),
        )

        composeRule.onNodeWithText(string(R.string.scanner_add)).performClick()
        composeRule.onNodeWithText(string(R.string.scanner_retake)).performClick()

        assertTrue(added)
        assertTrue(retaken)
    }

    @Test
    fun addIsDisabledWhileAdding() {
        show(uiState = identifiedZoro(isAdding = true))

        composeRule.onNodeWithText(string(R.string.scanner_add)).assertIsNotEnabled()
    }

    @Test
    fun textWithoutAMatchSaysSoAndCanBeRetaken() {
        var retaken = false
        show(
            uiState = ScannerUiState.Identified(CardIdentification(emptyList(), null, null, MatchMethod.NONE)),
            actions = ScannerActions(onScanAgain = { retaken = true }),
        )

        composeRule.onNodeWithText(string(R.string.scanner_no_match)).assertIsDisplayed()
        composeRule.onNodeWithTag(SCAN_CAROUSEL_TAG).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.scanner_retake)).performClick()

        assertTrue(retaken)
    }

    @Test
    fun anAddedCardIsConfirmedInASnackbar() {
        var shown = false
        show(
            message = ScannerMessage.Added("Roronoa Zoro", 2),
            actions = ScannerActions(onMessageShown = { shown = true }),
        )

        composeRule.onNodeWithText(string(R.string.scanner_added, 2, "Roronoa Zoro")).assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(10_000)
        composeRule.waitForIdle()

        assertTrue(shown)
    }

    @Test
    fun aFailedAddIsReported() {
        show(uiState = identifiedZoro(), message = ScannerMessage.AddFailed)

        composeRule.onNodeWithText(string(R.string.scanner_add_failed)).assertIsDisplayed()
    }

    @Test
    fun theSearchCanBeOpenedFromEveryOutcome() {
        var opened = 0
        val actions = ScannerActions(onSearchManually = { opened++ })
        val outcomes = listOf(
            identifiedZoro(),
            ScannerUiState.Identified(CardIdentification(emptyList(), null, null, MatchMethod.NONE)),
            ScannerUiState.NoText,
            ScannerUiState.Failed,
        )
        var outcome by mutableStateOf(outcomes.first())
        composeRule.setContent {
            OnePieceTCGManagerTheme {
                ScannerScreen(uiState = outcome, cameraStatus = CameraStatus.READY, torch = TorchState(), actions = actions)
            }
        }

        outcomes.forEach {
            outcome = it
            composeRule.onNodeWithText(string(R.string.scanner_search_manually)).performClick()
        }

        assertEquals(outcomes.size, opened)
    }

    private fun plural(@PluralsRes id: Int, quantity: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.resources.getQuantityString(id, quantity, quantity)
}
