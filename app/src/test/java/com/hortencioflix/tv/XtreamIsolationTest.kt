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

    @Test fun accountIdentityContractForRokuPreservesExistingAndroidKeys() {
        val vectors = mapOf(
            "https://provider-a.example/get.php?username=alice&password=one" to "ba2bc1114c78",
            "https://PROVIDER-A.example:443/Portal/get.php?username=alice%2B1&password=two" to "e8c3a8750500",
            "http://provider-a.example:8080/Portal//get.php?username=alice+1&password=three" to "ed4d6e40f19a",
            "https://provider-a.example/get.php?username=alice%20&password=four" to "8f07278bdde6"
        )
        for ((url, expected) in vectors) {
            assertEquals(expected, Xtream.fromListUrl(url)?.accountKey)
        }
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
