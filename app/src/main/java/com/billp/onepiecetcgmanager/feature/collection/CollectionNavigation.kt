package com.billp.onepiecetcgmanager.feature.collection

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** The Collection tab's navigation graph; it starts at [CollectionRoute]. */
@Serializable
data object CollectionGraph

@Serializable
data object CollectionRoute

fun NavGraphBuilder.collectionScreen(
    onCardClick: (cardId: String) -> Unit,
    onBrowseCatalog: () -> Unit,
    onStatisticsClick: () -> Unit,
) {
    composable<CollectionRoute> {
        CollectionScreen(
            onCardClick = onCardClick,
            onBrowseCatalog = onBrowseCatalog,
            onStatisticsClick = onStatisticsClick,
        )
    }
}
