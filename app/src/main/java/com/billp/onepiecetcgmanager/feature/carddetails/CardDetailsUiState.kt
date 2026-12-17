package com.billp.onepiecetcgmanager.feature.carddetails

import com.billp.onepiecetcgmanager.domain.model.CardDetails
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry

sealed interface CardDetailsUiState {

    data object Loading : CardDetailsUiState

    /** No catalog card has the requested ID, for example after following a stale link. */
    data object NotFound : CardDetailsUiState

    /**
     * @property pendingRemoval The entry the user asked to remove, awaiting confirmation.
     * @property updateFailed True until the failure of the last collection change has been shown.
     */
    data class Loaded(
        val details: CardDetails,
        val pendingRemoval: CollectionEntry? = null,
        val updateFailed: Boolean = false,
    ) : CardDetailsUiState
}
