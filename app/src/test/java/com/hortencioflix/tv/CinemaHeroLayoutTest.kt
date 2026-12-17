package com.hortencioflix.tv

import com.hortencioflix.tv.ui.CinemaHeroLayout
import org.junit.Assert.*
import org.junit.Test

class CinemaHeroLayoutTest {
    @Test fun overlapIsBoundedAndLeavesSplitControlsAlone() {
        for (width in listOf(300, 360, 412, 560, 720, 960)) {
            for (scale in listOf(1f, 1.5f, 2f)) {
                val mode = CinemaHeroLayout.resolve(width, 800, false, scale)
                assertTrue(mode.stageHeightDp - mode.overlapDp / 2 >= 100)
                if (mode.split) assertEquals(0, mode.overlapDp)
                if (scale > 1.1f) assertTrue(mode.overlapDp <= 64)
                assertEquals(0, CinemaHeroLayout.resolve(width, 360, true, scale).overlapDp)
            }
        }
    }

    @Test fun shortLandscapeUsesSideBySideAndPrioritizesControls() {
        val mode = CinemaHeroLayout.resolve(800, 360, true, 1f)
        assertTrue(mode.compact)
        assertTrue(mode.split)
        assertTrue(mode.inline)
    }

    @Test fun narrowLandscapeDoesNotForceAnOvercrowdedInlineRow() {
        val mode = CinemaHeroLayout.resolve(500, 320, true, 1f)
        assertTrue(mode.compact)
        assertTrue(mode.split)
        assertFalse(mode.inline)
        assertFalse(CinemaHeroLayout.resolve(420, 300, true, 1f).split)
    }

    @Test fun ordinaryPortraitGivesCatalogueMoreSpace() {
        val portrait = CinemaHeroLayout.resolve(336, 780, false, 1f)
        assertTrue(portrait.densePortrait)
        assertTrue(portrait.inline)
        assertTrue(portrait.stageHeightDp in 188..264)
        assertFalse(CinemaHeroLayout.resolve(336, 780, false, 1.5f).densePortrait)
        assertFalse(CinemaHeroLayout.resolve(300, 780, false, 1f).inline)
    }

    @Test fun portraitStageUsesMoreOfTheAvailableWidth() {
        assertEquals(223, CinemaHeroLayout.resolve(360, 800, false, 1f).stageHeightDp)
        assertEquals(264, CinemaHeroLayout.resolve(560, 800, false, 1f).stageHeightDp)
    }

    @Test fun largeTextStacksControlsAndPortraitKeepsArtwork() {
        assertFalse(CinemaHeroLayout.resolve(800, 360, true, 1.5f).inline)
        val portrait = CinemaHeroLayout.resolve(360, 800, false, 1f)
        assertFalse(portrait.compact)
        assertFalse(portrait.split)
        assertTrue(portrait.stageHeightDp in 160..280)
    }
}
