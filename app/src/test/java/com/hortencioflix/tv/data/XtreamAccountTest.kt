package com.hortencioflix.tv.data

import org.junit.Assert.*
import org.junit.Test

class XtreamAccountTest {
    private fun account(host: String = "example.invalid", user: String = "alice", pass: String = "secret"): Xtream =
        requireNotNull(Xtream.fromListUrl("https://$host/get.php?username=$user&password=$pass&type=m3u_plus"))

    @Test fun accountIdentitySeparatesProvidersAndUsers() {
        val a = account()
        assertTrue(a.accountId.matches(Regex("[0-9a-f]{64}")))
        assertNotEquals(a.accountId, account(host = "other.invalid").accountId)
        assertNotEquals(a.accountId, account(user = "bob").accountId)
    }

    @Test fun passwordRotationAndPlaylistOptionsPreserveIdentity() {
        val a = account()
        assertEquals(a.accountId, account(pass = "new-secret").accountId)
        val other = requireNotNull(Xtream.fromListUrl("https://example.invalid/get.php?output=mpegts&password=secret&username=alice"))
        assertEquals(a.accountId, other.accountId)
    }

    @Test fun movieAndEpisodeRouteOnlyToTheirAccount() {
        val a = account()
        val b = account(user = "bob")
        val movie = "xtv:${a.accountId}:123:mp4"
        val episode = "xte:${a.accountId}:123:mkv"
        assertEquals("https://example.invalid/movie/alice/secret/123.mp4", a.streamFor(movie)?.url)
        assertEquals("https://example.invalid/series/alice/secret/123.mkv", a.streamFor(episode)?.url)
        assertNull(b.streamFor(movie))
        assertNull(b.streamFor(episode))
        assertNull(a.streamFor("xts:${a.accountId}:123"))
    }

    @Test fun malformedIdsAndInvalidListUrlsAreRejected() {
        val a = account()
        for (id in listOf("", "xtv", "xtv::mp4", "xtv:123:", "xtv:wrong:123:mp4", "other:123:mp4")) {
            assertNull(id, a.streamFor(id))
        }
        assertNull(Xtream.fromListUrl("https://example.invalid/list.m3u"))
        assertNull(Xtream.fromListUrl("https://example.invalid/get.php?username=alice"))
    }

    @Test fun legacyIdsWorkOnlyInExplicitAccountContext() {
        assertEquals("https://example.invalid/movie/alice/secret/123.mp4", account().streamFor("xtv:123:mp4")?.url)
    }
}
