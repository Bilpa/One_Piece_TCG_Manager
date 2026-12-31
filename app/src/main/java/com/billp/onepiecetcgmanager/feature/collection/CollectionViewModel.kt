package com.billp.onepiecetcgmanager.feature.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CollectionSort
import com.billp.onepiecetcgmanager.domain.model.Rarity
import com.billp.onepiecetcgmanager.domain.repository.UserPreferencesRepository
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCardSets
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCollection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Keeps upstream flows alive across configuration changes. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CollectionViewModel @Inject constructor(
    observeCollection: ObserveCollection,
    observeCardSets: ObserveCardSets,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val mutableSearchText = MutableStateFlow("")
    private val filters = MutableStateFlow(CollectionFilters())

    /** The search field's text, updated on every keystroke. */
    val searchText: StateFlow<String> = mutableSearchText.asStateFlow()

    /** Sets that owned cards belong to, whatever the filters. */
    private val ownedSets = combine(observeCollection(), observeCardSets()) { collection, sets ->
        val ownedSetIds = collection.entries.mapNotNullTo(HashSet()) { it.card.setId }
        sets.filter { it.id in ownedSetIds }
    }

    // The collection is filtered in memory, so the search applies on every keystroke.
    private val view = combine(mutableSearchText, filters) { text, filters -> filters.toQuery(text) }
        .distinctUntilChanged()
        .flatMapLatest { query -> observeCollection(query) }

    val uiState: StateFlow<CollectionUiState> = combine<_, _, _, _, CollectionUiState>(
        view,
        filters,
        ownedSets,
        preferencesRepository.preferences.map { it.collectionDisplayMode }.distinctUntilChanged(),
    ) { view, filters, sets, displayMode ->
        CollectionUiState.Loaded(
            entries = view.entries,
            summary = view.summary,
            filters = filters,
            sets = sets.filter { filters.language == null || it.language == filters.language },
            displayMode = displayMode,
        )
    }
        .catch { emit(CollectionUiState.LoadFailed) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CollectionUiState.Loading)

    fun onSearchTextChange(text: String) {
        mutableSearchText.value = text
    }

    /** Selects a language, or all with null. A selected set of another language is cleared. */
    fun onLanguageSelected(language: CardLanguage?) {
        val sets = (uiState.value as? CollectionUiState.Loaded)?.sets.orEmpty()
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

    /** Shows only favorite cards, or all cards again. */
    fun onFavoritesOnlyToggled() {
        filters.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun onConditionToggled(condition: CardCondition) {
        filters.update { it.copy(conditions = it.conditions.toggle(condition)) }
    }

    fun onSortSelected(sort: CollectionSort) {
        filters.update { it.copy(sort = sort) }
    }

    /** Shows the entries in [mode] from now on, also after the app restarts. */
    fun onDisplayModeSelected(mode: CardDisplayMode) {
        viewModelScope.launch { preferencesRepository.setCollectionDisplayMode(mode) }
    }

    /** Clears the search text and every filter; the sort order is kept. */
    fun onClearFilters() {
        mutableSearchText.value = ""
        filters.update { CollectionFilters(sort = it.sort) }
    }

    private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value
}
