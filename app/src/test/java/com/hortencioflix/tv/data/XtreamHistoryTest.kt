package com.hortencioflix.tv.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class XtreamHistoryTest {
    private val url = "https://Example.test:443/path/get.php?username=alice&password=secret&type=m3u_plus"
    private val account = "a".repeat(64)
    private val local = "b".repeat(64)
    private val accounts = mapOf(local to account)
    private val movie = "xtv:$local:91:mp4"
    private val series = "xts:$local:72"
    private val episode = "xte:$local:103:mp4"

    @Test fun identityIsStableAndRejectsAmbiguity() {
        assertEquals("hf-xtream-history-v1:https://example.test/path\nalice", XtreamHistory.identity(url))
        assertEquals(XtreamHistory.key(url), XtreamHistory.key(url.replace("secret", "new")))
        assertNotEquals(XtreamHistory.key(url), XtreamHistory.key(url.replace("alice", "Alice")))
        assertNull(XtreamHistory.key(url + "&username=bob"))
        assertNull(XtreamHistory.key(url.replace("alice", "al%69ce")))
        assertNull(XtreamHistory.key(url.replace("443", "0443")))
        assertNull(XtreamHistory.key(url.replace("Example.test", "127.1")))
        assertNull(XtreamHistory.key(url.replace("/path", "/../path")))
    }

    @Test fun onlyScopedTitlesAndExactEpisodesAreAccepted() {
        val r = XtreamHistory.make(series, episode, accounts, 70, 1000, 100, "r", "Series")!!
        assertEquals(series to episode, XtreamHistory.nativeIds(r, accounts))
        assertEquals(70L, XtreamHistory.resume(JSONArray().put(r), accounts, episode, series))
        assertEquals(0L, XtreamHistory.resume(JSONArray().put(r), accounts, "xte:$local:104:mp4", series))
        assertNull(XtreamHistory.make(series, "xte:cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc:103:mp4", accounts, 70, 1000, 100, "r", "Series"))
        assertNull(XtreamHistory.make("xtv:91:mp4", "xtv:91:mp4", accounts, 70, 1000, 100, "r", "Film"))
        assertFalse(r.toString().contains("secret"))
    }

    @Test fun mergeIsBoundedAndCompletionAndHideWinEqualTimestamp() {
        val resume = XtreamHistory.make(movie, movie, accounts, 80, 1000, 100, "r", "Film")!!
        val done = XtreamHistory.make(movie, movie, accounts, 990, 1000, 100, "d", "Film")!!
        val merged = XtreamHistory.merge(JSONArray().put(resume), JSONArray().put(done))
        assertEquals("d", merged.getJSONObject(0).getString("s"))
        assertEquals(merged.toString(), XtreamHistory.merge(JSONArray().put(done), JSONArray().put(resume)).toString())
        val hidden = XtreamHistory.hide(merged, movie, accounts, 101)
        assertEquals("h", hidden.getJSONObject(0).getString("s"))
        val newer = XtreamHistory.make(movie, movie, accounts, 40, 1000, 102, "r", "Film")!!
        assertEquals("r", XtreamHistory.merge(hidden, JSONArray().put(newer)).getJSONObject(0).getString("s"))
        assertEquals(0, XtreamHistory.merge(hidden, JSONArray(), emptySet()).length())
        val many = JSONArray()
        for (i in 1..20) {
            val id = "xtv:$local:$i:mp4"
            many.put(XtreamHistory.make(id, id, accounts, 40, 100, i.toLong(), "r", "Film"))
        }
        assertEquals(12, XtreamHistory.merge(many, JSONArray()).length())
    }

    @Test fun overlayNeverRecreatesCompletedOrUnconfiguredItems() {
        val localProgress = JSONArray().put(JSONObject().put("m", movie).put("v", movie).put("a", 100).put("n", "Film").put("p", "poster"))
        val done = XtreamHistory.make(movie, movie, accounts, 99, 100, 101, "d", "Film")!!
        assertEquals(0, XtreamHistory.overlay(localProgress, JSONArray().put(done), accounts).length())
        val resume = XtreamHistory.make(movie, movie, accounts, 40, 100, 102, "r", "Film")!!
        assertEquals("poster", XtreamHistory.overlay(localProgress, JSONArray().put(resume), accounts).getJSONObject(0).getString("p"))
        assertEquals(0, XtreamHistory.overlay(JSONArray(), JSONArray().put(resume), emptyMap()).length())
        assertNull(XtreamHistory.clean(JSONObject(resume.toString()).put("t", "40")))
        assertNull(XtreamHistory.clean(JSONObject(resume.toString()).put("d", 0)))
        val sanitized = XtreamHistory.clean(JSONObject(resume.toString()).put("n", "https://secret.test/?password=x").put("url", url))!!
        assertEquals("", sanitized.getString("n"))
        assertFalse(sanitized.has("url"))
        assertEquals(0, XtreamHistory.pruneTerminal(localProgress, JSONArray().put(done), accounts).length())
        assertTrue(XtreamHistory.validSnapshot(JSONArray().put(resume), 102))
        assertFalse(XtreamHistory.validSnapshot(JSONArray().put(resume).put(resume), 102))
        assertFalse(XtreamHistory.validSnapshot(JSONArray().put(JSONObject(resume.toString()).put("a", 10000)), 102))
        val hidden = JSONArray().put(movie).put("tt1")
        val removed = XtreamHistory.hide(JSONArray().put(resume), movie, accounts, 103)
        val replay = XtreamHistory.make(movie, movie, accounts, 60, 100, 104, "r", "Film")!!
        val reconciled = XtreamHistory.reconcileHidden(hidden, removed, JSONArray().put(replay), accounts)
        assertEquals(1, reconciled.length())
        assertEquals("tt1", reconciled.getString(0))
        assertEquals(2, XtreamHistory.reconcileHidden(hidden, JSONArray().put(replay), JSONArray().put(replay), accounts).length())
    }
}
