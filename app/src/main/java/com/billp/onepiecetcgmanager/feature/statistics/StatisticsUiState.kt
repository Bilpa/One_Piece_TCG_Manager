package com.billp.onepiecetcgmanager.feature.statistics

import com.billp.onepiecetcgmanager.domain.model.CollectionStatistics

sealed interface StatisticsUiState {

    data object Loading : StatisticsUiState

    /** The collection could not be read. */
    data object LoadFailed : StatisticsUiState

    data class Loaded(val statistics: CollectionStatistics) : StatisticsUiState
}
