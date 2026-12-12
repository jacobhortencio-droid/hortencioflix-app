package com.hortencioflix.tv.data

/** Orçamento de reconexão para a mesma fonte. O leitor reinicia-o ao recuperar ou mudar de fonte. */
internal class PlaybackRetry {
    private val delaysMs = longArrayOf(3_000, 6_000, 12_000)

    val limit: Int get() = delaysMs.size
    var attempts = 0
        private set

    fun nextDelayMs(): Long? {
        val delay = delaysMs.getOrNull(attempts) ?: return null
        attempts++
        return delay
    }

    fun reset() {
        attempts = 0
    }
}
