package com.hortencioflix.tv.data

/** Cronómetro da primeira imagem por pedido de reprodução, no relógio monotónico do leitor. */
internal class PlaybackStartup {
    private data class Attempt(val mediaId: String, val startMs: Long)

    private var sequence = 0L
    private var attempt: Attempt? = null

    fun start(atMs: Long): String {
        val mediaId = "hortencioflix-playback-${++sequence}"
        attempt = Attempt(mediaId, atMs)
        return mediaId
    }

    fun firstFrame(mediaId: String, atMs: Long): Long? {
        val pending = attempt ?: return null
        if (pending.mediaId != mediaId || atMs < pending.startMs) return null
        attempt = null
        return atMs - pending.startMs
    }

    fun cancel() {
        attempt = null
    }
}
