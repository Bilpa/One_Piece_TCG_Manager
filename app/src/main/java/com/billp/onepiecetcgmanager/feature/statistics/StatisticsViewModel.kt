package com.billp.onepiecetcgmanager.feature.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCollectionStatistics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Keeps upstream flows alive across configuration changes. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    observeCollectionStatistics: ObserveCollectionStatistics,
) : ViewModel() {

    val uiState: StateFlow<StatisticsUiState> = observeCollectionStatistics()
        .map<_, StatisticsUiState> { StatisticsUiState.Loaded(it) }
        .catch { emit(StatisticsUiState.LoadFailed) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), StatisticsUiState.Loading)
}
