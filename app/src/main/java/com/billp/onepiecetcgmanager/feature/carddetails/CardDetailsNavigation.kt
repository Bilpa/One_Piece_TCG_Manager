package com.billp.onepiecetcgmanager.feature.carddetails

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/**
 * Card details opened from the Catalog tab. Each tab has its own route type, so details opens
 * inside the tab it was opened from.
 */
@Serializable
data class CatalogCardDetailsRoute(val cardId: String)

/** Card details opened from the Collection tab. */
@Serializable
data class CollectionCardDetailsRoute(val cardId: String)

fun NavGraphBuilder.catalogCardDetailsScreen() {
    composable<CatalogCardDetailsRoute> {
        CardDetailsScreen()
    }
}

fun NavGraphBuilder.collectionCardDetailsScreen() {
    composable<CollectionCardDetailsRoute> {
        CardDetailsScreen()
    }
}
