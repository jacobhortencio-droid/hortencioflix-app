package com.hortencioflix.tv

import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.Xtream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XtreamIsolationTest {
    private val accountA = Xtream.fromListUrl("https://provider-a.example/get.php?username=alice&password=pw1")!!
    private val accountB = Xtream.fromListUrl("https://provider-b.example/get.php?username=bob&password=pw2")!!

    @Test fun accountKeysAreDeterministicAndDistinct() {
        val accountACopy = Xtream.fromListUrl("https://provider-a.example/get.php?username=alice&password=pw1")!!
        assertEquals(accountA.accountKey, accountACopy.accountKey)
        assertNotEquals(accountA.accountKey, accountB.accountKey)
    }

    @Test fun streamForRejectsCrossAccountIdsAndKeepsLegacyCompatibility() {
        val scopedA = "xtv:${accountA.accountKey}:12345:mp4"
        assertNotNull(accountA.streamFor(scopedA))
        assertNull(accountB.streamFor(scopedA))

        val epScopedA = "xte:${accountA.accountKey}:999:mkv"
        assertNotNull(accountA.streamFor(epScopedA))
        assertNull(accountB.streamFor(epScopedA))

        // Legacy 3-part format remains readable
        assertNotNull(accountA.streamFor("xtv:12345:mp4"))
        assertNull(accountA.streamFor("invalid:12345"))
    }

    @Test fun rawSeriesIdRejectsCrossAccountIds() {
        assertEquals("777", accountA.rawSeriesId("xts:${accountA.accountKey}:777"))
        assertNull(accountB.rawSeriesId("xts:${accountA.accountKey}:777"))
        assertEquals("777", accountA.rawSeriesId("xts:777"))
        assertNull(accountA.rawSeriesId("xtv:${accountA.accountKey}:777:mp4"))
    }

    @Test fun secretKeyPolicyCoversDynamicIptvVodAndIptvLists() {
        assertTrue(Prefs.isSecretKey("iptvLists"))
        assertTrue(Prefs.isSecretKey("iptvVod:iptv:abc123"))
        assertTrue(Prefs.isSecretKey("torboxKey"))
        assertFalse(Prefs.isSecretKey("subLang"))
    }
}
