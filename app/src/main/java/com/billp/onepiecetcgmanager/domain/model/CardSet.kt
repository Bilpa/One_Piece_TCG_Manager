package com.billp.onepiecetcgmanager.domain.model

/**
 * A set or expansion in one language.
 *
 * @property id Stable set ID: language prefix plus the source pack ID, e.g. `en:569101`.
 * @property code Set code such as `OP-01`, when known.
 */
data class CardSet(
    val id: String,
    val language: CardLanguage,
    val code: String?,
    val name: String,
)
