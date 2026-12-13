package com.hortencioflix.tv.data

/** Classify the selected media path without interpreting query parameters as filenames. */
internal fun hasHlsPlaylistPath(url: String): Boolean {
    val target = url.substringBefore('#').substringBefore('?')
    val path = target.substringAfter("://", "").substringAfter('/', "")
    return path.endsWith(".m3u8", ignoreCase = true)
}


private val hlsMimeTypes = setOf("application/vnd.apple.mpegurl", "application/x-mpegurl", "audio/mpegurl", "audio/x-mpegurl")

internal fun hlsMimeType(contentType: String): Boolean =
    contentType.substringBefore(';').trim().lowercase(java.util.Locale.ROOT) in hlsMimeTypes

internal data class ProbeVerdict(val ok: Boolean, val reason: String, val hls: Boolean = false, val uncertain: Boolean = false)

/** A small HLS manifest is not a waiting video. Size heuristics only apply to debrid media. */
internal fun sourceProbeVerdict(code: Int, contentType: String, url: String, prefix: String,
    total: Long, type: String, debrid: Boolean): ProbeVerdict {
    if (code == 429 || code == 408 || code == 503) return ProbeVerdict(false, "HTTP $code", uncertain = true)
    if (code !in 200..299 || code == 204) return ProbeVerdict(false, "HTTP $code")
    val mime = contentType.substringBefore(';').trim().lowercase(java.util.Locale.ROOT)
    val hls = hlsMimeType(mime) || hasHlsPlaylistPath(url)
    if (hls) {
        val marker = prefix.removePrefix("\uFEFF").trimStart()
        if (marker.startsWith("#EXTM3U") && (hlsMimeType(mime) || marker.contains("#EXT-X-"))) {
            return ProbeVerdict(true, "playlist HLS", hls = true)
        }
        return ProbeVerdict(false, "playlist HLS não confirmada", uncertain = true)
    }
    if (mime.startsWith("text/") || mime.contains("json") || mime.contains("html"))
        return ProbeVerdict(false, "página de erro")
    if (total == 0L) return ProbeVerdict(false, "resposta vazia")
    val min = when (type) {
        "movie" -> 60L * 1048576
        "series", "anime" -> 30L * 1048576
        else -> 0L
    }
    if (debrid && total in 1 until min) return ProbeVerdict(false, "vídeo de espera (${total / 1048576} MB)")
    return ProbeVerdict(true, "ok")
}

/** Consume only the intended warm-up budget even if a server ignores Range. */
internal fun drainWarmup(input: java.io.InputStream, budget: Int = 262144): Int {
    require(budget >= 0)
    var read = 0
    val buffer = ByteArray(minOf(65536, budget))
    while (read < budget) {
        val n = input.read(buffer, 0, minOf(buffer.size, budget - read))
        if (n <= 0) break
        read += n
    }
    return read
}
