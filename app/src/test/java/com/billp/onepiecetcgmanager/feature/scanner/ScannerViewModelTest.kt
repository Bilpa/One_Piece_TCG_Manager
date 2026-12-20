package com.billp.onepiecetcgmanager.feature.scanner

import android.graphics.Bitmap
import com.billp.onepiecetcgmanager.data.scanner.CapturedPhoto
import com.billp.onepiecetcgmanager.data.scanner.CardTextRecognizer
import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.MatchMethod
import com.billp.onepiecetcgmanager.domain.model.RecognizedText
import com.billp.onepiecetcgmanager.domain.usecase.IdentifyCard
import com.billp.onepiecetcgmanager.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class ScannerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zoro = testCard(id = "en:OP01-025", name = "Roronoa Zoro")
    private val recognizer = FakeCardTextRecognizer()
    private val viewModel = ScannerViewModel(
        textRecognizer = recognizer,
        identifyCard = IdentifyCard(FakeCardCatalogRepository(cards = listOf(zoro))),
    )

    private fun scan() {
        assertTrue(viewModel.onCaptureStarted())
        viewModel.onPhotoCaptured(TestPhoto)
    }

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
        assertEquals(listOf(zoro), state.identification.candidates)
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
