package com.hortencioflix.tv

import com.hortencioflix.tv.ui.CinemaMotionPolicy
import org.junit.Assert.*
import org.junit.Test

class CinemaMotionPolicyTest {
    @Test fun everyReducedMotionConditionIsRespected() {
        for (mask in 0..15) {
            val reduced = mask and 1 != 0
            val exploration = mask and 2 != 0
            val power = mask and 4 != 0
            val enabled = mask and 8 != 0
            assertEquals(mask == 8, CinemaMotionPolicy.editorialAllowed(reduced, exploration, power, enabled))
        }
    }

    @Test fun introIsOptionalAndNeverExtendedBySlowSystemScale() {
        for (scale in listOf(0f, -.1f, Float.NaN, Float.POSITIVE_INFINITY, 1.01f, 10f)) {
            assertFalse(CinemaMotionPolicy.introAllowed(true, true, scale))
        }
        assertFalse(CinemaMotionPolicy.introAllowed(false, true, 1f))
        assertFalse(CinemaMotionPolicy.introAllowed(true, false, 1f))
        for (scale in listOf(.01f, .5f, 1f)) assertTrue(CinemaMotionPolicy.introAllowed(true, true, scale))
    }
}
