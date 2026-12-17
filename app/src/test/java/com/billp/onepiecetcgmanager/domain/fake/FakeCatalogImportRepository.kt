package com.billp.onepiecetcgmanager.domain.fake

import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.repository.CatalogImportRepository

/** Returns [result] for every language; replace it to change the next import's outcome. */
class FakeCatalogImportRepository(
    var result: (CardLanguage) -> CatalogImportResult = { CatalogImportResult.Failed(it, "Not configured") },
) : CatalogImportRepository {

    override suspend fun importSnapshot(language: CardLanguage): CatalogImportResult = result(language)
}
