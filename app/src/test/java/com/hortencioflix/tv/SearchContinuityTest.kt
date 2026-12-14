package com.hortencioflix.tv

import com.hortencioflix.tv.ui.SearchContinuity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchContinuityTest {
    private val title = SearchContinuity.TitleKey("series", "42")
    private val anchor = SearchContinuity.Anchor("profile:Alpha:1", "Água", "series", title, -15, true)

    @Test fun exactScopeAndSearchCanRestore() {
        assertTrue(anchor.applies("profile:Alpha:1", "Água", "series"))
    }

    @Test fun sourceProfileAndRevisionChangesDiscardOldAnchor() {
        assertFalse(anchor.applies("profile:Beta:1", "Água", "series"))
        assertFalse(anchor.applies("profile2:Alpha:1", "Água", "series"))
        assertFalse(anchor.applies("profile:Alpha:2", "Água", "series"))
    }

    @Test fun changingQueryOrFilterDiscardsOldAnchor() {
        assertFalse(anchor.applies("profile:Alpha:1", "Areia", "series"))
        assertFalse(anchor.applies("profile:Alpha:1", "Água", "all"))
    }

    @Test fun movieAndSeriesMayShareAnId() {
        assertNotEquals(title, SearchContinuity.TitleKey("movie", "42"))
    }

    @Test fun onlyTheSupportedFiltersCanBeRestored() {
        assertEquals("all", SearchContinuity.filter(null))
        assertEquals("all", SearchContinuity.filter("unexpected"))
        assertEquals("movie", SearchContinuity.filter("movie"))
        assertEquals("series", SearchContinuity.filter("series"))
    }
}
