package com.billp.onepiecetcgmanager.domain.repository

import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult

/** Updates the local catalog from the latest published snapshot. Never changes collection entries. */
interface CatalogUpdateRepository {

    /**
     * Downloads and imports each language whose published snapshot is newer than the installed
     * catalog, returning one result per language. Network and import errors are reported as
     * [CatalogImportResult.Failed] for the languages they affect; the others still update.
     */
    suspend fun updateFromRemote(): List<CatalogImportResult>
}
