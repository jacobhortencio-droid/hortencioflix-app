package com.hortencioflix.tv.ui

/** A row's pitch is constant, even while its card surface grows. */
internal object CinemaCardLayout {
    data class Frame(val idleWidth: Int, val slotWidth: Int, val artHeight: Int) {
        fun width(focused: Boolean): Int = if (focused) slotWidth else idleWidth
        fun editorialHeight(fontScale: Float): Int =
            (88 * fontScale.takeIf { it.isFinite() }?.coerceIn(1f, 2f).let { it ?: 1f }).toInt()
    }
    fun resolve(panoramic: Boolean): Frame =
        if (panoramic) Frame(234, 270, 132) else Frame(132, 176, 198)

    /** Bound the image request to the actual reserved slot, not the source resolution. */
    fun artworkSize(widthPx: Int, heightPx: Int): Pair<Int, Int> {
        val w = widthPx.coerceAtLeast(1)
        val h = heightPx.coerceAtLeast(1)
        val scale = minOf(1.0, 1080.0 / maxOf(w, h))
        return (w * scale).toInt().coerceAtLeast(1) to (h * scale).toInt().coerceAtLeast(1)
    }

    fun watchedPercent(progress: Float): Int =
        if (progress.isFinite()) (progress.coerceIn(0f, 1f) * 100).toInt() else 0
}
