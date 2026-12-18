package io.github.g4mless.soyo.browser

import java.net.URI
import java.net.URLEncoder

/**
 * Turns whatever the user typed in the address pill into a loadable URL.
 * Plain words become a DuckDuckGo search; bare hosts get https://.
 * Known tracking parameters are stripped on the way in.
 */
object UrlNormalizer {

    private val trackingParams = setOf(
        "fbclid", "gclid", "dclid", "msclkid", "mc_cid", "mc_eid",
        "igshid", "twclid", "yclid", "_hsenc", "_hsmi", "vero_id"
    )

    fun normalize(input: String): String {
        val text = input.trim()
        if (text.isEmpty()) return "about:blank"

        if (text.startsWith("about:") || text.startsWith("data:")) return text

        val looksLikeHost = !text.contains(' ') &&
            (text.contains('.') || text.startsWith("localhost"))

        if (!looksLikeHost) {
            val query = URLEncoder.encode(text, Charsets.UTF_8.name())
            return "https://duckduckgo.com/?q=$query"
        }

        val withScheme = if (text.contains("://")) text else "https://$text"
        return stripTrackingParams(withScheme)
    }

    fun stripTrackingParams(url: String): String {
        return try {
            val uri = URI(url)
            val query = uri.rawQuery ?: return url
            val kept = query.split('&').filter { part ->
                val key = part.substringBefore('=').lowercase()
                !key.startsWith("utm_") && key !in trackingParams
            }
            if (kept.size == query.split('&').size) return url
            URI(
                uri.scheme, uri.authority, uri.path,
                if (kept.isEmpty()) null else kept.joinToString("&"),
                uri.fragment
            ).toString()
        } catch (e: Exception) {
            url
        }
    }
}
