package com.billp.onepiecetcgmanager.data.catalog.remote

import com.billp.onepiecetcgmanager.core.common.di.IoDispatcher
import com.billp.onepiecetcgmanager.core.network.executeCancellable
import com.billp.onepiecetcgmanager.data.catalog.FileCatalogSnapshotSource
import com.billp.onepiecetcgmanager.data.catalog.PunkRecordsManifestDto
import com.billp.onepiecetcgmanager.data.catalog.PunkRecordsMapper
import com.billp.onepiecetcgmanager.data.catalog.PunkRecordsSnapshotReader
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okio.buffer
import okio.sink
import java.io.File
import java.io.IOException
import javax.inject.Inject

private val COMMIT_SHA = Regex("[0-9a-f]{40}")

/** Where the published Punk Records catalog is read from. */
data class PunkRecordsRemote(
    /** The repository in the GitHub API, e.g. `https://api.github.com/repos/<owner>/<repo>`. */
    val apiBaseUrl: HttpUrl,
    /** Raw files, followed by `<commit>/<path>`, e.g. `https://raw.githubusercontent.com/<owner>/<repo>`. */
    val rawBaseUrl: HttpUrl,
    /** The branch whose latest commit is the published snapshot. */
    val branch: String,
)

/**
 * Downloads Punk Records snapshot files into a folder in the Punk Records layout. All files are read
 * at one commit, so a snapshot is never mixed from two versions of the repository.
 */
class RemoteCatalogSnapshotDownloader @Inject constructor(
    private val client: OkHttpClient,
    private val remote: PunkRecordsRemote,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    /** The SHA of the latest commit on the published branch. */
    suspend fun latestCommit(): String {
        val url = remote.apiBaseUrl.newBuilder()
            .addPathSegment("commits")
            .addPathSegment(remote.branch)
            .build()
        // Asks GitHub for the bare SHA instead of the whole commit.
        val request = Request.Builder().url(url).header("Accept", "application/vnd.github.sha").build()
        val sha = fetch(request) { it.body.string().trim() }
            ?: throw IOException("Branch ${remote.branch} not found at $url")
        if (!COMMIT_SHA.matches(sha)) throw IOException("Unexpected commit SHA from $url")
        return sha
    }

    /** Downloads [language]'s `manifest.json` at [commit] into [directory] and returns it. */
    suspend fun downloadManifest(commit: String, language: CardLanguage, directory: File): PunkRecordsManifestDto {
        downloadRequired(commit, "${PunkRecordsMapper.folder(language)}/manifest.json", directory)
        return PunkRecordsSnapshotReader(FileCatalogSnapshotSource(directory)).readManifest(language)
    }

    /**
     * Downloads [language]'s `packs.json` and every pack's data file at [commit] into [directory].
     * A pack without a data file is skipped, as the importer skips it.
     */
    suspend fun downloadPacks(commit: String, language: CardLanguage, directory: File) {
        val folder = PunkRecordsMapper.folder(language)
        downloadRequired(commit, "$folder/packs.json", directory)
        val packs = PunkRecordsSnapshotReader(FileCatalogSnapshotSource(directory)).readPacks(language)
        packs.forEach { pack -> download(commit, "$folder/data/${pack.id}.json", directory) }
    }

    private suspend fun downloadRequired(commit: String, path: String, directory: File) {
        if (!download(commit, path, directory)) throw IOException("$path not found at commit $commit")
    }

    /** Saves [path] at [commit] under [directory]. Returns false when the file does not exist. */
    private suspend fun download(commit: String, path: String, directory: File): Boolean {
        val url = remote.rawBaseUrl.newBuilder().addPathSegment(commit).addPathSegments(path).build()
        val destination = directory.resolve(path)
        return fetch(Request.Builder().url(url).build()) { response ->
            destination.parentFile?.mkdirs()
            destination.sink().buffer().use { it.writeAll(response.body.source()) }
        } != null
    }

    /** Returns null for a 404 response and throws [IOException] for any other failure. */
    private suspend fun <T : Any> fetch(request: Request, read: (Response) -> T): T? =
        withContext(ioDispatcher) {
            client.newCall(request).executeCancellable { response ->
                when {
                    response.code == HTTP_NOT_FOUND -> null
                    !response.isSuccessful -> throw IOException("HTTP ${response.code} for ${request.url}")
                    else -> read(response)
                }
            }
        }

    private companion object {
        const val HTTP_NOT_FOUND = 404
    }
}
