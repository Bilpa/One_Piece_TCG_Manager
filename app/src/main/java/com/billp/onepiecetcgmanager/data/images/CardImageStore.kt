package com.billp.onepiecetcgmanager.data.images

import com.billp.onepiecetcgmanager.domain.model.Card
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Suffix of downloads in progress; such files are never reported as saved images. */
private const val PARTIAL_SUFFIX = ".part"

private const val FILE_NAME_ENCODING = "UTF-8"

/**
 * Card images saved in app-private storage, one file per card, kept until the card leaves the
 * collection. Unlike the image cache, the system never clears them.
 *
 * Which cards have a saved image is kept in memory, so [savedFile] needs no disk access.
 */
class CardImageStore(
    private val directory: File,
    private val ioDispatcher: CoroutineDispatcher,
) {

    private val loadMutex = Mutex()

    /** Null until the folder has been read. */
    private val savedIds = MutableStateFlow<Set<String>?>(null)

    /** The saved image of [cardId], or null if there is none or the folder has not been read yet. */
    fun savedFile(cardId: String): File? =
        if (savedIds.value?.contains(cardId) == true) fileFor(cardId) else null

    /** What to load for [card]'s artwork: its saved image if there is one, otherwise its URL. */
    fun imageModel(card: Card): Any? = savedFile(card.id) ?: card.imageUrl

    /** The IDs of the cards with a saved image. Reads the folder on first use. */
    suspend fun savedCardIds(): Set<String> = savedIds.value ?: loadMutex.withLock {
        savedIds.value ?: withContext(ioDispatcher) { readFolder() }.also { savedIds.value = it }
    }

    /** The space the saved images take up, in bytes. */
    suspend fun sizeBytes(): Long = withContext(ioDispatcher) {
        directory.listFiles().orEmpty()
            .filter { it.isFile && !it.name.endsWith(PARTIAL_SUFFIX) }
            .sumOf { it.length() }
    }

    /**
     * Saves the image of [cardId]. [write] fills a temporary file, which replaces any saved image only
     * after [write] returns, so a failed or cancelled download never leaves a partial image behind.
     */
    suspend fun save(cardId: String, write: suspend (File) -> Unit) {
        savedCardIds()
        val partial = withContext(ioDispatcher) {
            directory.mkdirs()
            File.createTempFile("download", PARTIAL_SUFFIX, directory)
        }
        try {
            write(partial)
            withContext(ioDispatcher) {
                Files.move(
                    partial.toPath(),
                    fileFor(cardId).toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            }
            savedIds.update { it.orEmpty() + cardId }
        } finally {
            withContext(NonCancellable + ioDispatcher) { partial.delete() }
        }
    }

    /** Deletes the saved image of [cardId], if any. */
    suspend fun delete(cardId: String) {
        savedCardIds()
        // Forgotten first, so the image is never looked up while its file is going away.
        savedIds.update { it.orEmpty() - cardId }
        withContext(ioDispatcher) { fileFor(cardId).delete() }
    }

    private fun readFolder(): Set<String> {
        val files = directory.listFiles().orEmpty()
        // Leftovers of downloads interrupted by the process being stopped.
        files.filter { it.name.endsWith(PARTIAL_SUFFIX) }.forEach { it.delete() }
        return files
            .filter { it.isFile && !it.name.endsWith(PARTIAL_SUFFIX) }
            .mapNotNull { runCatching { URLDecoder.decode(it.name, FILE_NAME_ENCODING) }.getOrNull() }
            .toSet()
    }

    /** Card IDs contain characters such as ':' that are encoded to give a safe file name. */
    private fun fileFor(cardId: String): File =
        directory.resolve(URLEncoder.encode(cardId, FILE_NAME_ENCODING))
}
