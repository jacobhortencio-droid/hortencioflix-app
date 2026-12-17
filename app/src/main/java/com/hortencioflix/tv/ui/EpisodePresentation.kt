package com.hortencioflix.tv.ui

import com.hortencioflix.tv.data.Episode

/** Read-only episode presentation. A filter never changes the playback identity. */
internal object EpisodePresentation {
    const val PAGE_SIZE = 24
    enum class Filter { ALL, UNWATCHED, IN_PROGRESS, WATCHED }
    data class Row(val episode: Episode, val current: Boolean, val watched: Boolean,
                   val position: Long, val duration: Long) {
        val progress: Int get() = if (duration <= 0) 0 else
            (position.coerceIn(0, duration).toDouble() / duration * 100).toInt()
        val inProgress: Boolean get() = !watched && position > 0
    }
    data class Page(val rows: List<Row>, val index: Int, val pages: Int, val count: Int)

    fun ordered(episodes: List<Episode>): List<Episode> =
        episodes.filter { it.id.isNotBlank() && it.season >= 0 && it.episode >= 0 }
            .distinctBy { it.id }
            .sortedWith(compareBy<Episode> { it.season == 0 }.thenBy { it.season }.thenBy { it.episode })

    fun filtered(rows: List<Row>, filter: Filter): List<Row> = when (filter) {
        Filter.ALL -> rows
        Filter.UNWATCHED -> rows.filterNot { it.watched }
        Filter.IN_PROGRESS -> rows.filter { it.inProgress }
        Filter.WATCHED -> rows.filter { it.watched }
    }

    fun page(rows: List<Row>, filter: Filter, requested: Int): Page {
        val items = filtered(rows, filter)
        val pages = ((items.size.toLong() + PAGE_SIZE - 1) / PAGE_SIZE).toInt().coerceAtLeast(1)
        val index = requested.coerceIn(0, pages - 1)
        return Page(items.drop(index * PAGE_SIZE).take(PAGE_SIZE), index, pages, items.size)
    }

    fun preferred(rows: List<Row>, requested: String): Row? =
        rows.firstOrNull { requested.isNotBlank() && it.episode.id == requested }
            ?: rows.firstOrNull { it.inProgress }
            ?: rows.firstOrNull { !it.watched } ?: rows.firstOrNull()

    fun pageFor(rows: List<Row>, filter: Filter, id: String): Int =
        (filtered(rows, filter).indexOfFirst { it.episode.id == id }.coerceAtLeast(0)) / PAGE_SIZE
}
