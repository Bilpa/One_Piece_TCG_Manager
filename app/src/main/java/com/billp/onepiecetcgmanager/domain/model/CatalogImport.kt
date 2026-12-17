package com.billp.onepiecetcgmanager.domain.model

/** Outcome of importing one language's catalog snapshot. */
sealed interface CatalogImportResult {
    val language: CardLanguage

    /** The snapshot was newer than the installed catalog and has been imported. */
    data class Imported(
        override val language: CardLanguage,
        val version: CatalogVersion,
        val cardCount: Int,
        /** Cards of this language no longer in the snapshot; they stay as archived cards. */
        val archivedCount: Int,
    ) : CatalogImportResult

    /** The installed catalog is the same as or newer than the snapshot; nothing changed. */
    data class UpToDate(
        override val language: CardLanguage,
        val installed: CatalogVersion,
    ) : CatalogImportResult

    /** The snapshot uses a format version this app cannot read; nothing changed. */
    data class UnsupportedFormat(
        override val language: CardLanguage,
        val formatVersion: String,
    ) : CatalogImportResult

    /** The snapshot could not be read or stored; the installed catalog is unchanged. */
    data class Failed(
        override val language: CardLanguage,
        val reason: String,
    ) : CatalogImportResult
}

/** Progress of the catalog import that runs when the app starts. */
sealed interface CatalogImportStatus {
    data object Idle : CatalogImportStatus
    data object Importing : CatalogImportStatus

    data class Finished(val results: List<CatalogImportResult>) : CatalogImportStatus {
        val hasFailures: Boolean
            get() = results.any {
                it is CatalogImportResult.Failed || it is CatalogImportResult.UnsupportedFormat
            }
    }
}

/** Progress of a check for a newer published catalog. */
sealed interface CatalogUpdateStatus {
    data object Idle : CatalogUpdateStatus
    data object Checking : CatalogUpdateStatus

    data class Finished(
        val results: List<CatalogImportResult>,
        val outcome: CatalogCheckOutcome,
    ) : CatalogUpdateStatus
}

/**
 * Summarizes per-language results: updated if any language was imported, otherwise failed if any
 * language could not be checked or imported, otherwise up to date.
 */
fun List<CatalogImportResult>.checkOutcome(): CatalogCheckOutcome = when {
    any { it is CatalogImportResult.Imported } -> CatalogCheckOutcome.UPDATED
    any { it is CatalogImportResult.Failed || it is CatalogImportResult.UnsupportedFormat } ->
        CatalogCheckOutcome.FAILED
    else -> CatalogCheckOutcome.UP_TO_DATE
}
