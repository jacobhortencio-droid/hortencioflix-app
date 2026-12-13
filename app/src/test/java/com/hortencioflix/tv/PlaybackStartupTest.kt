package com.hortencioflix.tv

import com.hortencioflix.tv.data.PlaybackStartup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackStartupTest {
    @Test fun measuresOnlyFirstFrameForEachMediaRequest() {
        val startup = PlaybackStartup()
        val id = startup.start(10_000)
        assertEquals(475L, startup.firstFrame(id, 10_475))
        assertNull(startup.firstFrame(id, 10_500))
    }

    @Test fun ignoresFramesFromReplacedRequestsAndEarlierTimestamps() {
        val startup = PlaybackStartup()
        val oldId = startup.start(20_000)
        val newId = startup.start(20_500)
        assertNotEquals(oldId, newId)
        assertNull(startup.firstFrame(oldId, 20_700))
        assertNull(startup.firstFrame(newId, 20_499))
        assertEquals(0L, startup.firstFrame(newId, 20_500))
    }

    @Test fun cancelledAttemptsDoNotRecordALateFrame() {
        val startup = PlaybackStartup()
        val cancelledId = startup.start(30_000)
        startup.cancel()
        assertNull(startup.firstFrame(cancelledId, 30_600))
    }
}
