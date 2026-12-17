package com.billp.onepiecetcgmanager.data.catalog

import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.Rarity
import java.time.Instant

/** Maps Punk Records data to domain models and applies the import rules. */
object PunkRecordsMapper {

    /** The only format major version this app can read. */
    const val SUPPORTED_FORMAT_MAJOR = 2

    /** Orders numeric pack IDs numerically, falling back to text order. */
    val packIdOrder: Comparator<String> =
        compareBy<String>({ it.toLongOrNull() == null }, { it.toLongOrNull() }, { it })

    private val variantSuffix = Regex("_[A-Za-z]+\\d+$")

    /** The set code in a pack title's last `[...]` or `【...】`, e.g. `OP-01` or `OP14-EB04`. */
    private val setCodeInTitle = Regex("[\\[【]([^\\]】]+)[\\]】]\\s*$")

    fun folder(language: CardLanguage): String = when (language) {
        CardLanguage.ENGLISH -> "english"
        CardLanguage.JAPANESE -> "japanese"
    }

    private fun idPrefix(language: CardLanguage): String = when (language) {
        CardLanguage.ENGLISH -> "en"
        CardLanguage.JAPANESE -> "jp"
    }

    fun isSupportedFormat(formatVersion: String): Boolean =
        formatVersion.trim().substringBefore('.').toIntOrNull() == SUPPORTED_FORMAT_MAJOR

    fun cardId(language: CardLanguage, sourceId: String): String = "${idPrefix(language)}:$sourceId"

    fun setId(language: CardLanguage, packId: String): String = "${idPrefix(language)}:$packId"

    /** The official card number: the source ID without an alternate-art or reprint suffix. */
    fun cardNumber(sourceId: String): String = sourceId.replace(variantSuffix, "")

    fun setCode(rawTitle: String): String? =
        setCodeInTitle.find(rawTitle.trim())?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * The set name: the parsed title when the source provides one (English), otherwise the raw
     * title without its set code (Japanese).
     */
    fun setName(pack: PunkRecordsPackDto): String {
        val parsedTitle = pack.titleParts?.title?.trim()
        if (pack.titleParts?.label != null && !parsedTitle.isNullOrEmpty()) return parsedTitle
        return pack.rawTitle.trim().replace(setCodeInTitle, "").trim().ifEmpty { pack.rawTitle.trim() }
    }

    fun toVersion(language: CardLanguage, manifest: PunkRecordsManifestDto): CatalogVersion =
        CatalogVersion(language, Instant.ofEpochSecond(manifest.generatedAt))

    fun toCardSet(language: CardLanguage, pack: PunkRecordsPackDto): CardSet = CardSet(
        id = setId(language, pack.id),
        language = language,
        code = setCode(pack.rawTitle),
        name = setName(pack),
    )

    fun toCard(language: CardLanguage, card: PunkRecordsCardDto): Card = Card(
        id = cardId(language, card.id),
        cardNumber = cardNumber(card.id),
        language = language,
        name = card.name,
        setId = setId(language, card.packId),
        rarity = card.rarity?.takeIf { it.isNotBlank() }?.let(Rarity::fromSource),
        cardType = card.category?.takeIf { it.isNotBlank() }?.let(CardType::fromSource),
        colors = card.colors.filter { it.isNotBlank() }.map(CardColor::fromSource),
        cost = card.cost,
        power = card.power,
        counter = card.counter,
        effectText = card.effect?.takeIf { it.isNotBlank() },
        imageUrl = card.imageUrl?.takeIf { it.isNotBlank() },
        isArchived = false,
    )

    /**
     * Combines the cards of every pack. A card ID that appears in more than one pack is kept from
     * the pack with the lowest ID; the other copies are reported as [DuplicateCard]s.
     */
    fun mergePacks(cardsByPack: Map<String, List<PunkRecordsCardDto>>): MergedCards {
        val kept = LinkedHashMap<String, Pair<String, PunkRecordsCardDto>>()
        val duplicates = mutableListOf<DuplicateCard>()
        for (packId in cardsByPack.keys.sortedWith(packIdOrder)) {
            for (card in cardsByPack.getValue(packId)) {
                val existing = kept[card.id]
                if (existing == null) {
                    kept[card.id] = packId to card
                } else {
                    duplicates += DuplicateCard(card.id, keptFromPack = existing.first, droppedFromPack = packId)
                }
            }
        }
        return MergedCards(kept.values.map { it.second }, duplicates)
    }
}

data class MergedCards(
    val cards: List<PunkRecordsCardDto>,
    val duplicates: List<DuplicateCard>,
)

data class DuplicateCard(
    val sourceId: String,
    val keptFromPack: String,
    val droppedFromPack: String,
)
