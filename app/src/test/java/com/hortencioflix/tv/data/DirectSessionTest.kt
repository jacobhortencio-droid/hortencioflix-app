package com.hortencioflix.tv.data

import org.junit.Assert.*
import org.junit.Test

class DirectSessionTest {
    @Test fun allProviderIdsAreRecognized() {
        for (id in listOf("xtv:123:mp4", "xts:123", "xte:123:mkv", "iptv:abc", "m3u:abc:def"))
            assertTrue(id, Session.isDirectId(id))
        assertFalse(Session.isDirectId("tt1234567"))
        assertFalse(Session.isDirectId("stremio:movie:tt1234567"))
    }

    @Test fun vodAndLiveTransitionsResetProviderState() {
        Session.directStream = { null }
        Session.autoPick = true
        Session.vod(MetaItem("m3u:a:b", "movie", "Example", ""), "m3u:a:b", emptyList(), 0, emptyList(), emptyList(), 0)
        assertTrue(Session.isDirectVod)
        assertNull(Session.directStream)
        assertFalse(Session.autoPick)
        Session.directStream = { null }
        Session.autoPick = true
        Session.live(emptyList(), 0)
        assertFalse(Session.isDirectVod)
        assertNull(Session.directStream)
        assertFalse(Session.autoPick)
        assertEquals("", Session.videoId)
    }
}
