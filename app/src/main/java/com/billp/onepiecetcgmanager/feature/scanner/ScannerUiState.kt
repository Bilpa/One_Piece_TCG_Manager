package com.billp.onepiecetcgmanager.feature.scanner

import com.billp.onepiecetcgmanager.domain.model.CardIdentification

/** Where a scan is; the camera permission is handled by the screen. */
sealed interface ScannerUiState {

    /** The camera is ready for the shutter. */
    data object Ready : ScannerUiState

    /** A photo is being taken and read. */
    data object Processing : ScannerUiState

    /** The photo's text was read and matched against the catalog; there may be no candidates. */
    data class Identified(val identification: CardIdentification) : ScannerUiState

    /** No text was found in the card frame, for example because the card was out of focus. */
    data object NoText : ScannerUiState

    /** The photo could not be taken or read. */
    data object Failed : ScannerUiState
}
