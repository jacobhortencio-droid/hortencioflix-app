package com.hortencioflix.tv

import com.hortencioflix.tv.data.Epg
import com.hortencioflix.tv.data.XtreamGuide
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class XtreamGuideTest {
    private fun row(start: Any, end: Any, title: String) = JSONObject()
        .put("start_timestamp", start).put("stop_timestamp", end).put("title", title)
    private fun guide(vararg items: Any) = JSONObject().put("epg_listings", JSONArray(items.toList()))

    @Test fun sortsDeduplicatesAndRejectsInvalidTimes() {
        val now = 1_798_779_630_000L
        val current = row("1798779601", 1798779631, "Rmlyc3Q=")
        val future = row(1798779631, "1798780001", "TGF0ZQ==")
        val result = XtreamGuide.parse(guide(future, current, current,
            row(1798779631, 1798779631, "Zero"),
            row("1798779601junk", 1798779631, "Invalid"),
            row(1798779500, 1798779600, "Expired"), "bad-listing"), now)!!
        assertEquals(listOf("First", "Late"), result.map { it.title })
        assertEquals("First", Epg.nowNext(result, now).first?.title)
        assertEquals("Late", Epg.nowNext(result, now).second?.title)
        assertEquals("Late", Epg.nowNext(result, 1_798_779_631_000L).first?.title)
    }

    @Test fun supportsPlainUtf8AndCanonicalBase64WithoutDecodingGarbage() {
        assertEquals("Notícias", XtreamGuide.text("Tm90w61jaWFz", 512))
        assertEquals("News", XtreamGuide.text("News", 512))
        assertEquals("TV ao vivo", XtreamGuide.text("TV ao vivo", 512))
        assertEquals("AAAA", XtreamGuide.text("AAAA", 512))
        assertEquals("Long", XtreamGuide.text("Long title", 4))
        assertEquals("", XtreamGuide.text("x".repeat(8193), 512))
    }

    @Test fun distinguishesMalformedEmptyAndOversizedReplies() {
        assertNull(XtreamGuide.parse(JSONObject(), 0))
        assertNull(XtreamGuide.parse(JSONObject().put("epg_listings", "bad"), 0))
        assertTrue(XtreamGuide.parse(guide(), 0)!!.isEmpty())
        assertNull(XtreamGuide.parse(guide(*Array(257) { row(10, 20, "TV") }), 0))
        val rows = (1..20).reversed().map { row(it * 10, it * 10 + 9, "Programme $it") }
        assertEquals(8, XtreamGuide.parse(guide(*rows.toTypedArray()), 0)!!.size)
        assertEquals(10_000L, XtreamGuide.parse(guide(*rows.toTypedArray()), 0)!!.first().start)
    }

    @Test fun rejectsFractionalOverflowAndUnknownEpochs() {
        for (value in listOf("1.5", 1.5, "-1", "0", "1798779631x", "9999999999", true)) {
            assertNull(XtreamGuide.epoch(value))
        }
        assertEquals(1_798_779_631_000L, XtreamGuide.epoch(1798779631))
    }
}
