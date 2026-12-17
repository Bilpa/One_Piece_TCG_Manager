package com.billp.onepiecetcgmanager.data.catalog

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

/**
 * Where catalog snapshot files come from: the bundled assets or a downloaded snapshot.
 * Paths follow the Punk Records layout, e.g. `english/packs.json`.
 */
interface CatalogSnapshotSource {

    /**
     * Returns the file's text. Throws [java.io.FileNotFoundException] when it does not exist.
     * May block; call it on an I/O dispatcher.
     */
    suspend fun read(path: String): String
}

/** Reads the snapshot bundled in the app's assets under `catalog/`. */
class AssetCatalogSnapshotSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : CatalogSnapshotSource {

    override suspend fun read(path: String): String =
        context.assets.open("$ASSET_ROOT/$path").bufferedReader().use { it.readText() }

    private companion object {
        const val ASSET_ROOT = "catalog"
    }
}

/** Reads a snapshot from a folder in the Punk Records layout, such as a downloaded one. */
class FileCatalogSnapshotSource(private val root: File) : CatalogSnapshotSource {

    override suspend fun read(path: String): String = root.resolve(path).readText()
}
