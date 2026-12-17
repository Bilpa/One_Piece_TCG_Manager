package com.billp.onepiecetcgmanager.data.catalog

import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import kotlinx.serialization.json.Json
import java.io.FileNotFoundException
import javax.inject.Inject

/** Reads and parses Punk Records snapshot files from a [CatalogSnapshotSource]. */
class PunkRecordsSnapshotReader @Inject constructor(
    private val source: CatalogSnapshotSource,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun readManifest(language: CardLanguage): PunkRecordsManifestDto =
        json.decodeFromString(source.read(path(language, "manifest.json")))

    /** Packs ordered by pack ID. */
    suspend fun readPacks(language: CardLanguage): List<PunkRecordsPackDto> =
        json.decodeFromString<Map<String, PunkRecordsPackDto>>(source.read(path(language, "packs.json")))
            .values
            .sortedWith(compareBy(PunkRecordsMapper.packIdOrder) { it.id })

    /** The pack's cards, or null when the snapshot has no data file for it. */
    suspend fun readPackCards(language: CardLanguage, packId: String): List<PunkRecordsCardDto>? =
        try {
            json.decodeFromString<List<PunkRecordsCardDto>>(source.read(path(language, "data/$packId.json")))
        } catch (e: FileNotFoundException) {
            null
        }

    private fun path(language: CardLanguage, file: String) = "${PunkRecordsMapper.folder(language)}/$file"
}
