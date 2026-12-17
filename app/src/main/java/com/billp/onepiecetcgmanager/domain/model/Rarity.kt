package com.billp.onepiecetcgmanager.domain.model

/**
 * Card rarity. Values not known to this app version are kept as [Unknown] so a catalog
 * update never loses data.
 */
sealed interface Rarity {
    /** The value as written by the catalog source, e.g. `"SuperRare"`. */
    val sourceValue: String

    /**
     * Position when sorting by rarity: the booster rarities from Common to Treasure Rare, then
     * the rarities outside that ladder (Leader, Promo), then unknown values.
     */
    val sortRank: Int
        get() = when (this) {
            Common -> 0
            Uncommon -> 1
            Rare -> 2
            SuperRare -> 3
            SecretRare -> 4
            Special -> 5
            TreasureRare -> 6
            Leader -> 7
            Promo -> 8
            is Unknown -> UNKNOWN_SORT_RANK
        }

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
        /** [sortRank] of every [Unknown] rarity, after all known ones. */
        const val UNKNOWN_SORT_RANK = 9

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
