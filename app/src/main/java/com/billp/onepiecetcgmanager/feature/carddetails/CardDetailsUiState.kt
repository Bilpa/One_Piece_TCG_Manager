package com.billp.onepiecetcgmanager.feature.carddetails

import com.billp.onepiecetcgmanager.domain.model.CardDetails
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity

sealed interface CardDetailsUiState {

    data object Loading : CardDetailsUiState

    /** No catalog card has the requested ID, for example after following a stale link. */
    data object NotFound : CardDetailsUiState

    /**
     * @property pendingRemoval The entry the user asked to remove, awaiting confirmation.
     * @property message The outcome of the last collection change, until it has been shown.
     */
    data class Loaded(
        val details: CardDetails,
        val pendingRemoval: CollectionEntry? = null,
        val message: CardDetailsMessage? = null,
    ) : CardDetailsUiState
}

/** A one-time message about a collection change. */
sealed interface CardDetailsMessage {
    /** The change could not be applied. */
    data object UpdateFailed : CardDetailsMessage

    /** Changing a condition joined the copies to the entry already in that condition. */
    data class CopiesCombined(val quantity: Quantity) : CardDetailsMessage
}
