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

/** Whether the scanner can use the camera. */
enum class CameraStatus {
    /** The device has no camera. */
    NO_CAMERA,

    /** Camera access has not been asked for yet. */
    PERMISSION_NOT_REQUESTED,

    /** Camera access was refused, but can be asked for again. */
    PERMISSION_DENIED,

    /** Camera access was refused for good; only the system settings can allow it. */
    PERMISSION_PERMANENTLY_DENIED,

    /** Camera access is allowed but the camera could not be opened, for example while another app uses it. */
    UNAVAILABLE,

    /** The camera is allowed and in use. */
    READY,
}

/** The camera light: [isAvailable] when the camera has one. */
data class TorchState(val isAvailable: Boolean = false, val isOn: Boolean = false)

data class ScannerActions(
    val onRequestPermission: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onRetryCamera: () -> Unit = {},
    val onTakePhoto: () -> Unit = {},
    val onToggleTorch: () -> Unit = {},
    val onScanAgain: () -> Unit = {},
)
