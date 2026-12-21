package com.billp.onepiecetcgmanager.feature.scanner

import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardIdentification
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.MatchMethod

/** The most copies added from one scan. */
const val MAX_SCAN_QUANTITY = 99

/** Where a scan is; the camera permission is handled by the screen. */
sealed interface ScannerUiState {

    /** The camera is ready for the shutter. */
    data object Ready : ScannerUiState

    /** A photo is being taken and read. */
    data object Processing : ScannerUiState

    /**
     * The photo's text was read and matched against the catalog; there may be no candidates. Nothing is
     * added until the user confirms the selected candidate.
     *
     * @property selectedIndex The candidate to add; the best match until the user picks another.
     * @property quantity Copies to add, from 1 to [MAX_SCAN_QUANTITY].
     * @property ownedQuantities Copies already owned of each candidate, by card ID; absent when none.
     * @property isAdding True while the selected candidate is being added.
     */
    data class Identified(
        val identification: CardIdentification,
        val selectedIndex: Int = 0,
        val quantity: Int = 1,
        val ownedQuantities: Map<String, Int> = emptyMap(),
        val isAdding: Boolean = false,
    ) : ScannerUiState {
        val selectedCard: Card? get() = identification.candidates.getOrNull(selectedIndex)
    }

    /** No text was found in the card frame, for example because the card was out of focus. */
    data object NoText : ScannerUiState

    /** The photo could not be taken or read. */
    data object Failed : ScannerUiState
}

/** The card number or name the candidates were found by. */
internal val CardIdentification.readText: String?
    get() = when (matchMethod) {
        MatchMethod.CARD_NUMBER -> extractedCardNumber
        MatchMethod.NAME -> extractedName
        MatchMethod.NONE -> null
    }

/**
 * The manual search, open while the user looks for the scanned card in the catalog.
 *
 * @property text The search text, starting with what was read.
 * @property sets Every set, to label the results.
 * @property ownedQuantities Copies owned per card ID.
 */
data class ManualSearchUiState(
    val text: String,
    val sets: List<CardSet> = emptyList(),
    val ownedQuantities: Map<String, Int> = emptyMap(),
)

/** A one-off message for the scanner to show, such as in a snackbar. */
sealed interface ScannerMessage {

    /** [quantity] copies of the card named [cardName] were added to the collection. */
    data class Added(val cardName: String, val quantity: Int) : ScannerMessage

    /** The selected card could not be added; the result stays on screen to try again. */
    data object AddFailed : ScannerMessage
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
    val onCandidateSelected: (index: Int) -> Unit = {},
    val onQuantityChange: (quantity: Int) -> Unit = {},
    val onAddToCollection: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
    val onSearchManually: () -> Unit = {},
)
