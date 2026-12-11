package com.bearbones.kumalift.core.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.bearbones.kumalift.core.timer.AndroidAppProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

actual object PlatformAiHttpTransport : AiHttpTransport {
    private val jsonMediaType = "application/json; charset=UTF-8".toMediaType()

    private val ipv4FirstDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val all = Dns.SYSTEM.lookup(hostname)
            val ipv4 = all.filterIsInstance<Inet4Address>()
            val other = all.filter { it !is Inet4Address }
            return ipv4 + other
        }
    }

        val publicOnlyDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val addrs = ipv4FirstDns.lookup(hostname)
                if (addrs.isEmpty() || addrs.any { !isPublicInternetAddress(it) }) {
                    throw IOException("Blocked non-public address resolution for $hostname")
                }
                return addrs
            }
        }

        private fun isPublicInternetAddress(addr: InetAddress): Boolean {
            if (addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress ||
                addr.isAnyLocalAddress || addr.isMulticastAddress || addr.isMCGlobal
            ) {
                return false
            }
            val raw = addr.address
            if (raw.size == 4) {
                val a = raw[0].toInt() and 0xFF
                val b = raw[1].toInt() and 0xFF
                if (a == 0 || (a == 100 && b in 64..127)) return false
            } else if (raw.size == 16) {
                val first = raw[0].toInt() and 0xFF
                if ((first and 0xFE) == 0xFC) return false // ULA fc00::/7
            }
            return true
        }

        private val baseClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ipv4FirstDns)
            .connectTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    @Suppress("DEPRECATION")
    override fun isNetworkOnline(): Boolean {
        val context = AndroidAppProvider.appContext ?: return true
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } else {
            cm.activeNetworkInfo?.isConnected == true
        }
    }

    override suspend fun get(
        url: String,
        headers: Map<String, String>,
        timeoutMs: Int
    ): AiHttpResponse = executeRequest(
        url = url,
        headers = headers,
        body = null,
        timeoutMs = timeoutMs,
        maxResponseBytes = null,
        enforcePublicHost = false
    )

    override suspend fun getBounded(
        url: String,
        headers: Map<String, String>,
        timeoutMs: Int,
        maxResponseBytes: Int
    ): AiHttpResponse {
        val urlError = AiWebUrlValidator.validateExternalWebUrl(url)
        if (urlError != null) {
            throw IOException(urlError)
        }
        return executeRequest(
            url = url,
            headers = headers,
            body = null,
            timeoutMs = timeoutMs,
            maxResponseBytes = maxResponseBytes,
            enforcePublicHost = true
        )
    }

    override suspend fun postJson(
        url: String,
        headers: Map<String, String>,
        body: String,
        timeoutMs: Int
    ): AiHttpResponse = executeRequest(
        url = url,
        headers = headers,
        body = body,
        timeoutMs = timeoutMs,
        maxResponseBytes = null,
        enforcePublicHost = false
    )

    private fun readBoundedBody(response: Response, maxBytes: Int?): String {
        val body = response.body ?: return ""
        if (maxBytes == null) return body.string()
        val limit = maxBytes.coerceAtLeast(1024)
        body.byteStream().use { stream ->
            val buffer = ByteArray(8192)
            val out = java.io.ByteArrayOutputStream()
            var total = 0
            while (total < limit) {
                val toRead = minOf(buffer.size, limit - total)
                val read = stream.read(buffer, 0, toRead)
                if (read <= 0) break
                out.write(buffer, 0, read)
                total += read
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }

    private suspend fun executeRequest(
        url: String,
        headers: Map<String, String>,
        body: String?,
        timeoutMs: Int,
        maxResponseBytes: Int?,
        enforcePublicHost: Boolean
    ): AiHttpResponse = suspendCancellableCoroutine { cont ->
        val reqBuilder = Request.Builder().url(url)
        headers.forEach { (key, value) -> reqBuilder.addHeader(key, value) }
        if (body != null) {
            reqBuilder.post(body.toRequestBody(jsonMediaType))
        } else {
            reqBuilder.get()
        }

        val clientBuilder = baseClient.newBuilder()
            .readTimeout(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .callTimeout((timeoutMs + 25_000).toLong(), TimeUnit.MILLISECONDS)
        if (enforcePublicHost) {
            clientBuilder
                .dns(publicOnlyDns)
                .followRedirects(false)
                .followSslRedirects(false)
        }
        val client = clientBuilder.build()

        val call = client.newCall(reqBuilder.build())
        cont.invokeOnCancellation { call.cancel() }

        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    response.use { res ->
                        val responseText = readBoundedBody(res, maxResponseBytes)
                        if (cont.isActive) {
                            cont.resume(AiHttpResponse(statusCode = res.code, body = responseText))
                        }
                    }
                } catch (t: Throwable) {
                    if (cont.isActive) cont.resumeWithException(t)
                }
            }
        })
    }
}
