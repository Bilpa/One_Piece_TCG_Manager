package com.billp.onepiecetcgmanager.data.images

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class OkHttpImageDownloaderTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    /** A client that answers every request with [code] and [body] instead of using the network. */
    private fun TestScope.downloader(code: Int = 200, body: String = "image") = OkHttpImageDownloader(
        client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("Status $code")
                    .body(body.toResponseBody())
                    .build()
            }
            .build(),
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )

    private suspend fun assertDownloadFails(downloader: OkHttpImageDownloader, url: String) {
        try {
            downloader.download(url, temporaryFolder.newFile())
            fail("Expected the download of $url to fail")
        } catch (_: IOException) {
        }
    }

    @Test
    fun writesTheResponseToTheFile() = runTest {
        val destination = temporaryFolder.newFile()

        downloader(body = "zoro").download("https://example.com/zoro.png", destination)

        assertEquals("zoro", destination.readText())
    }

    @Test
    fun unsuccessfulResponsesFail() = runTest {
        assertDownloadFails(downloader(code = 404), "https://example.com/missing.png")
    }

    @Test
    fun urlsThatAreNotHttpFail() = runTest {
        assertDownloadFails(downloader(), "not a url")
    }
}
