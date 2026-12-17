package com.billp.onepiecetcgmanager.data.catalog.remote

import com.billp.onepiecetcgmanager.data.catalog.CatalogSnapshotSource
import com.billp.onepiecetcgmanager.data.catalog.PunkRecordsMapper
import com.billp.onepiecetcgmanager.data.catalog.PunkRecordsSnapshotReader
import com.billp.onepiecetcgmanager.data.catalog.SnapshotImporter
import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

private const val COMMIT = "0123456789abcdef0123456789abcdef01234567"

/** Serves a Punk Records repository: the commit lookup and the raw files at [COMMIT]. */
private class PunkRecordsServer : Dispatcher() {
    /** Snapshot files by path, e.g. `english/manifest.json`. */
    val files: MutableMap<String, String> = ConcurrentHashMap()
    val failingPaths: MutableSet<String> = ConcurrentHashMap.newKeySet()
    var commitLookupFails = false
    val requests = CopyOnWriteArrayList<RecordedRequest>()

    /** Paths of the raw files requested, without the commit. */
    val requestedFiles: List<String>
        get() = requests.map { it.url.encodedPath }.filter { it.startsWith("/raw/") }
            .map { it.removePrefix("/raw/$COMMIT/") }

    fun setSnapshot(
        folder: String,
        generatedAt: Long,
        packs: Map<String, List<String>>,
        version: String = "2.0",
        packsWithoutData: Set<String> = emptySet(),
    ) {
        files["$folder/manifest.json"] =
            """{"generated_at":$generatedAt,"language":"$folder","version":"$version"}"""
        files["$folder/packs.json"] = packs.keys.joinToString(",", "{", "}") { id ->
            """"$id":{"id":"$id","raw_title":"Pack $id [OP-$id]"}"""
        }
        packs.filterKeys { it !in packsWithoutData }.forEach { (packId, cardIds) ->
            files["$folder/data/$packId.json"] = cardIds.joinToString(",", "[", "]") { cardId ->
                """{"id":"$cardId","pack_id":"$packId","name":"Card $cardId"}"""
            }
        }
    }

    override fun dispatch(request: RecordedRequest): MockResponse {
        requests += request
        val path = request.url.encodedPath
        return when {
            path == "/repos/owner/repo/commits/main" ->
                if (commitLookupFails) response(500) else response(200, COMMIT)
            path.startsWith("/raw/$COMMIT/") -> {
                val file = path.removePrefix("/raw/$COMMIT/")
                when (file) {
                    in failingPaths -> response(500)
                    in files -> response(200, files.getValue(file))
                    else -> response(404)
                }
            }
            else -> response(404)
        }
    }

    private fun response(code: Int, body: String = "") = MockResponse.Builder().code(code).body(body).build()
}

/** Records what it was asked to import, reading the staged files as the real importer would. */
private class RecordingImporter : SnapshotImporter {
    val imported = mutableMapOf<CardLanguage, List<String>>()

    override suspend fun importSnapshot(language: CardLanguage, source: CatalogSnapshotSource): CatalogImportResult {
        val reader = PunkRecordsSnapshotReader(source)
        val manifest = reader.readManifest(language)
        imported[language] = reader.readPacks(language).flatMap { pack ->
            reader.readPackCards(language, pack.id).orEmpty().map { it.id }
        }
        return CatalogImportResult.Imported(
            language,
            PunkRecordsMapper.toVersion(language, manifest),
            cardCount = imported.getValue(language).size,
            archivedCount = 0,
        )
    }
}

class RemoteCatalogUpdaterTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val server = PunkRecordsServer()
    private val mockWebServer = MockWebServer().apply { dispatcher = server }
    private val importer = RecordingImporter()
    private lateinit var staging: File

    @Before
    fun setUp() {
        mockWebServer.start()
        staging = temporaryFolder.root.resolve("catalog-update")
    }

    @After
    fun tearDown() {
        mockWebServer.close()
    }

    private fun installed(language: CardLanguage, generatedAt: Long) =
        CatalogVersion(language, Instant.ofEpochSecond(generatedAt))

    private fun updater(vararg installedVersions: CatalogVersion) = RemoteCatalogUpdater(
        downloader = RemoteCatalogSnapshotDownloader(
            client = OkHttpClient(),
            remote = PunkRecordsRemote(
                apiBaseUrl = mockWebServer.url("/repos/owner/repo"),
                rawBaseUrl = mockWebServer.url("/raw"),
                branch = "main",
            ),
            ioDispatcher = Dispatchers.IO,
        ),
        importer = importer,
        catalogRepository = FakeCardCatalogRepository(versions = installedVersions.associateBy { it.language }),
        staging = CatalogUpdateStaging(staging),
        ioDispatcher = Dispatchers.IO,
    )

    @Test
    fun theLatestCommitIsLookedUpAsABareSha() = runTest {
        server.setSnapshot("english", 1000, mapOf("01" to listOf("OP01-001")))
        server.setSnapshot("japanese", 1000, mapOf("01" to listOf("OP01-001")))

        updater(installed(CardLanguage.ENGLISH, 1000), installed(CardLanguage.JAPANESE, 1000)).updateFromRemote()

        val lookup = server.requests.first()
        assertEquals("/repos/owner/repo/commits/main", lookup.url.encodedPath)
        assertEquals("application/vnd.github.sha", lookup.headers["Accept"])
    }

    @Test
    fun upToDateLanguagesOnlyDownloadTheirManifest() = runTest {
        server.setSnapshot("english", 1000, mapOf("01" to listOf("OP01-001")))
        server.setSnapshot("japanese", 900, mapOf("01" to listOf("OP01-001")))
        val english = installed(CardLanguage.ENGLISH, 1000)
        val japanese = installed(CardLanguage.JAPANESE, 1000)

        val results = updater(english, japanese).updateFromRemote()

        assertEquals(
            listOf(
                CatalogImportResult.UpToDate(CardLanguage.ENGLISH, english),
                CatalogImportResult.UpToDate(CardLanguage.JAPANESE, japanese),
            ),
            results,
        )
        assertEquals(listOf("english/manifest.json", "japanese/manifest.json"), server.requestedFiles)
        assertTrue(importer.imported.isEmpty())
    }

    @Test
    fun aNewerLanguageIsDownloadedAtTheCommitAndImported() = runTest {
        server.setSnapshot(
            "english",
            2000,
            mapOf("01" to listOf("OP01-001", "OP01-002"), "02" to listOf("OP02-001")),
            packsWithoutData = setOf("02"),
        )
        server.setSnapshot("japanese", 1000, mapOf("01" to listOf("OP01-001")))

        val results = updater(installed(CardLanguage.ENGLISH, 1000), installed(CardLanguage.JAPANESE, 1000))
            .updateFromRemote()

        assertEquals(
            CatalogImportResult.Imported(CardLanguage.ENGLISH, installed(CardLanguage.ENGLISH, 2000), 2, 0),
            results[0],
        )
        assertTrue(results[1] is CatalogImportResult.UpToDate)
        assertEquals(mapOf(CardLanguage.ENGLISH to listOf("OP01-001", "OP01-002")), importer.imported)
        assertEquals(
            listOf(
                "english/manifest.json",
                "english/packs.json",
                "english/data/01.json",
                "english/data/02.json",
                "japanese/manifest.json",
            ),
            server.requestedFiles,
        )
    }

    @Test
    fun aLanguageWithoutAnInstalledCatalogIsImported() = runTest {
        server.setSnapshot("english", 1000, mapOf("01" to listOf("OP01-001")))
        server.setSnapshot("japanese", 1000, mapOf("01" to listOf("OP01-001")))

        val results = updater().updateFromRemote()

        assertTrue(results.all { it is CatalogImportResult.Imported })
    }

    @Test
    fun aFailedDownloadLeavesThatLanguageUnchangedAndOthersStillUpdate() = runTest {
        server.setSnapshot("english", 2000, mapOf("01" to listOf("OP01-001"), "02" to listOf("OP02-001")))
        server.setSnapshot("japanese", 2000, mapOf("01" to listOf("OP01-001")))
        server.failingPaths += "english/data/02.json"

        val results = updater(installed(CardLanguage.ENGLISH, 1000), installed(CardLanguage.JAPANESE, 1000))
            .updateFromRemote()

        assertTrue(results[0] is CatalogImportResult.Failed)
        assertTrue(results[1] is CatalogImportResult.Imported)
        assertEquals(setOf(CardLanguage.JAPANESE), importer.imported.keys)
    }

    @Test
    fun aFailedCommitLookupFailsEveryLanguageWithoutDownloading() = runTest {
        server.commitLookupFails = true

        val results = updater().updateFromRemote()

        assertEquals(CardLanguage.entries, results.map { it.language })
        assertTrue(results.all { it is CatalogImportResult.Failed })
        assertTrue(server.requestedFiles.isEmpty())
    }

    @Test
    fun anUnsupportedFormatIsNotDownloaded() = runTest {
        server.setSnapshot("english", 2000, mapOf("01" to listOf("OP01-001")), version = "3.0")
        server.setSnapshot("japanese", 1000, mapOf("01" to listOf("OP01-001")))

        val results = updater(installed(CardLanguage.ENGLISH, 1000), installed(CardLanguage.JAPANESE, 1000))
            .updateFromRemote()

        assertEquals(CatalogImportResult.UnsupportedFormat(CardLanguage.ENGLISH, "3.0"), results[0])
        assertFalse("english/packs.json" in server.requestedFiles)
    }

    @Test
    fun theStagingFolderIsRemovedAfterwards() = runTest {
        staging.resolve("old-commit/english").mkdirs()
        server.setSnapshot("english", 2000, mapOf("01" to listOf("OP01-001")))
        server.setSnapshot("japanese", 2000, mapOf("01" to listOf("OP01-001")))

        updater(installed(CardLanguage.ENGLISH, 1000), installed(CardLanguage.JAPANESE, 1000)).updateFromRemote()

        assertFalse(staging.exists())
    }
}
