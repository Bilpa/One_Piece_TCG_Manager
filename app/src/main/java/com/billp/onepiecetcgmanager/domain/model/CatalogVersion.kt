package com.billp.onepiecetcgmanager.domain.model

import java.time.Instant

/**
 * The catalog snapshot installed for a language.
 *
 * @property generatedAt When the source generated the snapshot; used to decide whether another
 * snapshot is newer.
 */
data class CatalogVersion(
    val language: CardLanguage,
    val generatedAt: Instant,
)
