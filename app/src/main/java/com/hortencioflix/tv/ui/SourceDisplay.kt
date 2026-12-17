package com.hortencioflix.tv.ui

/** Display labels must never echo a configured URL, query, credential or control sequence. */
internal object SourceDisplay {
    fun name(raw: String, fallback: String): String {
        val value = raw.trim()
        return value.takeIf {
            it.isNotBlank() && it.none { ch -> ch.code < 32 || ch in "@?=" } &&
                !it.contains("://") && !it.contains("password", ignoreCase = true) &&
                !it.contains("username", ignoreCase = true)
        }?.take(64) ?: fallback
    }
}
