package com.billp.onepiecetcgmanager.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.billp.onepiecetcgmanager.app.navigation.AppNavHost
import com.billp.onepiecetcgmanager.app.navigation.TopLevelDestination

/** Root composable: bottom navigation bar around the navigation graph. */
@Composable
fun OnePieceTcgManagerApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val currentDestination = navController.currentBackStackEntryAsState().value?.destination

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                TopLevelDestination.entries.forEach { destination ->
                    val selected = currentDestination.isOn(destination)
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (selected) {
                                navController.returnToStart(destination)
                            } else {
                                navController.navigateToTopLevel(destination)
                            }
                        },
                        icon = {
                            Icon(
                                painter = painterResource(destination.iconRes),
                                // The label already describes the item.
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(destination.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        AppNavHost(
            navController = navController,
            onBrowseCatalog = { navController.navigateToTopLevel(TopLevelDestination.CATALOG) },
            modifier = Modifier.padding(innerPadding),
        )
    }
}

private fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true

/** Tapping the current tab again closes the screens opened in it, back to its first screen. */
private fun NavHostController.returnToStart(destination: TopLevelDestination) {
    popBackStack(destination.startRoute, inclusive = false)
}

/**
 * Switches tabs without growing the back stack: each tab keeps its own
 * state, and Back from any tab returns to the start destination.
 */
private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
