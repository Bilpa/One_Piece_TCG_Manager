package com.billp.onepiecetcgmanager.data.images

import coil3.disk.DiskCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalImageStorageRepositoryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val diskCache: DiskCache by lazy {
        DiskCache.Builder()
            .directory(temporaryFolder.newFolder("cache").toOkioPath())
            .maxSizeBytes(1024 * 1024)
            .build()
    }
    private val imageStore by lazy { CardImageStore(temporaryFolder.newFolder("saved"), Dispatchers.Unconfined) }
    private val repository by lazy { LocalImageStorageRepository(imageStore, diskCache, Dispatchers.Unconfined) }

    @After
    fun tearDown() {
        diskCache.shutdown()
    }

    private fun cache(key: String, bytes: Int) {
        val editor = checkNotNull(diskCache.openEditor(key))
        diskCache.fileSystem.write(editor.data) { write(ByteArray(bytes)) }
        editor.commit()
    }

    @Test
    fun reportsTheSizeOfSavedAndCachedImages() = runTest {
        imageStore.save("en:OP01-001") { it.writeBytes(ByteArray(300)) }
        imageStore.save("en:OP01-002") { it.writeBytes(ByteArray(200)) }
        cache("https://example.com/law.png", bytes = 1000)

        val usage = repository.usage()

        assertEquals(500, usage.savedBytes)
        assertEquals(1000, usage.cachedBytes)
        assertEquals(1024 * 1024L, usage.cacheLimitBytes)
    }

    @Test
    fun clearingTheCacheKeepsSavedImages() = runTest {
        imageStore.save("en:OP01-001") { it.writeBytes(ByteArray(300)) }
        cache("https://example.com/law.png", bytes = 1000)

        repository.clearCache()

        val usage = repository.usage()
        assertEquals(300, usage.savedBytes)
        assertEquals(0, usage.cachedBytes)
        assertEquals(setOf("en:OP01-001"), imageStore.savedCardIds())
    }
}
