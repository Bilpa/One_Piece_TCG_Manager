package com.billp.onepiecetcgmanager.core.network

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.Response
import java.io.IOException

/**
 * Executes this call on the calling thread, which must allow blocking, and passes the response to
 * [block], closing it afterwards. Cancelling the calling coroutine cancels the call, so a request
 * or body read that is still in progress stops instead of running to the end, and this function
 * throws [kotlinx.coroutines.CancellationException] rather than the resulting I/O error.
 */
suspend fun <T> Call.executeCancellable(block: (Response) -> T): T = coroutineScope {
    val call = this@executeCancellable
    // Runs on another thread, because the calling thread is blocked in the call when it is cancelled.
    val canceller = launch(Dispatchers.Default, start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            call.cancel()
        }
    }
    try {
        call.execute().use(block)
    } catch (e: IOException) {
        ensureActive()
        throw e
    } finally {
        canceller.cancel()
    }
}
