package com.billp.onepiecetcgmanager.domain.model

/**
 * Card color. Values not known to this app version are kept as [Unknown] so a catalog
 * update never loses data.
 */
sealed interface CardColor {
    /** The value as written by the catalog source, e.g. `"Red"`. */
    val sourceValue: String

    data object Red : CardColor { override val sourceValue = "Red" }
    data object Green : CardColor { override val sourceValue = "Green" }
    data object Blue : CardColor { override val sourceValue = "Blue" }
    data object Purple : CardColor { override val sourceValue = "Purple" }
    data object Black : CardColor { override val sourceValue = "Black" }
    data object Yellow : CardColor { override val sourceValue = "Yellow" }
    data class Unknown(override val sourceValue: String) : CardColor

    companion object {
        fun knownValues(): List<CardColor> = listOf(Red, Green, Blue, Purple, Black, Yellow)

        /** Maps a source value to a known value, ignoring case and surrounding spaces, or [Unknown]. */
        fun fromSource(value: String): CardColor {
            val normalized = value.trim()
            return knownValues().firstOrNull { it.sourceValue.equals(normalized, ignoreCase = true) }
                ?: Unknown(value)
        }
    }
}
