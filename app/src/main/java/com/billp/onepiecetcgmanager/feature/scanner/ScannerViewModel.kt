package com.billp.onepiecetcgmanager.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billp.onepiecetcgmanager.data.scanner.CapturedPhoto
import com.billp.onepiecetcgmanager.data.scanner.CardTextRecognizer
import com.billp.onepiecetcgmanager.domain.usecase.IdentifyCard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Reads a captured photo and matches its text against the catalog. It never changes the collection:
 * the result only suggests cards for the user to confirm.
 */
@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val textRecognizer: CardTextRecognizer,
    private val identifyCard: IdentifyCard,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScannerUiState>(ScannerUiState.Ready)
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private var scanJob: Job? = null

    /**
     * Called when the shutter is pressed. Returns false, and the photo should not be taken, unless the
     * scanner is ready; this ignores repeated presses.
     */
    fun onCaptureStarted(): Boolean {
        if (_uiState.value != ScannerUiState.Ready) return false
        _uiState.value = ScannerUiState.Processing
        return true
    }

    /** Reads [photo], taken after [onCaptureStarted]. A photo arriving after the scan was reset is ignored. */
    fun onPhotoCaptured(photo: CapturedPhoto) {
        if (_uiState.value != ScannerUiState.Processing || scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            _uiState.value = try {
                val text = textRecognizer.recognize(photo)
                if (text.lines.isEmpty()) ScannerUiState.NoText else ScannerUiState.Identified(identifyCard(text))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ScannerUiState.Failed
            }
        }
    }

    /** The camera could not take the photo. */
    fun onCaptureFailed() {
        if (_uiState.value == ScannerUiState.Processing && scanJob?.isActive != true) {
            _uiState.value = ScannerUiState.Failed
        }
    }

    /** Discards the current result, or a scan in progress, and readies the camera for the next card. */
    fun onScanAgain() {
        scanJob?.cancel()
        scanJob = null
        _uiState.value = ScannerUiState.Ready
    }
}
