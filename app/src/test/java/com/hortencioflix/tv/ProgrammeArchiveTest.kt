package com.hortencioflix.tv

import com.hortencioflix.tv.data.Iptv
import com.hortencioflix.tv.data.ProgrammeArchive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProgrammeArchiveTest {
    private val template = "https://archive.example/channel?start={utc}&end={utcend}&seconds={duration}"

    @Test fun buildsTheDeclaredRecordingUrlUsingUtcSeconds() {
        val archive = ProgrammeArchive.fromPlaylist("default", "2", template)!!
        assertEquals("https://archive.example/channel?start=600&end=900&seconds=300", archive.urlFor(600_000, 900_000, 900_000))
    }

    @Test fun requiresACompletedProgrammeInsideTheProviderWindow() {
        val archive = ProgrammeArchive.fromPlaylist("default", "1", template)!!
        assertNull(archive.urlFor(600_000, 900_000, 700_000))
        assertNull(archive.urlFor(700_000, 600_000, 900_000))
        assertNull(archive.urlFor(600_000, 900_000, 87_000_001))
        assertNotNull(archive.urlFor(600_000, 900_000, 87_000_000))
    }

    @Test fun ignoresUnsupportedOrIncompleteDeclarations() {
        assertNull(ProgrammeArchive.fromPlaylist("append", "2", template))
        assertNull(ProgrammeArchive.fromPlaylist("default", "", template))
        assertNull(ProgrammeArchive.fromPlaylist("default", "2", "file:///tmp/{utc}/{duration}"))
        assertNull(ProgrammeArchive.fromPlaylist("default", "2", "https:archive.example/{utc}/{duration}"))
        assertNull(ProgrammeArchive.fromPlaylist("default", "2", "https://archive.example/{utc}/{other}"))
        assertNull(ProgrammeArchive.fromPlaylist("default", "2", "https://archive.example/{utc}/{duration}/{other}"))
    }

    @Test fun keepsTheRecordingDeclarationOnTheIndividualChannel() {
        val playlist = Iptv.parse("""
            #EXTM3U
            #EXTINF:-1 catchup="default" catchup-days="2" catchup-source="$template",Archive
            https://stream.example/one.m3u8
            #EXTINF:-1,Live only
            https://stream.example/two.m3u8
        """.trimIndent())
        val channels = playlist.groups.single().channels
        assertNotNull(channels.first().archive)
        assertNull(channels.last().archive)
    }
}
