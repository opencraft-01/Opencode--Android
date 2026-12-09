package ai.deepseek.dsh.mobile.data

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/**
 * Reachability probe, equivalent to `fetch(url, { mode: 'no-cors', cache: 'no-store' })` with a
 * 4 s timeout: any HTTP response (even 4xx/5xx) counts as "reachable"; only network-level
 * failures or the timeout count as "unreachable".
 */
class HostProbe {
    private val client = OkHttpClient.Builder()
        .callTimeout(PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun reachable(href: String): Boolean = suspendCancellableCoroutine { cont ->
        val request = try {
            Request.Builder().url(href).header("Cache-Control", "no-store").build()
        } catch (e: IllegalArgumentException) {
            cont.resume(false)
            return@suspendCancellableCoroutine
        }
        val call = client.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resume(false)
            }

            override fun onResponse(call: Call, response: Response) {
                response.close()
                if (cont.isActive) cont.resume(true)
            }
        })
    }

    private companion object {
        const val PROBE_TIMEOUT_MS = 4000L
    }
}
