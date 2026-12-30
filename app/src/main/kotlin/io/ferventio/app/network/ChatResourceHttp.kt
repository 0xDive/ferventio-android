package io.ferventio.app.network

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.*
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal class ResourceStatus(val status: Int) : IOException("HTTP $status")

// Shared only by chat resources. No cookies, disk cache, automatic credentials or redirects.
internal object ChatResourceHttp {
    private val http = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    private val images = http.newBuilder().dns(object : Dns {
        override fun lookup(hostname: String): List<InetAddress> =
            Dns.SYSTEM.lookup(hostname).filter { address ->
                !address.isLoopbackAddress && !address.isSiteLocalAddress && !address.isAnyLocalAddress &&
                    !address.isLinkLocalAddress && !address.isMulticastAddress &&
                    !(address.address.size == 16 && (address.address[0].toInt() and 0xfe) == 0xfc) &&
                    !(address.address.size == 4 && address.address[0].toInt() == 100 &&
                        (address.address[1].toInt() and 0xc0) == 0x40)
            }.ifEmpty { throw UnknownHostException() }
    }).build()

    suspend fun text(request: Request): String = fetch(http, request, 2_000_000L).decodeToString()

    suspend fun image(url: String): ByteArray =
        fetch(images, Request.Builder().url(url).build(), 5_000_000L, image = true)

    private suspend fun fetch(client: OkHttpClient, request: Request, limit: Long, image: Boolean = false) =
        suspendCancellableCoroutine<ByteArray> { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) = continuation.resumeWithException(e)

                override fun onResponse(call: Call, response: Response) {
                    val bytes = try {
                        response.use {
                            if (!it.isSuccessful) throw ResourceStatus(it.code)
                            val body = it.body
                            if (image && body.contentType()?.type != "image") throw IOException("Expected image")
                            if (body.contentLength() > limit || body.source().request(limit + 1)) {
                                throw IOException("Response too large")
                            }
                            body.bytes()
                        }
                    } catch (error: IOException) {
                        continuation.resumeWithException(error)
                        return
                    }
                    continuation.resume(bytes)
                }
            })
        }
}
