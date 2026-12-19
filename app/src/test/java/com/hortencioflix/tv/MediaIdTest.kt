package com.hortencioflix.tv

import com.hortencioflix.tv.data.MediaId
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
            "https://example.com/live/ch1.m3u8"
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
    fun legacyMigrationIsIdempotentAndRejectsAmbiguity() {
        // Already scoped -> Unchanged (idempotent)
        val already = MediaId.migrateLegacyXtream("xtv:$acctA:42:mp4", setOf(acctA, acctB))
        assertTrue(already is MediaId.MigrationResult.Unchanged)

        // Single active account -> Migrated safely
        val migrated = MediaId.migrateLegacyXtream("xtv:42:mp4", setOf(acctA))
        assertTrue(migrated is MediaId.MigrationResult.Migrated)
        assertEquals("xtv:$acctA:42:mp4", (migrated as MediaId.MigrationResult.Migrated).newId.canonical())

        // Re-running on migrated ID -> Unchanged (idempotent)
        val secondPass = MediaId.migrateLegacyXtream(migrated.newId.canonical(), setOf(acctA))
        assertTrue(secondPass is MediaId.MigrationResult.Unchanged)

        // Multiple accounts -> Ambiguous (never guesses)
        val ambiguous = MediaId.migrateLegacyXtream("xtv:42:mp4", setOf(acctA, acctB))
        assertTrue(ambiguous is MediaId.MigrationResult.Ambiguous)

        // Zero accounts -> Ambiguous
        val noAcct = MediaId.migrateLegacyXtream("xte:555:mkv", emptySet())
        assertTrue(noAcct is MediaId.MigrationResult.Ambiguous)
    }
}
