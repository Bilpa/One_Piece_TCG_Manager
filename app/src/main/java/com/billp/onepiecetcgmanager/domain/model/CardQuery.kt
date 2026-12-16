package com.billp.onepiecetcgmanager.domain.model

/**
 * Filter for catalog searches. A null filter matches everything.
 *
 * @property text Matched against card name and card number, case-insensitively. Blank matches all.
 */
data class CardQuery(
    val text: String = "",
    val language: CardLanguage? = null,
    val setId: String? = null,
    val includeArchived: Boolean = false,
)
