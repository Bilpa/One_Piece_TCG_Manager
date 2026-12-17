package com.billp.onepiecetcgmanager.app.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.feature.catalog.CatalogGraph
import com.billp.onepiecetcgmanager.feature.catalog.CatalogRoute
import com.billp.onepiecetcgmanager.feature.collection.CollectionGraph
import com.billp.onepiecetcgmanager.feature.collection.CollectionRoute
import com.billp.onepiecetcgmanager.feature.settings.SettingsRoute

/**
 * Destinations shown in the bottom navigation bar, in display order. [route] is the tab's
 * graph when the tab has screens of its own, such as card details; [startRoute] is the tab's
 * first screen.
 * Scan is added in V1.x.
 */
enum class TopLevelDestination(
    val route: Any,
    val startRoute: Any,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    COLLECTION(
        route = CollectionGraph,
        startRoute = CollectionRoute,
        labelRes = R.string.nav_collection,
        iconRes = R.drawable.ic_nav_collection,
    ),
    CATALOG(
        route = CatalogGraph,
        startRoute = CatalogRoute,
        labelRes = R.string.nav_catalog,
        iconRes = R.drawable.ic_nav_catalog,
    ),
    SETTINGS(
        route = SettingsRoute,
        startRoute = SettingsRoute,
        labelRes = R.string.nav_settings,
        iconRes = R.drawable.ic_nav_settings,
    ),
}
