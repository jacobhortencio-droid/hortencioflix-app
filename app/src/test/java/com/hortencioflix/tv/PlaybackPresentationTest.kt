package com.hortencioflix.tv

import com.hortencioflix.tv.ui.PlaybackPresentation as P
import org.junit.Assert.*
import org.junit.Test

class PlaybackPresentationTest {
    @Test fun statesNeverUseAnUnreadyMediaAsPlaying() {
        assertEquals(P.State.PREPARING, P.state(false, false, true, false, false, false))
        assertEquals(P.State.BUFFERING, P.state(true, true, false, false, false, false))
        assertEquals(P.State.PLAYING, P.state(true, false, true, false, false, false))
        assertEquals(P.State.PAUSED, P.state(true, false, false, true, false, false))
        assertEquals(P.State.ERROR, P.state(true, true, false, false, false, true))
        assertEquals(P.State.ENDED, P.state(true, false, false, false, true, false))
    }
    @Test fun programmeBoundariesAndMissingData() {
        assertNull(P.programmeProgress(10, 20, 9))
        assertEquals(0, P.programmeProgress(10, 20, 10))
        assertEquals(500, P.programmeProgress(10, 20, 15))
        assertNull(P.programmeProgress(10, 20, 20))
        assertNull(P.programmeProgress(20, 10, 15))
    }
    @Test fun shortVideoAndUnknownDurationAreSafe() {
        assertEquals(0L, P.seekTarget(200, 30_000, 500))
        assertEquals(0L, P.seekTarget(5000, -10_000, 10_000))
        assertEquals(9000L, P.seekTarget(5000, 30_000, 10_000))
        assertEquals(35_000L, P.seekTarget(5000, 30_000, -1))
        assertEquals(Long.MAX_VALUE, P.seekTarget(Long.MAX_VALUE, 30_000, -1))
        assertEquals(0L, P.seekTarget(50, Long.MIN_VALUE, -1))
    }
    @Test fun qualityMustBeKnown() {
        assertNull(P.quality(0))
        assertNull(P.quality(-1))
        assertEquals("1080p", P.quality(1080))
        assertEquals("4K", P.quality(2160))
    }
}
