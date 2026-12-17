package com.billp.onepiecetcgmanager.data.catalog

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `<language>/manifest.json`. */
@Serializable
data class PunkRecordsManifestDto(
    /** Unix timestamp in seconds. */
    @SerialName("generated_at") val generatedAt: Long,
    val language: String,
    /** Format version, e.g. `2.0`. */
    val version: String,
)

/** One value of `<language>/packs.json`, an object keyed by pack ID. */
@Serializable
data class PunkRecordsPackDto(
    val id: String,
    @SerialName("raw_title") val rawTitle: String,
    @SerialName("title_parts") val titleParts: PunkRecordsTitlePartsDto? = null,
)

@Serializable
data class PunkRecordsTitlePartsDto(
    val label: String? = null,
    val prefix: String? = null,
    val title: String? = null,
)

/** One card object of `<language>/data/<pack_id>.json`. Fields the app does not use are ignored. */
@Serializable
data class PunkRecordsCardDto(
    val id: String,
    @SerialName("pack_id") val packId: String,
    val name: String,
    val rarity: String? = null,
    val category: String? = null,
    val colors: List<String> = emptyList(),
    val cost: Int? = null,
    val power: Int? = null,
    val counter: Int? = null,
    val effect: String? = null,
    @SerialName("img_full_url") val imageUrl: String? = null,
)
