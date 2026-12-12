package com.hortencioflix.tv

import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.StreamItem
import com.hortencioflix.tv.ui.TitleAvailability
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class TitleAvailabilityTest {
    @Test fun metadataOnlyCatalogueNeedsASeparateStreamLookup() {
        val catalogue = JSONObject("""{"metas":[{"id":"demo:film","type":"movie","name":"Filme de teste"}]}""")
        val title = Addons.metas(catalogue).single()

        assertEquals(TitleAvailability.UNVERIFIED, TitleAvailability.forVideo(title.id, "", null, emptyList()))
        assertEquals(TitleAvailability.CHECKING, TitleAvailability.forVideo(title.id, "", title.id, emptyList()))
        assertEquals(TitleAvailability.NO_SOURCES, TitleAvailability.forVideo(title.id, title.id, null, emptyList()))
    }

    @Test fun readyStreamEnablesPlaybackOnlyAfterCheckingItsVideo() {
        val streams = listOf(directStream)

        assertEquals(TitleAvailability.READY, TitleAvailability.forVideo("demo:2", "demo:2", null, streams))
        assertEquals(TitleAvailability.UNVERIFIED, TitleAvailability.forVideo("demo:3", "demo:2", null, streams))
        assertEquals(TitleAvailability.CHECKING, TitleAvailability.forVideo("demo:2", "demo:2", "demo:2", streams))
    }

    @Test fun pendingStreamsRemainOptions() {
        val streams = listOf(directStream.copy(cached = false))

        assertEquals(TitleAvailability.OPTIONS, TitleAvailability.forVideo("demo:film", "demo:film", null, streams))
    }

    private val directStream = StreamItem(
        addon = "Fixture",
        name = "Vídeo de teste",
        title = "720p",
        url = "https://example.invalid/fixture.mp4",
        filename = "fixture.mp4",
        headers = emptyMap(),
        quality = 720,
        cached = true,
        risky = false,
    )
}
