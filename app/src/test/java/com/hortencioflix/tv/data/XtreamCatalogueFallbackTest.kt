package com.hortencioflix.tv.data

import java.io.IOException
import java.util.concurrent.CancellationException
import org.junit.Assert.*
import org.junit.Test

class XtreamCatalogueFallbackTest {
    private fun resolve(
        selected: String? = null,
        categories: () -> List<String> = { listOf("1", "2") },
        fetch: (String?, Int?) -> List<String>
    ) = XtreamCatalogueFallback.resolve(selected, categories, fetch, { it })

    @Test fun nonEmptyAndExplicitCategoryNeverProbeOtherCategories() {
        assertEquals(listOf("film"), resolve(categories = { error("unexpected probe") }) { id, limit ->
            assertNull(id); assertNull(limit); listOf("film")
        }.items)
        assertTrue(resolve("2", categories = { error("unexpected probe") }) { id, limit ->
            assertEquals("2", id); assertNull(limit); emptyList()
        }.items.isEmpty())
    }

    @Test fun emptyAggregateFallsBackAndDeduplicates() {
        val called = mutableListOf<String?>()
        val result = resolve(categories = { listOf("", "1", "1", "2") }) { id, limit ->
            called.add(id)
            when (id) {
                null -> emptyList()
                "1" -> { assertNotNull(limit); listOf("shared", "first") }
                "2" -> listOf("shared", "second")
                else -> error("unexpected category")
            }
        }
        assertEquals(listOf(null, "1", "2"), called)
        assertEquals(listOf("shared", "first", "second"), result.items)
        assertFalse(result.incomplete)
    }

    @Test fun categoryFailuresPreserveResultsAndBudgetIsExplicit() {
        var probes = 0
        val result = resolve(categories = { (1..12).map { it.toString() } }) { id, _ ->
            if (id == null) emptyList()
            else {
                probes++
                if (id == "2") throw IOException("unavailable")
                listOf(id)
            }
        }
        assertEquals(4, probes)
        assertEquals(listOf("1", "3", "4"), result.items)
        assertTrue(result.incomplete)
    }

    @Test fun noCategoriesAndUnavailableCategoriesAreDifferentStates() {
        assertFalse(resolve(categories = { emptyList() }) { _, _ -> emptyList() }.incomplete)
        assertTrue(resolve(categories = { throw IOException() }) { _, _ -> emptyList() }.incomplete)
    }

    @Test fun permanentFailureOrCancellationNeverBecomeEmptyResults() {
        assertThrows(IllegalStateException::class.java) {
            resolve(categories = { error("must not run") }) { _, _ -> throw IllegalStateException("auth") }
        }
        assertThrows(CancellationException::class.java) {
            resolve { id, _ -> if (id == null) emptyList() else throw CancellationException() }
        }
    }

    @Test fun fallbackCannotExceedItemBudget() {
        val limit = XtreamCatalogueFallback.MAX_FALLBACK_ITEMS
        val result = resolve { id, requested ->
            when (id) {
                null -> emptyList()
                "1" -> { assertEquals(limit + 1, requested); (1..limit + 1).map { it.toString() } }
                else -> error("probe beyond budget")
            }
        }
        assertEquals(limit, result.items.size)
        assertTrue(result.incomplete)
    }
}
