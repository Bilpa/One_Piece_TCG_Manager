package com.billp.onepiecetcgmanager.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billp.onepiecetcgmanager.data.scanner.CapturedPhoto
import com.billp.onepiecetcgmanager.data.scanner.CardTextRecognizer
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardIdentification
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.MatchMethod
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import com.billp.onepiecetcgmanager.domain.usecase.AddCardResult
import com.billp.onepiecetcgmanager.domain.usecase.AddCardToCollection
import com.billp.onepiecetcgmanager.domain.usecase.IdentifyCard
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCardSets
import com.billp.onepiecetcgmanager.domain.usecase.SearchCards
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Keeps upstream flows alive across configuration changes. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

/** Waits for a pause in typing before searching. */
private const val SEARCH_DEBOUNCE_MILLIS = 300L

/**
 * Reads a captured photo, matches its text against the catalog and adds the candidate the user
 * confirms. When the right card is not among the candidates, the user can search the catalog for it.
 * Nothing is added without confirmation.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val textRecognizer: CardTextRecognizer,
    private val identifyCard: IdentifyCard,
    private val addCardToCollection: AddCardToCollection,
    collectionRepository: CollectionRepository,
    searchCards: SearchCards,
    observeCardSets: ObserveCardSets,
) : ViewModel() {

    private val scan = MutableStateFlow<ScannerUiState>(ScannerUiState.Ready)
    private val ownedQuantities = collectionRepository.observeOwnedQuantities()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), replay = 1)

    /** The manual search's text; null while the search is closed. */
    private val manualSearchText = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ScannerUiState> = combine(
        scan,
        ownedQuantities,
    ) { scan, owned ->
        if (scan is ScannerUiState.Identified) {
            val candidateIds = scan.identification.candidates.mapTo(HashSet()) { it.id }
            scan.copy(ownedQuantities = owned.filterKeys { it in candidateIds })
        } else {
            scan
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ScannerUiState.Ready)

    private val _message = MutableStateFlow<ScannerMessage?>(null)

    /** The message to show, until [onMessageShown]. */
    val message: StateFlow<ScannerMessage?> = _message.asStateFlow()

    /** The manual search, or null while it is closed. */
    val manualSearch: StateFlow<ManualSearchUiState?> = combine(
        manualSearchText,
        observeCardSets(),
        ownedQuantities,
    ) { text, sets, owned ->
        text?.let { ManualSearchUiState(it, sets, owned) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** The manual search's results, page by page. Typing is debounced; clearing applies at once. */
    val searchResults: Flow<PagingData<Card>> = manualSearchText
        .filterNotNull()
        .map { it.trim() }
        .distinctUntilChanged()
        .debounce { text -> if (text.isEmpty()) 0L else SEARCH_DEBOUNCE_MILLIS }
        .flatMapLatest { text -> searchCards(CardQuery(text = text)) }
        .cachedIn(viewModelScope)

    private var scanJob: Job? = null

    /**
     * Called when the shutter is pressed. Returns false, and the photo should not be taken, unless the
     * scanner is ready; this ignores repeated presses.
     */
    fun onCaptureStarted(): Boolean {
        if (scan.value != ScannerUiState.Ready) return false
        scan.value = ScannerUiState.Processing
        return true
    }

    /** Reads [photo], taken after [onCaptureStarted]. A photo arriving after the scan was reset is ignored. */
    fun onPhotoCaptured(photo: CapturedPhoto) {
        if (scan.value != ScannerUiState.Processing || scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            scan.value = try {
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
        if (scan.value == ScannerUiState.Processing && scanJob?.isActive != true) {
            scan.value = ScannerUiState.Failed
        }
    }

    /** Selects the candidate at [index] to add. */
    fun onCandidateSelected(index: Int) {
        updateIdentified { state ->
            if (index in state.identification.candidates.indices) state.copy(selectedIndex = index) else state
        }
    }

    /** Sets the copies to add, kept between 1 and [MAX_SCAN_QUANTITY]. */
    fun onQuantityChange(quantity: Int) {
        updateIdentified { it.copy(quantity = quantity.coerceIn(1, MAX_SCAN_QUANTITY)) }
    }

    /**
     * Adds the selected candidate in unassessed condition, joining an existing entry for it. Then the
     * camera is ready for the next card; on failure the result stays on screen.
     */
    fun onAddToCollection() {
        val state = scan.value as? ScannerUiState.Identified ?: return
        val card = state.selectedCard ?: return
        if (state.isAdding) return
        scan.value = state.copy(isAdding = true)
        viewModelScope.launch {
            val added = try {
                addCardToCollection(card.id, Quantity(state.quantity), CardCondition.UNKNOWN) !is AddCardResult.CardNotFound
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            if (added) {
                _message.value = ScannerMessage.Added(card.name, state.quantity)
                // Unless the user already moved on, for example by retaking the photo.
                scan.update { current -> if (current is ScannerUiState.Identified) ScannerUiState.Ready else current }
            } else {
                _message.value = ScannerMessage.AddFailed
                updateIdentified { it.copy(isAdding = false) }
            }
        }
    }

    /** Opens the manual search, starting with the card number or name that was read. */
    fun onSearchManually() {
        val identified = scan.value as? ScannerUiState.Identified
        manualSearchText.value = identified?.identification?.readText.orEmpty()
    }

    fun onManualSearchTextChange(text: String) {
        if (manualSearchText.value != null) manualSearchText.value = text
    }

    fun onManualSearchClosed() {
        manualSearchText.value = null
    }

    /**
     * Makes [card], picked in the manual search, the selected candidate, ahead of the scan's own
     * candidates. It is added only when the user confirms it.
     */
    fun onManualCardPicked(card: Card) {
        scanJob?.cancel()
        scanJob = null
        manualSearchText.value = null
        val previous = (scan.value as? ScannerUiState.Identified)?.identification
        val identification = previous
            ?.copy(candidates = listOf(card) + previous.candidates.filter { it.id != card.id })
            ?: CardIdentification(listOf(card), extractedCardNumber = null, extractedName = null, MatchMethod.NONE)
        scan.value = ScannerUiState.Identified(identification)
    }

    fun onMessageShown() {
        _message.value = null
    }

    /** Discards the current result, or a scan in progress, and readies the camera for the next card. */
    fun onScanAgain() {
        scanJob?.cancel()
        scanJob = null
        scan.value = ScannerUiState.Ready
    }

    private fun updateIdentified(change: (ScannerUiState.Identified) -> ScannerUiState.Identified) {
        scan.update { current -> if (current is ScannerUiState.Identified) change(current) else current }
    }
}
