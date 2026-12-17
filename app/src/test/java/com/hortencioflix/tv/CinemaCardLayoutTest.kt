package com.hortencioflix.tv

import com.hortencioflix.tv.ui.CinemaCardLayout
import org.junit.Assert.*
import org.junit.Test

class CinemaCardLayoutTest {
    @Test fun focusExpandsOnlyInsideReservedSlot() {
        for (wide in listOf(false, true)) {
            val frame = CinemaCardLayout.resolve(wide)
            assertTrue(frame.width(false) < frame.width(true))
            assertEquals(frame.slotWidth, frame.width(true))
            assertTrue(frame.editorialHeight(2f) > frame.editorialHeight(1f))
            assertEquals(frame.editorialHeight(1f), frame.editorialHeight(Float.NaN))
        }
        val wide = CinemaCardLayout.resolve(true)
        val portrait = CinemaCardLayout.resolve(false)
        assertTrue(wide.idleWidth > wide.artHeight)
        assertTrue(portrait.idleWidth < portrait.artHeight)
    }

    @Test fun progressRejectsNonFiniteAndBoundsOutliers() {
        assertEquals(0, CinemaCardLayout.watchedPercent(Float.NaN))
        assertEquals(0, CinemaCardLayout.watchedPercent(Float.POSITIVE_INFINITY))
        assertEquals(0, CinemaCardLayout.watchedPercent(-1f))
        assertEquals(50, CinemaCardLayout.watchedPercent(.5f))
        assertEquals(100, CinemaCardLayout.watchedPercent(1.2f))
    }
}
