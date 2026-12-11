package com.bearbones.kumalift.core.ai

data class AiHttpResponse(
    val statusCode: Int,
    val body: String
)

object AiWebUrlValidator {
    const val MAX_WEB_FETCH_BYTES = 512 * 1024

    fun validateExternalWebUrl(rawUrl: String): String? {
        val url = rawUrl.trim()
        if (!url.startsWith("https://", ignoreCase = true)) {
            return "Only public https:// URLs are supported"
        }
        val withoutScheme = url.substring("https://".length)
        val authority = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        if (authority.isBlank() || authority.contains('@')) {
            return "Invalid URL authority"
        }
        if (authority.startsWith("[") || authority.indexOf(':') != authority.lastIndexOf(':')) {
            return "IPv6 literal addresses are not supported"
        }
        val host = authority.substringBefore(':').lowercase()
        val portStr = if (':' in authority) authority.substringAfter(':') else null
        if (portStr != null) {
            val port = portStr.toIntOrNull()
            if (port == null || port !in 1..65535) return "Invalid port"
        }
        if (host.isBlank() || !host.contains('.') ||
            host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".internal")
        ) {
            return "Local or internal hosts are blocked"
        }
        if (isPrivateOrReservedIpv4(host)) {
            return "Private or link-local IP addresses are blocked"
        }
        return null
    }

    private fun isPrivateOrReservedIpv4(host: String): Boolean {
        val parts = host.split('.')
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return true
        val (a, b, _, _) = octets
        return when {
            a == 0 -> true
            a == 10 -> true
            a == 127 -> true
            a == 169 && b == 254 -> true
            a == 172 && b in 16..31 -> true
            a == 192 && b == 168 -> true
            a == 100 && b in 64..127 -> true
            a >= 224 -> true
            else -> false
        }
    }
}

interface AiHttpTransport {
    fun isNetworkOnline(): Boolean = true

    suspend fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 20_000
    ): AiHttpResponse

    suspend fun getBounded(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 20_000,
        maxResponseBytes: Int = AiWebUrlValidator.MAX_WEB_FETCH_BYTES
    ): AiHttpResponse = get(url, headers, timeoutMs)

    suspend fun postJson(
        url: String,
        headers: Map<String, String>,
        body: String,
        timeoutMs: Int = 90_000
    ): AiHttpResponse
}

expect object PlatformAiHttpTransport : AiHttpTransport
