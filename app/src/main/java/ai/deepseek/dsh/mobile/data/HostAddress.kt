package ai.deepseek.dsh.mobile.data

/**
 * A normalised Harness Host address. Port of `normalize()` from the original `www/index.html`.
 */
data class HostUrl(
    val scheme: String,
    val userInfo: String?,
    val hostname: String,
    /** `null` means "scheme default" (same as `URL.port == ""` in the browser). */
    val port: Int?,
) {
    /** Equivalent of `URL.host` (hostname plus optional port). */
    val host: String get() = if (port != null) "$hostname:$port" else hostname

    /** Equivalent of `URL.href` after the original code clears path/search/hash. */
    val href: String
        get() = buildString {
            append(scheme).append("://")
            if (userInfo != null) append(userInfo).append('@')
            append(host).append('/')
        }
}

object HostAddress {
    const val DEFAULT_PORT = 3080

    private val SCHEME = Regex("^[a-z][a-z0-9+.-]*://", RegexOption.IGNORE_CASE)
    private val WHITESPACE = Regex("\\s+")
    private val HOSTNAME = Regex("^[a-z0-9._-]+$")

    /**
     * Mirrors the JS:
     *  - trim + strip all whitespace, empty -> null
     *  - no scheme -> prefix `http://`
     *  - only http/https
     *  - hostname needs a dot, or must be `localhost`
     *  - http without an explicit (non-default) port -> `:3080`
     *  - path / query / hash dropped
     */
    fun normalize(raw: String?): HostUrl? {
        var value = (raw ?: "").trim().replace(WHITESPACE, "")
        if (value.isEmpty()) return null
        if (!SCHEME.containsMatchIn(value)) value = "http://$value"

        val schemeEnd = value.indexOf("://")
        val scheme = value.substring(0, schemeEnd).lowercase()
        if (scheme != "http" && scheme != "https") return null

        val rest = value.substring(schemeEnd + 3)
        val authEnd = rest.indexOfFirst { it == '/' || it == '?' || it == '#' }
            .let { if (it < 0) rest.length else it }
        var authority = rest.substring(0, authEnd)

        var userInfo: String? = null
        val at = authority.lastIndexOf('@')
        if (at >= 0) {
            userInfo = authority.substring(0, at)
            authority = authority.substring(at + 1)
        }

        val hostPart: String
        val portPart: String?
        if (authority.startsWith("[")) {
            val close = authority.indexOf(']')
            if (close < 0) return null
            hostPart = authority.substring(0, close + 1)
            val after = authority.substring(close + 1)
            portPart = when {
                after.isEmpty() -> null
                after.startsWith(":") -> after.substring(1)
                else -> return null
            }
        } else {
            val colon = authority.lastIndexOf(':')
            if (colon >= 0) {
                hostPart = authority.substring(0, colon)
                portPart = authority.substring(colon + 1)
            } else {
                hostPart = authority
                portPart = null
            }
        }

        val hostname = hostPart.lowercase()
        if (hostname.isEmpty()) return null
        if (!hostname.startsWith("[") && !HOSTNAME.matches(hostname)) return null

        var port: Int? = null
        if (!portPart.isNullOrEmpty()) {
            if (!portPart.all { it in '0'..'9' }) return null
            val p = portPart.toIntOrNull() ?: return null
            if (p > 65535) return null
            port = p
        }
        // `new URL()` drops the scheme's default port, so ":80" on http becomes "" and then 3080.
        if ((scheme == "http" && port == 80) || (scheme == "https" && port == 443)) port = null

        if (!hostname.contains('.') && hostname != "localhost") return null
        if (port == null && scheme == "http") port = DEFAULT_PORT

        return HostUrl(scheme, userInfo, hostname, port)
    }
}
