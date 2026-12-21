package com.billp.onepiecetcgmanager.feature.scanner

import android.graphics.Bitmap
import androidx.paging.testing.asSnapshot
import com.billp.onepiecetcgmanager.data.scanner.CapturedPhoto
import com.billp.onepiecetcgmanager.data.scanner.CardTextRecognizer
import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCollectionRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeTransactionRunner
import com.billp.onepiecetcgmanager.domain.fake.MutableClock
import com.billp.onepiecetcgmanager.domain.fake.SequentialIdGenerator
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.MatchMethod
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.model.RecognizedText
import com.billp.onepiecetcgmanager.domain.repository.CardCatalogRepository
import com.billp.onepiecetcgmanager.domain.usecase.AddCardToCollection
import com.billp.onepiecetcgmanager.domain.usecase.IdentifyCard
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCardSets
import com.billp.onepiecetcgmanager.domain.usecase.SearchCards
import com.billp.onepiecetcgmanager.testing.MainDispatcherRule
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zoro = testCard(id = "en:OP01-025", name = "Roronoa Zoro")
    private val zoroAltArt = testCard(id = "en:OP01-025_p1", name = "Roronoa Zoro")
    private val law = testCard(id = "en:OP01-002", name = "Trafalgar Law")
    private val catalog = FakeCardCatalogRepository(cards = listOf(zoro, zoroAltArt, law))
    private val collection = FakeCollectionRepository(catalog)
    private val recognizer = FakeCardTextRecognizer()

    /**
     * Keeps each ViewModel's state observed, as a visible screen does. Created during the test, after
     * the main dispatcher has been replaced, as is the ViewModel.
     */
    private val observer by lazy { CoroutineScope(UnconfinedTestDispatcher()) }

    private val viewModel by lazy { viewModel() }

    /** [addCatalog] is the catalog that adding looks the card up in. */
    private fun viewModel(addCatalog: CardCatalogRepository = catalog) = ScannerViewModel(
        textRecognizer = recognizer,
        identifyCard = IdentifyCard(catalog),
        addCardToCollection = addCardToCollection(addCatalog),
        collectionRepository = collection,
        searchCards = SearchCards(catalog),
        observeCardSets = ObserveCardSets(catalog),
    ).also { viewModel ->
        observer.launch { viewModel.uiState.collect {} }
        observer.launch { viewModel.manualSearch.collect {} }
    }

    private fun addCardToCollection(addCatalog: CardCatalogRepository = catalog) =
        AddCardToCollection(addCatalog, collection, FakeTransactionRunner(), MutableClock(), SequentialIdGenerator())

    @After
    fun stopObserving() {
        observer.cancel()
    }

    private val ScannerViewModel.identified: ScannerUiState.Identified
        get() = uiState.value as ScannerUiState.Identified

    private fun ScannerViewModel.scan() {
        assertTrue(onCaptureStarted())
        onPhotoCaptured(TestPhoto)
    }

    /** Scans a photo reading the number shared by [zoro] and [zoroAltArt]. */
    private fun ScannerViewModel.scanZoro() {
        recognizer.result = { RecognizedText(listOf("Roronoa Zoro", "OP01-025")) }
        scan()
    }

    private fun scan() = viewModel.scan()

    @Test
    fun theScannerStartsReady() {
        assertEquals(ScannerUiState.Ready, viewModel.uiState.value)
    }

    @Test
    fun recognizedTextIsMatchedAgainstTheCatalog() = runTest {
        recognizer.result = { RecognizedText(listOf("Roronoa Zoro", "OP01-025")) }

        scan()

        val state = viewModel.uiState.value as ScannerUiState.Identified
        assertEquals(MatchMethod.CARD_NUMBER, state.identification.matchMethod)
        assertEquals(listOf(zoro, zoroAltArt), state.identification.candidates)
        assertEquals(1, recognizer.photos.size)
    }

    @Test
    fun unmatchedTextIsStillAResult() = runTest {
        recognizer.result = { RecognizedText(listOf("Unknown Pirate")) }

        scan()

        val state = viewModel.uiState.value as ScannerUiState.Identified
        assertEquals(MatchMethod.NONE, state.identification.matchMethod)
    }

    @Test
    fun aPhotoWithoutTextSaysSo() = runTest {
        recognizer.result = { RecognizedText(emptyList()) }

        scan()

        assertEquals(ScannerUiState.NoText, viewModel.uiState.value)
    }

    @Test
    fun aRecognitionErrorIsShown() = runTest {
        recognizer.result = { throw IOException("Model unavailable") }

        scan()

        assertEquals(ScannerUiState.Failed, viewModel.uiState.value)
    }

    @Test
    fun aFailedCaptureIsShownAndCanBeRetried() = runTest {
        assertTrue(viewModel.onCaptureStarted())

        viewModel.onCaptureFailed()
        assertEquals(ScannerUiState.Failed, viewModel.uiState.value)

        viewModel.onScanAgain()
        assertEquals(ScannerUiState.Ready, viewModel.uiState.value)
    }

    @Test
    fun theShutterIsIgnoredWhileAScanIsInProgress() = runTest {
        val gate = CompletableDeferred<RecognizedText>()
        recognizer.result = { gate.await() }

        scan()
        assertEquals(ScannerUiState.Processing, viewModel.uiState.value)
        assertFalse(viewModel.onCaptureStarted())
        viewModel.onPhotoCaptured(TestPhoto)

        gate.complete(RecognizedText(listOf("OP01-025")))
        assertTrue(viewModel.uiState.value is ScannerUiState.Identified)
        assertEquals(1, recognizer.photos.size)
    }

    @Test
    fun scanningAgainDiscardsAScanInProgress() = runTest {
        val gate = CompletableDeferred<RecognizedText>()
        recognizer.result = { gate.await() }
        scan()

        viewModel.onScanAgain()
        gate.complete(RecognizedText(listOf("OP01-025")))

        assertEquals(ScannerUiState.Ready, viewModel.uiState.value)
    }

    @Test
    fun scanningAgainAfterAResultReadiesTheCamera() = runTest {
        recognizer.result = { RecognizedText(listOf("OP01-025")) }
        scan()

        viewModel.onScanAgain()

        assertEquals(ScannerUiState.Ready, viewModel.uiState.value)
        scan()
        assertTrue(viewModel.uiState.value is ScannerUiState.Identified)
    }

    @Test
    fun aPhotoWithoutAPressedShutterIsIgnored() = runTest {
        viewModel.onPhotoCaptured(TestPhoto)

        assertEquals(ScannerUiState.Ready, viewModel.uiState.value)
        assertTrue(recognizer.photos.isEmpty())
    }

    @Test
    fun theBestMatchIsSelectedWithOneCopy() = runTest {
        viewModel.scanZoro()

        assertEquals(zoro, viewModel.identified.selectedCard)
        assertEquals(1, viewModel.identified.quantity)
        assertFalse(viewModel.identified.isAdding)
    }

    @Test
    fun anotherCandidateCanBeSelected() = runTest {
        viewModel.scanZoro()

        viewModel.onCandidateSelected(1)
        assertEquals(zoroAltArt, viewModel.identified.selectedCard)

        viewModel.onCandidateSelected(5)
        assertEquals(zoroAltArt, viewModel.identified.selectedCard)
    }

    @Test
    fun theQuantityStaysWithinItsLimits() = runTest {
        viewModel.scanZoro()

        viewModel.onQuantityChange(3)
        assertEquals(3, viewModel.identified.quantity)
        viewModel.onQuantityChange(0)
        assertEquals(1, viewModel.identified.quantity)
        viewModel.onQuantityChange(MAX_SCAN_QUANTITY + 1)
        assertEquals(MAX_SCAN_QUANTITY, viewModel.identified.quantity)
    }

    @Test
    fun nothingIsAddedWithoutConfirmation() = runTest {
        viewModel.scanZoro()
        viewModel.onCandidateSelected(1)
        viewModel.onQuantityChange(2)

        viewModel.onScanAgain()

        assertTrue(collection.observeEntries().first().isEmpty())
        assertEquals(ScannerUiState.Ready, viewModel.uiState.value)
    }

    @Test
    fun theSelectedCardIsAddedWithItsQuantityAndTheCameraIsReadyAgain() = runTest {
        viewModel.scanZoro()
        viewModel.onCandidateSelected(1)
        viewModel.onQuantityChange(2)

        viewModel.onAddToCollection()

        val entry = collection.observeEntries().first().single().entry
        assertEquals(zoroAltArt.id, entry.cardId)
        assertEquals(Quantity(2), entry.quantity)
        assertEquals(CardCondition.UNKNOWN, entry.condition)
        assertEquals(ScannerUiState.Ready, viewModel.uiState.value)
        assertEquals(ScannerMessage.Added("Roronoa Zoro", 2), viewModel.message.value)

        viewModel.onMessageShown()
        assertNull(viewModel.message.value)
    }

    @Test
    fun ownedCopiesOfTheCandidatesAreShown() = runTest {
        addCardToCollection()(zoro.id, Quantity(3), CardCondition.NEAR_MINT)

        viewModel.scanZoro()

        assertEquals(mapOf(zoro.id to 3), viewModel.identified.ownedQuantities)
    }

    @Test
    fun aCardThatCannotBeAddedStaysOnScreen() = runTest {
        val viewModel = viewModel(addCatalog = FakeCardCatalogRepository())
        viewModel.scanZoro()

        viewModel.onAddToCollection()

        assertEquals(ScannerMessage.AddFailed, viewModel.message.value)
        assertEquals(zoro, viewModel.identified.selectedCard)
        assertFalse(viewModel.identified.isAdding)
        assertTrue(collection.observeEntries().first().isEmpty())
    }

    @Test
    fun aResultWithoutCandidatesAddsNothing() = runTest {
        recognizer.result = { RecognizedText(listOf("Unknown Pirate")) }
        scan()

        viewModel.onAddToCollection()

        assertTrue(collection.observeEntries().first().isEmpty())
        assertNull(viewModel.message.value)
    }

    @Test
    fun theManualSearchStartsWithTheReadNumber() = runTest {
        viewModel.scanZoro()

        viewModel.onSearchManually()

        assertEquals("OP01-025", viewModel.manualSearch.value?.text)
    }

    @Test
    fun theManualSearchStartsEmptyWhenNothingWasRead() = runTest {
        recognizer.result = { RecognizedText(emptyList()) }
        scan()

        viewModel.onSearchManually()

        assertEquals("", viewModel.manualSearch.value?.text)
        assertEquals(listOf(law, zoro, zoroAltArt), viewModel.searchResults.asSnapshot())
    }

    @Test
    fun theManualSearchFollowsTheTextOnceTypingPauses() = runTest {
        viewModel.onSearchManually()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.searchResults.collect {} }
        runCurrent()

        viewModel.onManualSearchTextChange(" law ")
        assertEquals(" law ", viewModel.manualSearch.value?.text)
        advanceTimeBy(299)
        runCurrent()
        assertEquals("", catalog.lastQuery?.text)

        advanceTimeBy(2)
        runCurrent()
        assertEquals("law", catalog.lastQuery?.text)
    }

    @Test
    fun aPickedCardBecomesTheSelectedCandidateWithoutBeingAdded() = runTest {
        viewModel.scanZoro()
        viewModel.onSearchManually()

        viewModel.onManualCardPicked(law)

        assertNull(viewModel.manualSearch.value)
        assertEquals(listOf(law, zoro, zoroAltArt), viewModel.identified.identification.candidates)
        assertEquals(law, viewModel.identified.selectedCard)
        assertEquals("OP01-025", viewModel.identified.identification.extractedCardNumber)
        assertTrue(collection.observeEntries().first().isEmpty())
    }

    @Test
    fun pickingACandidateMovesItFirst() = runTest {
        viewModel.scanZoro()
        viewModel.onSearchManually()

        viewModel.onManualCardPicked(zoroAltArt)

        assertEquals(listOf(zoroAltArt, zoro), viewModel.identified.identification.candidates)
    }

    @Test
    fun aCardPickedAfterAFailedScanIsTheOnlyCandidate() = runTest {
        recognizer.result = { throw IOException("Model unavailable") }
        scan()
        viewModel.onSearchManually()

        viewModel.onManualCardPicked(law)

        assertEquals(listOf(law), viewModel.identified.identification.candidates)
        assertEquals(MatchMethod.NONE, viewModel.identified.identification.matchMethod)
    }

    @Test
    fun closingTheManualSearchKeepsTheResult() = runTest {
        viewModel.scanZoro()
        viewModel.onSearchManually()

        viewModel.onManualSearchClosed()
        viewModel.onManualSearchTextChange("law")

        assertNull(viewModel.manualSearch.value)
        assertEquals(zoro, viewModel.identified.selectedCard)
    }

    private object TestPhoto : CapturedPhoto {
        override val rotationDegrees = 0
        override fun decode(): Bitmap = error("The fake recognizer does not decode photos")
    }

    private class FakeCardTextRecognizer : CardTextRecognizer {
        var result: suspend () -> RecognizedText = { RecognizedText(emptyList()) }
        val photos = mutableListOf<CapturedPhoto>()

        override suspend fun recognize(photo: CapturedPhoto): RecognizedText {
            photos += photo
            return result()
        }
    }
}
