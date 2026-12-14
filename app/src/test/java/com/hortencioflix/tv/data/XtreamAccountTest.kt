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

    @Test fun emptyCredentialsAndInvalidLiveIdsAreRejected() {
        assertNull(Xtream.fromListUrl("https://example.invalid/get.php?username=&password=secret"))
        assertNull(Xtream.fromListUrl("https://example.invalid/get.php?username=alice&password="))
        assertNull(Xtream.fromLiveUrl("https://example.invalid/live/alice//123.ts"))
        assertNull(Xtream.fromLiveUrl("https://example.invalid/live/alice/secret/not-an-id.ts"))
        val live = requireNotNull(Xtream.fromLiveUrl("https://example.invalid/live/alice/secret/123.ts"))
        assertEquals("123", live.second)
    }

    @Test fun invalidMediaIdentifiersCannotReachPlayback() {
        val a = account()
        for (id in listOf("xtv:../123:mp4", "xtv:abc:mp4", "xtv:123:../mp4", "xtv:123:mp4?token=x",
            "xtv:123456789012345678901234567890123:mp4", "xte:123:abcdefghijklmnopq")) {
            assertNull(id, a.streamFor(id))
        }
        assertNotNull(a.streamFor("xtv:123:MP4"))
        assertNotNull(a.streamFor("xte:123:mkv"))
    }

    @Test fun catalogCacheRejectsMalformedAndCrossTypeIds() {
        assertTrue(XtreamCatalog.validItemId("xtv:123:mp4", true))
        assertTrue(XtreamCatalog.validItemId("xts:123", false))
        assertFalse(XtreamCatalog.validItemId("xtv:123:mp4", false))
        assertFalse(XtreamCatalog.validItemId("xts:123", true))
        for (id in listOf("xtv:abc:mp4", "xtv:123:../mp4", "xtv:123:", "xtv:123:mp4:extra")) {
            assertFalse(id, XtreamCatalog.validItemId(id, true))
        }
        assertFalse(XtreamCatalog.validItemId("xts:../123", false))
        assertFalse(XtreamCatalog.validItemId("xts:123:extra", false))
    }

    @Test fun legacyIdsWorkOnlyInExplicitAccountContext() {
        assertEquals("https://example.invalid/movie/alice/secret/123.mp4", account().streamFor("xtv:123:mp4")?.url)
    }
    @Test fun acceptsGroupedAndFlatEpisodesWithoutCrossingAccounts() {
        val a = account()
        val b = account(user = "bob")
        val grouped = org.json.JSONObject("""{"episodes":{"2":[{"id":42,"episode_num":4,"title":"Fourth"},{"id":41,"episode_num":1,"title":"First"}],"0":[{"id":"30","episode_num":1,"title":"Special"}]}}""")
        val flat = org.json.JSONObject("""{"episodes":[{"id":42,"season":2,"episode":4,"title":"Fourth"},{"id":42,"season":2,"episode":4},{"id":"invalid","season":2,"episode":1}]}""")
        val sorted = a.parseEpisodes(grouped)
        assertEquals(listOf("Special", "First", "Fourth"), sorted.map { it.name })
        val other = b.parseEpisodes(flat).single()
        assertEquals(2, other.season)
        assertEquals(4, other.episode)
        assertNotEquals(sorted.last().id, other.id)
        assertNull(a.streamFor(other.id))
        assertTrue(b.streamFor(other.id)!!.url.contains("/series/bob/"))
    }

    @Test fun episodeLookupSeparatesEmptyFromInvalidResponse() {
        val a = account()
        assertTrue(a.parseEpisodes(org.json.JSONObject("""{"episodes":[]}""")).isEmpty())
        assertThrows(java.io.IOException::class.java) {
            a.parseEpisodes(org.json.JSONObject("""{"message":"unavailable"}"""))
        }
    }

}
