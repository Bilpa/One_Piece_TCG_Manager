package com.billp.onepiecetcgmanager.data.catalog

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.FileNotFoundException

class FileCatalogSnapshotSourceTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun readsFilesRelativeToTheRoot() = runTest {
        val root = temporaryFolder.newFolder("snapshot")
        root.resolve("english/data").mkdirs()
        root.resolve("english/data/569101.json").writeText("[]")

        assertEquals("[]", FileCatalogSnapshotSource(root).read("english/data/569101.json"))
    }

    @Test
    fun missingFilesAreReportedAsNotFound() = runTest {
        val source = FileCatalogSnapshotSource(temporaryFolder.newFolder("snapshot"))

        try {
            source.read("english/data/569101.json")
            fail("Expected FileNotFoundException")
        } catch (_: FileNotFoundException) {
        }
    }
}
