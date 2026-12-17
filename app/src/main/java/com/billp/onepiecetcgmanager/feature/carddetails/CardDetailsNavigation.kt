package com.billp.onepiecetcgmanager.feature.carddetails

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/**
 * Card details opened from the Catalog tab. Each tab has its own route type, so details opens
 * inside the tab it was opened from. Both routes name their argument `cardId`, which the
 * details ViewModel reads.
 */
@Serializable
data class CatalogCardDetailsRoute(val cardId: String)

/** Card details opened from the Collection tab. */
@Serializable
data class CollectionCardDetailsRoute(val cardId: String)

fun NavGraphBuilder.catalogCardDetailsScreen(onBack: () -> Unit) {
    composable<CatalogCardDetailsRoute> {
        CardDetailsScreen(onBack = onBack)
    }
}

fun NavGraphBuilder.collectionCardDetailsScreen(onBack: () -> Unit) {
    composable<CollectionCardDetailsRoute> {
        CardDetailsScreen(onBack = onBack)
    }
}
