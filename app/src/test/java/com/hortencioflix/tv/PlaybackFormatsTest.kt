package com.hortencioflix.tv

import com.hortencioflix.tv.data.hasHlsPlaylistPath
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackFormatsTest {
    @Test fun detectsTheActivePlaylistBeforeItsParameters() {
        assertTrue(hasHlsPlaylistPath("https://media.example/live/index.M3U8?token=fixture#player"))
        assertTrue(hasHlsPlaylistPath("http://media.example/index.m3u8"))
    }

    @Test fun ignoresAnHlsSuffixInTheHostOrParameters() {
        assertFalse(hasHlsPlaylistPath("https://media.example/index.mp4?referer=index.m3u8"))
        assertFalse(hasHlsPlaylistPath("https://media.example/index#not-an-index.m3u8"))
        assertFalse(hasHlsPlaylistPath("https://fake.m3u8"))
        assertFalse(hasHlsPlaylistPath(""))
    }
}
