package com.billp.onepiecetcgmanager.feature.collection

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object CollectionRoute

fun NavGraphBuilder.collectionScreen() {
    composable<CollectionRoute> {
        CollectionScreen()
    }
}
