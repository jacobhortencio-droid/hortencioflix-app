package com.hortencioflix.tv.data

import java.net.URI

/** Accepts a local IPv4 address, optionally pasted from the Roku web configuration page. */
object RokuAddress {
    fun host(input: String): String? {
        val value = input.trim()
        if (value.isEmpty() || value.any { it.isWhitespace() }) return null
        val uri = try {
            URI(if (value.contains("://")) value else "http://$value")
        } catch (_: Exception) { return null }
        if (!uri.scheme.equals("http", true) && !uri.scheme.equals("https", true)) return null
        if (uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null) return null
        if (uri.port != -1 && uri.port !in 1..65535) return null
        val parts = (uri.host ?: return null).split('.')
        if (parts.size != 4 || parts.any { it.isEmpty() || it.length > 3 || it.any { c -> c !in '0'..'9' } }) return null
        val octets = parts.map { it.toIntOrNull() ?: return null }
        if (octets.any { it !in 0..255 }) return null
        // The pairing and developer installer must never target public Internet hosts.
        if (!(octets[0] == 10 || (octets[0] == 172 && octets[1] in 16..31) ||
                (octets[0] == 192 && octets[1] == 168) || (octets[0] == 169 && octets[1] == 254))) return null
        return octets.joinToString(".")
    }
}
