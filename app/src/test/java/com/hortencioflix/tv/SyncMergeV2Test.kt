package com.hortencioflix.tv

import com.hortencioflix.tv.data.SyncMerge
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncMergeV2Test {
    private val acctA = "a1b2c3d4e5f6"
    private val acctB = "f6e5d4c3b2a1"

    @Test
    fun olderRokuWithoutV2DoesNotWipeLocalXtreamHistory() {
        val local = listOf("tt100:1:1", "xtv:$acctA:42:mp4", "xte:$acctB:77:mkv")
        val remoteLegacy = JSONArray().put(JSONObject().put("m", "tt100").put("e", "1:2"))
        val remoteHeader = JSONObject().put("v", 1)

        assertFalse(SyncMerge.supportsWatchedV2(remoteHeader))

        val merged = SyncMerge.mergeWatched(
            localIds = local,
            remoteLegacy = remoteLegacy,
            remoteV2 = null,
            remoteSupportsV2 = false
        )

        // Preserves local Xtream IDs even though old Roku omitted watchedV2
        assertTrue(merged.allIds.contains("xtv:$acctA:42:mp4"))
        assertTrue(merged.allIds.contains("xte:$acctB:77:mkv"))
        assertTrue(merged.allIds.contains("tt100:1:1"))
        assertTrue(merged.allIds.contains("tt100:1:2"))

        // Does NOT send watchedV2 to older Roku
        assertNull(merged.v2ToSend)

        // Legacy watched contains ONLY Stremio episodes (no Xtream pollution)
        assertEquals(1, merged.legacyToSend.length())
        assertEquals("tt100", merged.legacyToSend.getJSONObject(0).getString("m"))
    }

    @Test
    fun bidirectionalV2SyncMergesBothAccountsWithoutCollision() {
        val local = listOf("xtv:$acctA:42:mp4", "tt200:1:1")
        val remoteLegacy = JSONArray().put(JSONObject().put("m", "tt200").put("e", "1:2"))
        val remoteV2 = JSONArray()
            .put(JSONObject().put("k", "xtream_movie").put("a", acctB).put("id", "42").put("ext", "mp4"))
        val remoteHeader = JSONObject().put("v", 2).put("syncCaps", JSONArray().put("watchedV2"))

        assertTrue(SyncMerge.supportsWatchedV2(remoteHeader))

        val merged = SyncMerge.mergeWatched(
            localIds = local,
            remoteLegacy = remoteLegacy,
            remoteV2 = remoteV2,
            remoteSupportsV2 = true
        )

        assertTrue(merged.allIds.contains("xtv:$acctA:42:mp4"))
        assertTrue(merged.allIds.contains("xtv:$acctB:42:mp4"))
        assertTrue(merged.allIds.contains("tt200:1:1"))
        assertTrue(merged.allIds.contains("tt200:1:2"))
        assertNotNull(merged.v2ToSend)
        assertEquals(4, merged.v2ToSend!!.length())
    }

    @Test
    fun finishedIdIncludesXtreamMoviesAndExcludesEpisodes() {
        assertTrue(SyncMerge.isFinishedId("tt1234567"))
        assertTrue(SyncMerge.isFinishedId("xtv:42:mp4"))
        assertTrue(SyncMerge.isFinishedId("xtv:$acctA:42:mp4"))
        assertFalse(SyncMerge.isFinishedId("tt1234567:1:2"))
        assertFalse(SyncMerge.isFinishedId("xte:$acctA:77:mkv"))
        assertFalse(SyncMerge.isFinishedId("xts:$acctA:99"))
    }
}
