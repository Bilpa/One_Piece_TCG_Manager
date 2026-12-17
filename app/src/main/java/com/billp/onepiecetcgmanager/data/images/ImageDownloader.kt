package com.billp.onepiecetcgmanager.data.images

import com.billp.onepiecetcgmanager.core.common.di.IoDispatcher
import com.billp.onepiecetcgmanager.core.network.executeCancellable
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.buffer
import okio.sink
import java.io.File
import java.io.IOException
import javax.inject.Inject

/** Downloads images to files. */
interface ImageDownloader {

    /** Writes the image at [url] to [destination]. Throws [IOException] if the download fails. */
    suspend fun download(url: String, destination: File)
}

class OkHttpImageDownloader @Inject constructor(
    private val client: OkHttpClient,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ImageDownloader {

    override suspend fun download(url: String, destination: File): Unit = withContext(ioDispatcher) {
        val httpUrl = url.toHttpUrlOrNull() ?: throw IOException("Not an HTTP URL: $url")
        // Cancellation, for example when the work is stopped, stops the transfer.
        client.newCall(Request.Builder().url(httpUrl).build()).executeCancellable { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} for $url")
            destination.sink().buffer().use { it.writeAll(response.body.source()) }
        }
    }
}
