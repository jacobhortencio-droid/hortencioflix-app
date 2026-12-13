package com.hortencioflix.tv

import com.hortencioflix.tv.data.shiftSubtitleCues
import com.hortencioflix.tv.data.subtitleUrlIsVtt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SubtitleTimingTest {
    @Test fun preservesProviderUrlsWithAnExtensionInTheQuery() {
        assertTrue(subtitleUrlIsVtt("https://media.example/subtitles?file=dialogue.vtt"))
        assertTrue(subtitleUrlIsVtt("https://media.example/dialogue.VTT?access=fixture"))
        assertFalse(subtitleUrlIsVtt("https://media.example/dialogue.srt?referer=other.vtt"))
    }

    @Test fun shiftsSrtTimestampsWithAsciiDigitsAndPreservesTheDialogue() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))
            val original = "1\r\n00:00:01,000 --> 00:00:03,200\r\nJá são 01:20:30,000.\r\n"
            val expected = "1\r\n00:00:00,000 --> 00:00:01,700\r\nJá são 01:20:30,000.\r\n"
            assertEquals(expected, shiftSubtitleCues(original, -1500))
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test fun shiftsShortWebVttTimestampsAndPreservesCueSettings() {
        val original = "WEBVTT\n\nchapters\n00:59.500 --> 01:03.100 align:start\nCapítulo\n"
        val expected = "WEBVTT\n\nchapters\n00:01:00.500 --> 00:01:04.100 align:start\nCapítulo\n"
        assertEquals(expected, shiftSubtitleCues(original, 1000))
    }
}
