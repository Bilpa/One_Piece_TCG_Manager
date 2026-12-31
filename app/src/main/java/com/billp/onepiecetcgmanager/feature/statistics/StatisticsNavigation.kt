package com.billp.onepiecetcgmanager.feature.statistics

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** Collection statistics, opened from the Collection tab. */
@Serializable
data object StatisticsRoute

fun NavGraphBuilder.statisticsScreen(onBack: () -> Unit) {
    composable<StatisticsRoute> {
        StatisticsScreen(onBack = onBack)
    }
}
