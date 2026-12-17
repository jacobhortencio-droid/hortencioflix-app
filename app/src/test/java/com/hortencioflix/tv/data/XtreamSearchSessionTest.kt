package com.hortencioflix.tv.data

import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class XtreamSearchSessionTest {
    private fun item(id: Int, name: String = "Coração Azul") =
        MetaItem("xtv:account:$id:mp4", "movie", name, "")
    @Test fun searchesInBoundedBatchesAndDeduplicates() {
        val initial = XtreamSearchSession.start("coracao azul", listOf("1", "2", "2", "3", "4", "invalid"), listOf(item(1)))
        val requests = mutableListOf<String>()
        val next = XtreamSearchSession.advance(initial, {}) { id ->
            requests.add(id)
            XtreamSearchSession.Page(listOf(item(1), item(id.toInt() + 1), item(90, "Deserto")), false)
        }
        assertEquals(listOf("1", "2", "3"), requests)
        assertEquals(4, next.hits.size)
        assertEquals(3, next.covered)
        assertTrue(next.canContinue)
        val end = XtreamSearchSession.advance(next, {}) { XtreamSearchSession.Page(emptyList(), false) }
        assertTrue(end.complete)
    }
    @Test fun rejectionStopsAndPartialCoverageNeverClaimsComplete() {
        val initial = XtreamSearchSession.start("azul", listOf("1", "2", "3"), emptyList())
        val refused = XtreamSearchSession.advance(initial, {}) { throw XtreamSearchSession.Refused() }
        assertTrue(refused.refused)
        assertFalse(refused.canContinue)
        assertFalse(refused.complete)
        val failed = XtreamSearchSession.advance(initial, {}) { throw IOException() }
        assertTrue(failed.partial)
        assertEquals(1, failed.cursor)
        assertFalse(failed.complete)
        val partial = XtreamSearchSession.advance(initial, {}) { XtreamSearchSession.Page(listOf(item(1)), true) }
        assertFalse(partial.complete)
        assertEquals(0, partial.covered)
    }
}
