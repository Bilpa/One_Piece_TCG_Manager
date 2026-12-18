package com.billp.onepiecetcgmanager.domain.model

import java.time.Instant

/** Which color theme the app uses. */
enum class ThemeMode {
    /** Follows the system's dark theme setting. */
    SYSTEM,
    DARK,
    LIGHT,
}

/** How a screen lays out its cards. */
enum class CardDisplayMode {
    /** Card images in a grid. */
    GRID,

    /** One row per card with its image and main details. */
    LIST,
}

/** The outcome of a catalog update check, summarized over all languages. */
enum class CatalogCheckOutcome {
    /** At least one language was updated. */
    UPDATED,

    /** Every language was already up to date. */
    UP_TO_DATE,

    /** Nothing was updated and at least one language could not be checked or updated. */
    FAILED,
}

/** A finished catalog update check. */
data class CatalogCheck(
    val checkedAt: Instant,
    val outcome: CatalogCheckOutcome,
)

/** Settings chosen by the user and what the app remembers between launches. */
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    /** The latest catalog update check, manual or in the background; null if none has run. */
    val lastCatalogCheck: CatalogCheck? = null,
    /** When a check last updated the catalog; null if no check has updated it yet. */
    val lastCatalogUpdateAt: Instant? = null,
    val catalogDisplayMode: CardDisplayMode = CardDisplayMode.GRID,
    val collectionDisplayMode: CardDisplayMode = CardDisplayMode.GRID,
)
