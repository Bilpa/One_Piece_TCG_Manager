package com.billp.onepiecetcgmanager.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class CancellableCallTest {

    private val server = MockWebServer()
    private val client = OkHttpClient()

    @Before
    fun setUp() {
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun returnsWhatTheBlockReadsFromTheResponse() = runBlocking {
        server.enqueue(MockResponse.Builder().body("catalog").build())
        val call = client.newCall(Request.Builder().url(server.url("/file")).build())

        val body = call.executeCancellable { it.body.string() }

        assertEquals("catalog", body)
    }

    @Test
    fun cancellingTheCoroutineCancelsASlowCall() = runBlocking {
        // One byte per second: reading the whole body would take over a minute.
        server.enqueue(MockResponse.Builder().body("x".repeat(64)).throttleBody(1, 1, TimeUnit.SECONDS).build())
        val call = client.newCall(Request.Builder().url(server.url("/slow")).build())

        val download = async(Dispatchers.IO) { call.executeCancellable { it.body.string() } }
        delay(500)
        withTimeout(5_000) { download.cancelAndJoin() }

        assertTrue(call.isCanceled())
    }
}
