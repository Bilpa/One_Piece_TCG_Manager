package com.billp.onepiecetcgmanager.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSort
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CatalogImportStatus
import com.billp.onepiecetcgmanager.domain.model.Rarity
import com.billp.onepiecetcgmanager.domain.repository.UserPreferencesRepository
import com.billp.onepiecetcgmanager.domain.usecase.EnsureCatalogImported
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCardSets
import com.billp.onepiecetcgmanager.domain.usecase.ObserveOwnedQuantities
import com.billp.onepiecetcgmanager.domain.usecase.SearchCards
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Wait after the last keystroke before searching, so typing does not query on every letter. */
internal const val SEARCH_DEBOUNCE_MILLIS = 300L

/** Keeps upstream flows alive across configuration changes. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class CatalogViewModel @Inject constructor(
    searchCards: SearchCards,
    observeCardSets: ObserveCardSets,
    observeOwnedQuantities: ObserveOwnedQuantities,
    private val ensureCatalogImported: EnsureCatalogImported,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val mutableSearchText = MutableStateFlow("")
    private val filters = MutableStateFlow(CatalogFilters())
    private val allSets = observeCardSets()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The search field's text, updated on every keystroke. */
    val searchText: StateFlow<String> = mutableSearchText.asStateFlow()

    val uiState: StateFlow<CatalogUiState> = combine(
        filters,
        allSets,
        observeOwnedQuantities(),
        ensureCatalogImported.status.map(::toCatalogStatus),
        preferencesRepository.preferences.map { it.catalogDisplayMode }.distinctUntilChanged(),
    ) { filters, sets, owned, status, displayMode ->
        CatalogUiState(
            filters = filters,
            sets = sets.filter { filters.language == null || it.language == filters.language },
            ownedQuantities = owned,
            status = status,
            displayMode = displayMode,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CatalogUiState())

    /** Matching cards, page by page. Typing is debounced; clearing the search applies at once. */
    val cards: Flow<PagingData<Card>> = combine(
        mutableSearchText
            .map { it.trim() }
            .distinctUntilChanged()
            .debounce { text -> if (text.isEmpty()) 0L else SEARCH_DEBOUNCE_MILLIS },
        filters,
    ) { text, filters -> filters.toQuery(text) }
        .distinctUntilChanged()
        .flatMapLatest { query -> searchCards(query) }
        .cachedIn(viewModelScope)

    fun onSearchTextChange(text: String) {
        mutableSearchText.value = text
    }

    /** Selects a language, or all with null. A selected set of another language is cleared. */
    fun onLanguageSelected(language: CardLanguage?) {
        val sets = allSets.value
        filters.update { current ->
            val setLanguage = sets.firstOrNull { it.id == current.setId }?.language
            current.copy(
                language = language,
                setId = current.setId.takeIf { language == null || setLanguage == language },
            )
        }
    }

    /** Selects a set, or all with null. */
    fun onSetSelected(setId: String?) {
        filters.update { it.copy(setId = setId) }
    }

    fun onColorToggled(color: CardColor) {
        filters.update { it.copy(colors = it.colors.toggle(color)) }
    }

    fun onRarityToggled(rarity: Rarity) {
        filters.update { it.copy(rarities = it.rarities.toggle(rarity)) }
    }

    fun onCardTypeToggled(cardType: CardType) {
        filters.update { it.copy(cardTypes = it.cardTypes.toggle(cardType)) }
    }

    fun onSortSelected(sort: CardSort) {
        filters.update { it.copy(sort = sort) }
    }

    /** Clears the search text and every filter; the sort order is kept. */
    fun onClearFilters() {
        mutableSearchText.value = ""
        filters.update { CatalogFilters(sort = it.sort) }
    }

    /** Shows the cards in [mode] from now on, also after the app restarts. */
    fun onDisplayModeSelected(mode: CardDisplayMode) {
        viewModelScope.launch { preferencesRepository.setCatalogDisplayMode(mode) }
    }

    fun onRetryImport() {
        viewModelScope.launch { ensureCatalogImported() }
    }

    private fun toCatalogStatus(status: CatalogImportStatus): CatalogStatus = when (status) {
        CatalogImportStatus.Idle, CatalogImportStatus.Importing -> CatalogStatus.PREPARING
        is CatalogImportStatus.Finished ->
            if (status.hasFailures) CatalogStatus.FAILED else CatalogStatus.READY
    }

    private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value
}
