package com.hortencioflix.tv

import com.hortencioflix.tv.data.Epg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class EpgTest {
    @Test fun xmltvUsesUtcWithoutZoneAndAcceptsMinutePrecision() {
        val expected = Instant.parse("2026-12-12T21:30:00Z").toEpochMilli()
        assertEquals(expected, Epg.parseTime("20261212213000"))
        assertEquals(expected, Epg.parseTime("202612122130 GMT"))
        assertEquals(expected, Epg.parseTime("202612122230 +0100"))
        assertEquals(expected, Epg.parseTime("20261212163000 -05:00"))
        assertEquals(expected, Epg.parseTime("202612122230 BST"))
    }

    @Test fun explicitOffsetsDistinguishTheRepeatedHourAtTheDstBoundary() {
        assertEquals(Instant.parse("2026-10-25T00:30:00Z").toEpochMilli(), Epg.parseTime("20261025013000 +0100"))
        assertEquals(Instant.parse("2026-10-25T01:30:00Z").toEpochMilli(), Epg.parseTime("20261025013000 +0000"))
    }

    @Test fun invalidDatesAndUnknownOffsetsAreRejected() {
        assertNull(Epg.parseTime("20260231090000 +0000"))
        assertNull(Epg.parseTime("20261212213000 +0060"))
        assertNull(Epg.parseTime("20261212213000 +0000 junk"))
        assertNull(Epg.parseTime("20261212213000 CST"))
        assertNull(Epg.parseTime("202612"))
    }

    @Test fun nextProgrammeIsFutureEvenWithOverlapsAndGaps() {
        val live = Epg.Prog(100, 500, "Emissão atual")
        val overlap = Epg.Prog(200, 400, "Emissão simultânea")
        val next = Epg.Prog(800, 900, "Notícias")
        val schedule = listOf(live, overlap, next)
        assertEquals(live to next, Epg.nowNext(schedule, 300))
        assertEquals(null to next, Epg.nowNext(schedule, 500))
        assertEquals(next to null, Epg.nowNext(schedule, 800))
        assertEquals(null to null, Epg.nowNext(schedule, 900))
    }
}
