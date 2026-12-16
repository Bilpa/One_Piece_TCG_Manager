package com.billp.onepiecetcgmanager.domain.model

/**
 * Card category. Values not known to this app version are kept as [Unknown] so a catalog
 * update never loses data.
 */
sealed interface CardType {
    /** The value as written by the catalog source, e.g. `"Character"`. */
    val sourceValue: String

    data object Leader : CardType { override val sourceValue = "Leader" }
    data object Character : CardType { override val sourceValue = "Character" }
    data object Event : CardType { override val sourceValue = "Event" }
    data object Stage : CardType { override val sourceValue = "Stage" }
    data class Unknown(override val sourceValue: String) : CardType

    companion object {
        fun knownValues(): List<CardType> = listOf(Leader, Character, Event, Stage)

        /** Maps a source value to a known value, ignoring case and surrounding spaces, or [Unknown]. */
        fun fromSource(value: String): CardType {
            val normalized = value.trim()
            return knownValues().firstOrNull { it.sourceValue.equals(normalized, ignoreCase = true) }
                ?: Unknown(value)
        }
    }
}
