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

    @Test fun newPlaybackOrSuccessfulRecoveryRestartsTheBudget() {
        val retry = PlaybackRetry()
        repeat(retry.limit) { retry.nextDelayMs() }
        retry.reset()
        assertEquals(0, retry.attempts)
        assertEquals(3_000L, retry.nextDelayMs())
        assertEquals(1, retry.attempts)
    }
}
