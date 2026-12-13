package com.hortencioflix.tv.data

import org.junit.Assert.*
import org.junit.Test

class FileNameEpisodeTest {
    @Test fun recognizesPortugueseAndInternationalEpisodeMarkers() {
        for (name in listOf("Minha Série T01 E02", "Minha Série S01E02", "Minha Série 1x2", "Minha Série S01-E02")) {
            val parsed = requireNotNull(FileName.parse(name))
            assertEquals(name, "Minha Série", parsed.title)
            assertEquals(1, parsed.season)
            assertEquals(2, parsed.episode)
        }
    }

    @Test fun movieYearDoesNotBecomeEpisode() {
        val parsed = requireNotNull(FileName.parse("O Filme 2025 1080p.mp4"))
        assertEquals(2025, parsed.year)
        assertNull(parsed.season)
        assertNull(parsed.episode)
    }
}
