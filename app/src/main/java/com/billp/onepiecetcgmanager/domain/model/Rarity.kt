package com.billp.onepiecetcgmanager.domain.model

/**
 * Card rarity. Values not known to this app version are kept as [Unknown] so a catalog
 * update never loses data.
 */
sealed interface Rarity {
    /** The value as written by the catalog source, e.g. `"SuperRare"`. */
    val sourceValue: String

    data object Common : Rarity { override val sourceValue = "Common" }
    data object Uncommon : Rarity { override val sourceValue = "Uncommon" }
    data object Rare : Rarity { override val sourceValue = "Rare" }
    data object SuperRare : Rarity { override val sourceValue = "SuperRare" }
    data object SecretRare : Rarity { override val sourceValue = "SecretRare" }
    data object Leader : Rarity { override val sourceValue = "Leader" }
    data object Special : Rarity { override val sourceValue = "Special" }
    data object TreasureRare : Rarity { override val sourceValue = "TreasureRare" }
    data object Promo : Rarity { override val sourceValue = "Promo" }
    data class Unknown(override val sourceValue: String) : Rarity

    companion object {
        fun knownValues(): List<Rarity> = listOf(
            Common, Uncommon, Rare, SuperRare, SecretRare, Leader, Special, TreasureRare, Promo,
        )

        /** Maps a source value to a known value, ignoring case and surrounding spaces, or [Unknown]. */
        fun fromSource(value: String): Rarity {
            val normalized = value.trim()
            return knownValues().firstOrNull { it.sourceValue.equals(normalized, ignoreCase = true) }
                ?: Unknown(value)
        }
    }
}
