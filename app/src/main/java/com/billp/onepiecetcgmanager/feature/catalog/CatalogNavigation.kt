package com.billp.onepiecetcgmanager.feature.catalog

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** The Catalog tab's navigation graph; it starts at [CatalogRoute]. */
@Serializable
data object CatalogGraph

@Serializable
data object CatalogRoute

fun NavGraphBuilder.catalogScreen(onCardClick: (cardId: String) -> Unit) {
    composable<CatalogRoute> {
        CatalogScreen(onCardClick = onCardClick)
    }
}
