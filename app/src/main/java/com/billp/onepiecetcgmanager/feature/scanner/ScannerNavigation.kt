package com.billp.onepiecetcgmanager.feature.scanner

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** The Scan tab's navigation graph; it starts at [ScannerRoute]. */
@Serializable
data object ScanGraph

@Serializable
data object ScannerRoute

fun NavGraphBuilder.scannerScreen() {
    composable<ScannerRoute> {
        ScannerScreen()
    }
}
