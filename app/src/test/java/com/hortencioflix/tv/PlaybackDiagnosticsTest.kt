package com.hortencioflix.tv

import com.hortencioflix.tv.data.playbackDiagnosticHost
import com.hortencioflix.tv.data.redactPlaybackAddresses
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackDiagnosticsTest {
    @Test fun keepsHostAndDropsUserInfoPathQueryAndFragment() {
        val address = "https://viewer:password@media.example:8443/live/private?token=fixture#session"
        assertEquals("media.example", playbackDiagnosticHost(address))
        assertEquals("HTTP 403 em media.example", redactPlaybackAddresses("HTTP 403 em $address"))
    }

    @Test fun omitsSensitiveLinksWithoutAUsableHost() {
        assertEquals("origem protegida", playbackDiagnosticHost("file:///private/media.mp4"))
        assertEquals("Falhou origem protegida", redactPlaybackAddresses("Falhou magnet:?xt=fixture&tr=tracker"))
    }
}
