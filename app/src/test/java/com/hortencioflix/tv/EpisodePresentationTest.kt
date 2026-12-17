package com.hortencioflix.tv

import com.hortencioflix.tv.data.Episode
import com.hortencioflix.tv.ui.EpisodePresentation as P
import org.junit.Assert.*
import org.junit.Test

class EpisodePresentationTest {
    private fun ep(id: String, season: Int, number: Int) = Episode(id, season, number, id)
    private fun row(id: Int, watched: Boolean = false, position: Long = 0, duration: Long = 100) =
        P.Row(ep("e$id", 1, id), false, watched, position, duration)

    @Test fun orderedAndDeduplicatedWithExtrasLast() {
        val rows = P.ordered(listOf(ep("x", 0, 1), ep("b", 2, 1), ep("a2", 1, 2),
            ep("a1", 1, 1), ep("a1", 3, 1), ep("", 1, 3), ep("bad", -1, 1)))
        assertEquals(listOf("a1", "a2", "b", "x"), rows.map { it.id })
    }
    @Test fun boundedPageAndSelection() {
        val rows = (1..1001).map { row(it) }
        val last = P.page(rows, P.Filter.ALL, Int.MAX_VALUE)
        assertEquals(42, last.pages)
        assertEquals(17, last.rows.size)
        assertEquals(41, last.index)
        assertEquals(2, P.pageFor(rows, P.Filter.ALL, "e49"))
        assertEquals(0, P.pageFor(rows, P.Filter.ALL, "missing"))
    }
    @Test fun watchedAndProgressAreIndependent() {
        val rows = listOf(row(1, true, 50), row(2, false, 50), row(3))
        assertEquals(listOf("e2"), P.filtered(rows, P.Filter.IN_PROGRESS).map { it.episode.id })
        assertEquals(listOf("e2", "e3"), P.filtered(rows, P.Filter.UNWATCHED).map { it.episode.id })
        assertEquals(listOf("e1"), P.filtered(rows, P.Filter.WATCHED).map { it.episode.id })
        val empty = P.page(rows, P.Filter.WATCHED, -2)
        assertEquals(0, empty.index)
        assertEquals(1, P.page(emptyList(), P.Filter.ALL, 5).pages)
    }
    @Test fun corruptProgressIsClamped() {
        assertEquals(0, row(1, position = -1).progress)
        assertEquals(0, row(2, position = 10, duration = 0).progress)
        assertEquals(100, row(3, position = Long.MAX_VALUE).progress)
        assertEquals(50, row(4, position = 50).progress)
    }
}
