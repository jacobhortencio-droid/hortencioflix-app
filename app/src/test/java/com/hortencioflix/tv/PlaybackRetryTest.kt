package com.hortencioflix.tv

import com.hortencioflix.tv.data.PlaybackRetry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackRetryTest {
    @Test fun networkBackoffIncreasesAndStopsAfterThreeAttempts() {
        val retry = PlaybackRetry()
        assertEquals(listOf(3_000L, 6_000L, 12_000L), List(retry.limit) { retry.nextDelayMs() })
        assertNull(retry.nextDelayMs())
        assertEquals(3, retry.attempts)
    }

    @Test fun newSourceRestartsTheBudget() {
        val retry = PlaybackRetry()
        repeat(retry.limit) { retry.nextDelayMs() }
        retry.reset()
        assertEquals(0, retry.attempts)
        assertEquals(3_000L, retry.nextDelayMs())
        assertEquals(1, retry.attempts)
    }

    @Test fun shortPlaybackGapsDoNotRenewTheBackoffBudget() {
        val retry = PlaybackRetry()
        assertEquals(3_000L, retry.nextDelayMs())
        retry.onPlayingChanged(true, 4_000L)
        retry.onPlayingChanged(false, 6_000L)
        assertEquals(6_000L, retry.nextDelayMs())
        retry.onPlayingChanged(true, 13_000L)
        retry.onPlayingChanged(false, 19_000L)
        assertEquals(12_000L, retry.nextDelayMs())
        assertNull(retry.nextDelayMs())
    }

    @Test fun eightContinuousSecondsRenewTheBudgetOnceEvenWithDuplicateCallbacks() {
        val retry = PlaybackRetry()
        repeat(retry.limit) { retry.nextDelayMs() }
        retry.onPlayingChanged(true, 24_000L)
        retry.onPlayingChanged(true, 29_000L)
        retry.onPlayingChanged(false, 32_000L)
        assertEquals(3_000L, retry.nextDelayMs())
        retry.onPlayingChanged(false, 33_000L)
        assertEquals(1, retry.attempts)
    }
}
