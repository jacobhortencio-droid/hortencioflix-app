package com.hortencioflix.tv.data

/** Classify the selected media path without interpreting query parameters as filenames. */
internal fun hasHlsPlaylistPath(url: String): Boolean {
    val target = url.substringBefore('#').substringBefore('?')
    val path = target.substringAfter("://", "").substringAfter('/', "")
    return path.endsWith(".m3u8", ignoreCase = true)
}
