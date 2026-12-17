package com.billp.onepiecetcgmanager.domain.repository

import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult

/** Imports catalog snapshots into the local catalog. Never changes collection entries. */
interface CatalogImportRepository {

    /**
     * Imports the available snapshot for [language] if it is newer than the installed catalog.
     * The import is atomic: on failure the installed catalog is unchanged. Throws on read or
     * storage errors.
     */
    suspend fun importSnapshot(language: CardLanguage): CatalogImportResult
}
