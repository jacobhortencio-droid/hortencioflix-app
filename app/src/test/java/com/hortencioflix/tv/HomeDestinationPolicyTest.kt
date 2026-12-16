package com.hortencioflix.tv

import com.hortencioflix.tv.ui.HomeDestinationPolicy
import org.junit.Assert.*
import org.junit.Test

class HomeDestinationPolicyTest {
    private val all = setOf("addons", "xtream", "m3u")

    @Test fun exclusiveSourcesNeverFallback() {
        for (type in listOf("movie", "series")) {
            for (mode in all) {
                assertEquals(listOf(mode), HomeDestinationPolicy.providers(type, mode, false, all))
                assertTrue(HomeDestinationPolicy.providers(type, mode, false, all - mode).isEmpty())
            }
        }
    }

    @Test fun hybridOffersOnlyAvailableSources() {
        assertEquals(listOf("addons", "m3u"), HomeDestinationPolicy.providers("movie", "hybrid", false, all - "xtream"))
        assertEquals(listOf("xtream"), HomeDestinationPolicy.providers("series", "hybrid", false, setOf("xtream")))
        assertTrue(HomeDestinationPolicy.providers("movie", "hybrid", false, emptySet()).isEmpty())
    }

    @Test fun childProfileCannotOpenDirectSources() {
        assertEquals(listOf("addons"), HomeDestinationPolicy.providers("movie", "xtream", true, all))
        assertTrue(HomeDestinationPolicy.providers("series", "hybrid", true, setOf("m3u", "xtream")).isEmpty())
        assertTrue(HomeDestinationPolicy.providers("live", "hybrid", false, all).isEmpty())
    }
}
