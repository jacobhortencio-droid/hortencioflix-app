package com.hortencioflix.tv.data

/** Orçamento de reconexão para uma fonte até à recuperação efetiva ou à mudança de fonte. */
internal class PlaybackRetry {
    private val delaysMs = longArrayOf(3_000, 6_000, 12_000)
    private var playingSinceMs: Long? = null

    val limit: Int get() = delaysMs.size
    var attempts = 0
        private set

    fun nextDelayMs(): Long? {
        val delay = delaysMs.getOrNull(attempts) ?: return null
        attempts++
        return delay
    }

    fun reset() {
        playingSinceMs = null
        attempts = 0
    }

    fun onPlayingChanged(isPlaying: Boolean, nowMs: Long) {
        if (isPlaying) {
            if (playingSinceMs == null) playingSinceMs = nowMs
            return
        }
        val start = playingSinceMs ?: return
        playingSinceMs = null
        // A fonte pode passar a READY e falhar de novo antes de o vídeo estabilizar.
        if (nowMs - start >= 8_000L) attempts = 0
    }
}
