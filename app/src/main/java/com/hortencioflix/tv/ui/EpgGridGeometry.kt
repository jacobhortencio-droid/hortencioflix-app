package com.hortencioflix.tv.ui

import com.hortencioflix.tv.data.Epg

/** Clip programmes to the time window and resolve overlaps without overlapping hit targets. */
internal object EpgGridGeometry {
    data class Block(val programme: Epg.Prog, val left: Int, val width: Int)

    fun blocks(programmes: List<Epg.Prog>, from: Long, to: Long, width: Int, gap: Int): List<Block> {
        if (width <= 0 || to <= from) return emptyList()
        val duration = to - from
        fun pixel(time: Long) = (((time - from).toDouble() / duration) * width).toInt().coerceIn(0, width)
        var occupiedUntil = from
        val result = ArrayList<Block>()
        for (p in programmes.sortedBy { it.start }) {
            val start = maxOf(p.start, from, occupiedUntil)
            val end = minOf(p.end, to)
            if (end <= start) continue
            occupiedUntil = end
            val left = pixel(start)
            val available = pixel(end) - left
            if (available <= 0) continue
            result.add(Block(p, left, available - gap.coerceIn(0, available - 1)))
        }
        return result
    }

    fun marker(now: Long, from: Long, to: Long, width: Int): Int? {
        if (width <= 0 || to <= from || now !in from until to) return null
        return (((now - from).toDouble() / (to - from)) * width).toInt().coerceIn(0, width - 1)
    }
}
