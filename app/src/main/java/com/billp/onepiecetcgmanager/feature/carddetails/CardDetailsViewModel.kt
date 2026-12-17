package com.billp.onepiecetcgmanager.feature.carddetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.usecase.AddCardResult
import com.billp.onepiecetcgmanager.domain.usecase.AddCardToCollection
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCardDetails
import com.billp.onepiecetcgmanager.domain.usecase.RemoveCollectionEntry
import com.billp.onepiecetcgmanager.domain.usecase.UpdateCollectionEntryQuantity
import com.billp.onepiecetcgmanager.domain.usecase.UpdateQuantityResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The route argument holding the card ID; both details routes name it this way. */
internal const val CARD_ID_ARG = "cardId"

/** Keeps upstream flows alive across configuration changes. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

@HiltViewModel
class CardDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeCardDetails: ObserveCardDetails,
    private val addCardToCollection: AddCardToCollection,
    private val updateCollectionEntryQuantity: UpdateCollectionEntryQuantity,
    private val removeCollectionEntry: RemoveCollectionEntry,
) : ViewModel() {

    private val cardId: String = checkNotNull(savedStateHandle[CARD_ID_ARG]) { "Missing $CARD_ID_ARG" }
    private val pendingRemoval = MutableStateFlow<CollectionEntry?>(null)
    private val updateFailed = MutableStateFlow(false)

    val uiState: StateFlow<CardDetailsUiState> = combine(
        observeCardDetails(cardId),
        pendingRemoval,
        updateFailed,
    ) { details, pendingRemoval, updateFailed ->
        if (details == null) {
            CardDetailsUiState.NotFound
        } else {
            CardDetailsUiState.Loaded(details, pendingRemoval, updateFailed)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CardDetailsUiState.Loading)

    /** Adds [quantity] copies in unassessed condition, joining an existing entry for them. */
    fun onAddToCollection(quantity: Int) {
        mutate { addCardToCollection(cardId, Quantity(quantity), CardCondition.UNKNOWN) !is AddCardResult.CardNotFound }
    }

    /** Adds one copy to [entry]. */
    fun onIncrement(entry: CollectionEntry) {
        mutate { addCardToCollection(cardId, Quantity.ONE, entry.condition) !is AddCardResult.CardNotFound }
    }

    /** Removes one copy from [entry]; for its last copy, asks to remove the entry instead. */
    fun onDecrement(entry: CollectionEntry) {
        if (entry.quantity == Quantity.ONE) {
            pendingRemoval.value = entry
            return
        }
        mutate {
            updateCollectionEntryQuantity(entry.id, Quantity(entry.quantity.value - 1)) is UpdateQuantityResult.Updated
        }
    }

    /** Asks to remove [entry] and all its copies. */
    fun onRemove(entry: CollectionEntry) {
        pendingRemoval.value = entry
    }

    fun onConfirmRemoval() {
        val entry = pendingRemoval.value ?: return
        pendingRemoval.value = null
        // An entry already removed elsewhere is not a failure.
        mutate { removeCollectionEntry(entry.id); true }
    }

    fun onDismissRemoval() {
        pendingRemoval.value = null
    }

    fun onUpdateFailureShown() {
        updateFailed.value = false
    }

    /** Runs a collection change; [change] returns false when it could not be applied. */
    private fun mutate(change: suspend () -> Boolean) {
        viewModelScope.launch {
            val applied = try {
                change()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            if (!applied) updateFailed.value = true
        }
    }
}
