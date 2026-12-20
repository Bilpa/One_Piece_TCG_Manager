import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Properties
import javax.inject.Inject

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "com.billp.onepiecetcgmanager"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.billp.onepiecetcgmanager"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // Whole-app optimization. Restricting it with packageScope moved package-private Kotlin
            // stdlib classes apart from their superclasses, crashing release builds at startup.
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

room {
    // Exported schemas are committed so migrations can be tested against them.
    schemaDirectory("$projectDir/schemas")
}

// The bundled card catalog: Punk Records files at a pinned commit, downloaded at build time and
// packaged as assets under catalog/<language>/. They are not committed to this repository.
val punkRecordsCommit: Provider<String> = providers
    .fileContents(rootProject.layout.projectDirectory.file("catalog-snapshot.properties"))
    .asText
    .map { text ->
        val properties = Properties().apply { load(text.reader()) }
        properties.getProperty("punkRecordsCommit")?.trim()?.takeIf { it.matches(Regex("[0-9a-f]{40}")) }
            ?: throw GradleException("catalog-snapshot.properties must set punkRecordsCommit to a full commit SHA")
    }

val downloadCatalogSnapshot = tasks.register<DownloadCatalogSnapshotTask>("downloadCatalogSnapshot") {
    description = "Downloads the pinned Punk Records catalog snapshot."
    commit = punkRecordsCommit
    languages = listOf("english", "japanese")
    baseUrl = "https://raw.githubusercontent.com/buhbbl/punk-records"
    outputDirectory = layout.buildDirectory.dir("catalogSnapshot/download")
}

androidComponents {
    onVariants { variant ->
        val copySnapshot = tasks.register<CopyCatalogSnapshotTask>(
            "copy${variant.name.replaceFirstChar(Char::uppercase)}CatalogSnapshot",
        ) {
            snapshotDirectory = downloadCatalogSnapshot.flatMap { it.outputDirectory }
        }
        variant.sources.assets?.addGeneratedSourceDirectory(copySnapshot, CopyCatalogSnapshotTask::outputDirectory)
    }
}

/**
 * Downloads `manifest.json`, `packs.json` and every pack's `data/<pack_id>.json` for each language
 * into `<outputDirectory>/catalog/<language>/`. Network failures fail the build; a pack without a
 * data file is skipped with a warning.
 */
@CacheableTask
abstract class DownloadCatalogSnapshotTask : DefaultTask() {
    @get:Input abstract val commit: Property<String>
    @get:Input abstract val languages: ListProperty<String>
    @get:Input abstract val baseUrl: Property<String>
    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun download() {
        val root = outputDirectory.get().asFile
        root.deleteRecursively()
        val client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(30))
            .build()
        for (language in languages.get()) {
            val languageDir = File(root, "catalog/$language")
            fetch(client, "$language/manifest.json", File(languageDir, "manifest.json"))
            val packsFile = File(languageDir, "packs.json")
            fetch(client, "$language/packs.json", packsFile)

            @Suppress("UNCHECKED_CAST")
            val packIds = (groovy.json.JsonSlurper().parse(packsFile) as Map<String, Any?>).keys.sorted()
            var downloaded = 0
            for (packId in packIds) {
                val found = fetch(
                    client,
                    "$language/data/$packId.json",
                    File(languageDir, "data/$packId.json"),
                    optional = true,
                )
                if (found) downloaded++ else logger.warn("Punk Records: no data file for $language pack $packId")
            }
            logger.lifecycle("Punk Records $language: $downloaded of ${packIds.size} packs downloaded")
        }
    }

    /** Returns false only when [optional] and the file does not exist (HTTP 404). */
    private fun fetch(client: HttpClient, path: String, target: File, optional: Boolean = false): Boolean {
        val url = "${baseUrl.get()}/${commit.get()}/$path"
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(60))
            .build()
        var lastError: Exception? = null
        repeat(MAX_ATTEMPTS) { attempt ->
            try {
                val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
                when (response.statusCode()) {
                    200 -> {
                        target.parentFile.mkdirs()
                        target.writeBytes(response.body())
                        return true
                    }
                    404 -> if (optional) return false else throw GradleException("Not found: $url")
                    else -> lastError = IOException("HTTP ${response.statusCode()} for $url")
                }
            } catch (e: IOException) {
                lastError = e
            }
            if (attempt < MAX_ATTEMPTS - 1) Thread.sleep(1000L * (attempt + 1))
        }
        throw GradleException(
            "Could not download the catalog snapshot file $url. The build needs network access to " +
                "raw.githubusercontent.com the first time a snapshot commit is built.",
            lastError,
        )
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
    }
}

/** Copies the downloaded snapshot into a variant's generated assets. */
abstract class CopyCatalogSnapshotTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val snapshotDirectory: DirectoryProperty

    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty

    @get:Inject abstract val fileSystem: FileSystemOperations

    @TaskAction
    fun copy() {
        fileSystem.sync {
            from(snapshotDirectory)
            into(outputDirectory)
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.kotlinx.serialization.bom))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.paging)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.compose)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.mlkit.text.recognition.japanese)
    ksp(libs.androidx.hilt.compiler)
    ksp(libs.androidx.room.compiler)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.androidx.paging.testing)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.androidx.paging.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.turbine)
    androidTestImplementation(libs.androidx.work.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}