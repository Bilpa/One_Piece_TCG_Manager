package com.billp.onepiecetcgmanager.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.billp.onepiecetcgmanager.feature.catalog.catalogScreen
import com.billp.onepiecetcgmanager.feature.collection.CollectionRoute
import com.billp.onepiecetcgmanager.feature.collection.collectionScreen
import com.billp.onepiecetcgmanager.feature.settings.settingsScreen

/** The app's navigation graph. Collection is the start destination. */
@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = CollectionRoute,
        modifier = modifier,
    ) {
        collectionScreen()
        catalogScreen()
        settingsScreen()
    }
}
