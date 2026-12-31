package com.billp.onepiecetcgmanager.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.navigation
import com.billp.onepiecetcgmanager.feature.carddetails.CatalogCardDetailsRoute
import com.billp.onepiecetcgmanager.feature.carddetails.CollectionCardDetailsRoute
import com.billp.onepiecetcgmanager.feature.carddetails.catalogCardDetailsScreen
import com.billp.onepiecetcgmanager.feature.carddetails.collectionCardDetailsScreen
import com.billp.onepiecetcgmanager.feature.catalog.CatalogGraph
import com.billp.onepiecetcgmanager.feature.catalog.CatalogRoute
import com.billp.onepiecetcgmanager.feature.catalog.catalogScreen
import com.billp.onepiecetcgmanager.feature.collection.CollectionGraph
import com.billp.onepiecetcgmanager.feature.collection.CollectionRoute
import com.billp.onepiecetcgmanager.feature.collection.collectionScreen
import com.billp.onepiecetcgmanager.feature.statistics.StatisticsRoute
import com.billp.onepiecetcgmanager.feature.statistics.statisticsScreen
import com.billp.onepiecetcgmanager.feature.scanner.ScanGraph
import com.billp.onepiecetcgmanager.feature.scanner.ScannerRoute
import com.billp.onepiecetcgmanager.feature.scanner.scannerScreen
import com.billp.onepiecetcgmanager.feature.settings.settingsScreen

/**
 * The app's navigation graph. Collection, Scan and Catalog each have a nested graph, so screens
 * opened from a tab, such as card details, stay in that tab. Collection is the start destination.
 */
@Composable
fun AppNavHost(
    navController: NavHostController,
    onBrowseCatalog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = CollectionGraph,
        modifier = modifier,
    ) {
        navigation<CollectionGraph>(startDestination = CollectionRoute) {
            collectionScreen(
                onCardClick = { cardId -> navController.navigate(CollectionCardDetailsRoute(cardId)) },
                onBrowseCatalog = onBrowseCatalog,
                onStatisticsClick = { navController.navigate(StatisticsRoute) },
            )
            collectionCardDetailsScreen(onBack = navController::navigateUp)
            statisticsScreen(onBack = navController::navigateUp)
        }
        navigation<ScanGraph>(startDestination = ScannerRoute) {
            scannerScreen()
        }
        navigation<CatalogGraph>(startDestination = CatalogRoute) {
            catalogScreen(onCardClick = { cardId -> navController.navigate(CatalogCardDetailsRoute(cardId)) })
            catalogCardDetailsScreen(onBack = navController::navigateUp)
        }
        settingsScreen()
    }
}
