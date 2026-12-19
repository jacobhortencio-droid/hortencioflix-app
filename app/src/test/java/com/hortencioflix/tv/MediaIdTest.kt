package com.hortencioflix.tv

import com.hortencioflix.tv.data.MediaId
import com.hortencioflix.tv.data.RokuSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaIdTest {
    private val acctA = "a1b2c3d4e5f6"
    private val acctB = "f6e5d4c3b2a1"

    @Test
    fun parsesStremioMovieAndEpisode() {
        val movie = MediaId.parse("tt1234567")
        assertTrue(movie is MediaId.StremioMovie)
        assertTrue(movie.isMovie)
        assertTrue(movie.isFinishedMovieId)
        assertFalse(movie.isEpisode)
        assertEquals("", movie.episodeLabel)
        assertEquals("tt1234567", movie.canonical())

        val ep = MediaId.parse("tt1234567:2:5")
        assertTrue(ep is MediaId.StremioEpisode)
        assertTrue(ep.isEpisode)
        assertFalse(ep.isFinishedMovieId)
        assertEquals("T2 E5", ep.episodeLabel)
        assertEquals("tt1234567:2:5", ep.canonical())
    }

    @Test
    fun parsesXtreamLegacyAndScopedWithoutMisclassifyingMovies() {
        val xtvLegacy = MediaId.parse("xtv:42:mp4")
        assertTrue(xtvLegacy is MediaId.XtreamMovie)
        assertTrue(xtvLegacy.isMovie)
        assertTrue(xtvLegacy.isFinishedMovieId)
        assertFalse(xtvLegacy.isEpisode)
        assertEquals("", xtvLegacy.episodeLabel)

        val xtvScoped = MediaId.parse("xtv:$acctA:42:mp4")
        assertTrue(xtvScoped is MediaId.XtreamMovie)
        assertEquals(acctA, (xtvScoped as MediaId.XtreamMovie).accountKey)
        assertTrue(xtvScoped.isFinishedMovieId)
        assertFalse(xtvScoped.isEpisode)
        assertEquals("", xtvScoped.episodeLabel)

        val xtsScoped = MediaId.parse("xts:$acctA:99")
        assertTrue(xtsScoped is MediaId.XtreamSeries)
        assertFalse(xtsScoped.isFinishedMovieId)

        val xteScoped = MediaId.parse("xte:$acctA:555:mkv")
        assertTrue(xteScoped is MediaId.XtreamEpisode)
        assertTrue(xteScoped.isEpisode)
        assertFalse(xteScoped.isFinishedMovieId)
        assertEquals("", xteScoped.episodeLabel)
    }

    @Test
    fun m3uAndIptvIdsAreOpaqueAndNeverLeakCredentials() {
        val secretUrl = "https://provider.example/get.php?username=alice&password=supersecret&stream=99"
        val parsedUrl = MediaId.parse(secretUrl)
        assertTrue(parsedUrl is MediaId.IptvOpaque)
        val json = parsedUrl.toWatchedV2Json()!!
        val serialized = json.toString()
        assertFalse("Must never leak URL scheme", serialized.contains("://"))
        assertFalse("Must never leak username", serialized.contains("alice"))
        assertFalse("Must never leak password", serialized.contains("supersecret"))
        assertEquals("m3u", json.getString("k"))
        assertEquals(16, json.getString("h").length)

        // Existing Android iptv:<hex> format is preserved verbatim
        val existing = MediaId.parse("iptv:3f9a1c")
        assertTrue(existing is MediaId.IptvOpaque)
        assertEquals("iptv:3f9a1c", existing.canonical())
        assertEquals("3f9a1c", existing.toWatchedV2Json()!!.getString("h"))
    }

    @Test
    fun rejectsMalformedAndRoundTripsWatchedV2() {
        val bad = MediaId.parse("xtv:bad:account:mp4")
        assertTrue(bad is MediaId.Unknown)
        assertNull(bad.toWatchedV2Json())

        val samples = listOf(
            "tt1234567",
            "tt1234567:2:5",
            "xtv:42:mp4",
            "xtv:$acctA:42:mp4",
            "xts:$acctA:99",
            "xte:$acctA:555:mkv",
            "iptv:3f9a1c"
        )
        for (raw in samples) {
            val parsed = MediaId.parse(raw)
            val json = parsed.toWatchedV2Json()
            assertNotNull("Expected v2 json for $raw", json)
            val restored = MediaId.fromWatchedV2Json(json)
            assertNotNull("Expected v2 restore for $raw", restored)
            assertEquals(parsed.canonical(), restored!!.canonical())
        }
    }

    @Test
    fun legacyMigrationRequiresProvenOwnerAndIsIdempotent() {
        // Already scoped -> Unchanged (idempotent)
        val already = MediaId.migrateLegacyXtream("xtv:$acctA:42:mp4", acctB)
        assertTrue(already is MediaId.MigrationResult.Unchanged)

        // Proven owner -> Migrated safely
        val migrated = MediaId.migrateLegacyXtream("xtv:42:mp4", acctA)
        assertTrue(migrated is MediaId.MigrationResult.Migrated)
        assertEquals("xtv:$acctA:42:mp4", (migrated as MediaId.MigrationResult.Migrated).newId.canonical())

        // Re-running on migrated ID -> Unchanged (idempotent)
        val secondPass = MediaId.migrateLegacyXtream(migrated.newId.canonical(), acctA)
        assertTrue(secondPass is MediaId.MigrationResult.Unchanged)

        // Without proven historical owner -> UnprovenOrigin (never guesses even with 1 active account)
        val unproven = MediaId.migrateLegacyXtream("xtv:42:mp4", null)
        assertTrue(unproven is MediaId.MigrationResult.UnprovenOrigin)
    }

    @Test
    fun rokuSyncParseSnapshotAcceptsV1AndV2Only() {
        assertNotNull(RokuSync.parseSnapshot("""{"app":"hortencioflix-roku","v":1,"ok":true,"progress":[],"watched":[]}"""))
        assertNotNull(RokuSync.parseSnapshot("""{"app":"hortencioflix-roku","v":2,"syncCaps":["watchedV2"],"ok":true,"progress":[],"watched":[],"watchedV2":[]}"""))
        assertNotNull(RokuSync.parseSnapshot("""{"progress":[],"watched":[]}"""))
        assertNull(RokuSync.parseSnapshot("""{"app":"hortencioflix-roku","v":0,"ok":true,"progress":[],"watched":[]}"""))
        assertNull(RokuSync.parseSnapshot("""{"app":"hortencioflix-roku","v":3,"ok":true,"progress":[],"watched":[]}"""))
    }
}
