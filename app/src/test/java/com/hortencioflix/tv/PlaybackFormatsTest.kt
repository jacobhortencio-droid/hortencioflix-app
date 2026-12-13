package com.hortencioflix.tv

import com.hortencioflix.tv.data.hasHlsPlaylistPath
import com.hortencioflix.tv.data.sourceProbeVerdict
import com.hortencioflix.tv.data.drainWarmup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackFormatsTest {
    @Test fun detectsTheActivePlaylistBeforeItsParameters() {
        assertTrue(hasHlsPlaylistPath("https://media.example/live/index.M3U8?token=fixture#player"))
        assertTrue(hasHlsPlaylistPath("http://media.example/index.m3u8"))
    }

    @Test fun smallHlsManifestsAndDirectVideosAreNotWaitingVideos() {
        val playlist = "#EXTM3U\n#EXT-X-VERSION:3\n#EXTINF:10,\nclip.ts"
        val hls = sourceProbeVerdict(206, "Application/Vnd.Apple.Mpegurl; charset=utf-8",
            "https://media.example/play", playlist, 200, "movie", true)
        assertTrue(hls.ok && hls.hls)
        assertTrue(sourceProbeVerdict(200, "text/plain", "https://media.example/a.m3u8?x=1",
            playlist, 200, "series", true).hls)
        assertTrue(sourceProbeVerdict(200, "video/mp4", "https://media.example/short.mp4",
            "", 1024, "movie", false).ok)
        assertFalse(sourceProbeVerdict(200, "video/mp4", "https://media.example/wait.mp4",
            "", 1024, "movie", true).ok)
    }

    @Test fun malformedPlaylistsAndTemporaryErrorsAreNotConfirmed() {
        val bad = sourceProbeVerdict(200, "text/html", "https://media.example/a.m3u8",
            "<html>error</html>", 100, "movie", true)
        assertFalse(bad.ok)
        assertTrue(bad.uncertain)
        assertFalse(sourceProbeVerdict(200, "application/json", "https://media.example/api",
            "", 100, "movie", false).ok)
        assertTrue(sourceProbeVerdict(429, "", "https://media.example/a", "", -1, "movie", true).uncertain)
        assertFalse(sourceProbeVerdict(404, "", "https://media.example/a", "", -1, "movie", true).uncertain)
        assertFalse(sourceProbeVerdict(204, "", "https://media.example/a", "", 0, "movie", false).ok)
    }

    @Test fun warmupCannotReadBeyondTheBudgetEvenIfRangeIsIgnored() {
        val input = java.io.ByteArrayInputStream(ByteArray(600_000))
        assertEquals(262144, drainWarmup(input))
        assertEquals(600_000 - 262144, input.available())
        assertEquals(0, drainWarmup(input, 0))
        assertEquals(10, drainWarmup(java.io.ByteArrayInputStream(ByteArray(10))))
    }

    @Test fun ignoresAnHlsSuffixInTheHostOrParameters() {
        assertFalse(hasHlsPlaylistPath("https://media.example/index.mp4?referer=index.m3u8"))
        assertFalse(hasHlsPlaylistPath("https://media.example/index#not-an-index.m3u8"))
        assertFalse(hasHlsPlaylistPath("https://fake.m3u8"))
        assertFalse(hasHlsPlaylistPath(""))
    }
}
