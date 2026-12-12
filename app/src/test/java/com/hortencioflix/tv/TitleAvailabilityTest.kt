package com.hortencioflix.tv

import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.Addons.StreamLookup
import com.hortencioflix.tv.data.StreamItem
import com.hortencioflix.tv.ui.TitleAvailability
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class TitleAvailabilityTest {
    @Test fun metadataOnlyCatalogueNeedsASeparateStreamLookup() {
        val catalogue = JSONObject("""{"metas":[{"id":"demo:film","type":"movie","name":"Filme de teste"}]}""")
        val title = Addons.metas(catalogue).single()

        val lookup = StreamLookup(emptyList())
        assertEquals(TitleAvailability.UNVERIFIED, TitleAvailability.forVideo(title.id, "", null, lookup))
        assertEquals(TitleAvailability.CHECKING, TitleAvailability.forVideo(title.id, "", title.id, lookup))
        assertEquals(TitleAvailability.NO_SOURCES, TitleAvailability.forVideo(title.id, title.id, null, lookup))
    }

    @Test fun readyStreamEnablesPlaybackOnlyAfterCheckingItsVideo() {
        val lookup = StreamLookup(listOf(directStream))

        assertEquals(TitleAvailability.READY, TitleAvailability.forVideo("demo:2", "demo:2", null, lookup))
        assertEquals(TitleAvailability.UNVERIFIED, TitleAvailability.forVideo("demo:3", "demo:2", null, lookup))
        assertEquals(TitleAvailability.CHECKING, TitleAvailability.forVideo("demo:2", "demo:2", "demo:2", lookup))
    }

    @Test fun pendingStreamsRemainOptions() {
        val lookup = StreamLookup(listOf(directStream.copy(cached = false)))

        assertEquals(TitleAvailability.OPTIONS, TitleAvailability.forVideo("demo:film", "demo:film", null, lookup))
    }

    @Test fun incompleteLookupDoesNotRuleOutSources() {
        val lookup = StreamLookup(emptyList(), incomplete = true)

        assertEquals(TitleAvailability.LOOKUP_FAILED, TitleAvailability.forVideo("demo:film", "demo:film", null, lookup))
    }

    @Test fun partialLookupKeepsKnownReadyStreamsAvailable() {
        val lookup = StreamLookup(listOf(directStream), incomplete = true)

        assertEquals(TitleAvailability.READY, TitleAvailability.forVideo("demo:film", "demo:film", null, lookup))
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
