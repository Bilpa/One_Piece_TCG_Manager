package com.billp.onepiecetcgmanager.app.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.feature.catalog.CatalogRoute
import com.billp.onepiecetcgmanager.feature.collection.CollectionRoute
import com.billp.onepiecetcgmanager.feature.settings.SettingsRoute

/**
 * Destinations shown in the bottom navigation bar, in display order.
 * Scan is added in V1.x.
 */
enum class TopLevelDestination(
    val route: Any,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    COLLECTION(
        route = CollectionRoute,
        labelRes = R.string.nav_collection,
        iconRes = R.drawable.ic_nav_collection,
    ),
    CATALOG(
        route = CatalogRoute,
        labelRes = R.string.nav_catalog,
        iconRes = R.drawable.ic_nav_catalog,
    ),
    SETTINGS(
        route = SettingsRoute,
        labelRes = R.string.nav_settings,
        iconRes = R.drawable.ic_nav_settings,
    ),
}
