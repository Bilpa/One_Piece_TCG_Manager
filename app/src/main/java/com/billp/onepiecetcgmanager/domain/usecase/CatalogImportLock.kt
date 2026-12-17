package com.billp.onepiecetcgmanager.domain.usecase

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lets only one catalog import run at a time, whether it imports the bundled snapshot or a
 * downloaded update, so two imports never compare against the same installed version.
 */
@Singleton
class CatalogImportLock @Inject constructor() {

    private val mutex = Mutex()

    suspend fun <T> withLock(block: suspend () -> T): T = mutex.withLock { block() }
}
