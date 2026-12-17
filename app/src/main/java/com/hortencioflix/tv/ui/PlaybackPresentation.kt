package com.hortencioflix.tv.ui

/** UI-only calculations; no dependency on the player, clock, catalogue or network. */
internal object PlaybackPresentation {
    enum class State { PREPARING, BUFFERING, PLAYING, PAUSED, ENDED, ERROR }
    fun state(ready: Boolean, buffering: Boolean, playing: Boolean, paused: Boolean,
              ended: Boolean, error: Boolean): State = when {
        error -> State.ERROR
        ended -> State.ENDED
        buffering -> State.BUFFERING
        !ready -> State.PREPARING
        playing -> State.PLAYING
        paused -> State.PAUSED
        else -> State.BUFFERING
    }

    /** A height from the active video, not the advertised quality of a source. */
    fun quality(height: Int): String? = when {
        height <= 0 -> null
        height >= 2160 -> "4K"
        else -> "${height}p"
    }

    /** Null means no verified programme at this instant. End boundaries are exclusive. */
    fun programmeProgress(start: Long, end: Long, now: Long): Int? {
        if (start < 0 || end <= start || now < start || now >= end) return null
        return (((now - start).toDouble() / (end - start)) * 1000).toInt().coerceIn(0, 999)
    }

    fun seekTarget(position: Long, delta: Long, duration: Long): Long {
        val current = position.coerceAtLeast(0)
        val sum = if (delta > 0 && current > Long.MAX_VALUE - delta) Long.MAX_VALUE
                  else if (delta < 0 && delta < -current) 0L else current + delta
        val max = if (duration > 0) (duration - 1000).coerceAtLeast(0) else Long.MAX_VALUE
        return sum.coerceIn(0L, max)
    }
}
