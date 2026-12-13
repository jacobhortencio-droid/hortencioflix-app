package com.hortencioflix.tv.ui

/** Pure layout policy for the native Home, independent of Android views. */
internal object CinemaHeroLayout {
    data class Mode(val compact: Boolean, val split: Boolean, val inline: Boolean, val stageHeightDp: Int)

    fun resolve(widthDp: Int, heightDp: Int, landscape: Boolean, fontScale: Float): Mode {
        val compact = landscape && heightDp <= 480
        val split = widthDp >= 680 || (compact && widthDp >= 480)
        val editorialWidth = when {
            !split -> widthDp
            compact -> widthDp * 3 / 5
            else -> widthDp * 100 / 208
        }
        val inline = editorialWidth >= (if (compact) 342 else 390) && fontScale <= 1.1f
        val stageHeight = if (compact) 112 else (widthDp * .58f).toInt().coerceIn(160, 280)
        return Mode(compact, split, inline, stageHeight)
    }
}
