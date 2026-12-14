package com.hortencioflix.tv.data

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.junit.Assert.*
import org.junit.Test

class CatalogueRevisionTest {
    @Test fun aDelayedAccountResponseCannotReplaceTheNewAccount() {
        val gate = CatalogueRevision()
        val requestA = gate.capture("account-A")
        val waiting = CountDownLatch(1)
        val resume = CountDownLatch(1)
        val finished = java.util.concurrent.CompletableFuture<Boolean>()
        val worker = thread(isDaemon = true) {
            waiting.countDown()
            if (!resume.await(2, TimeUnit.SECONDS)) {
                finished.completeExceptionally(IllegalStateException("Fixture not released"))
            } else {
                finished.complete(gate.accepts(requestA, "account-B"))
            }
        }
        try {
            assertTrue(waiting.await(2, TimeUnit.SECONDS))
            gate.invalidate()
            val requestB = gate.capture("account-B")
            assertTrue(gate.accepts(requestB, "account-B"))
            resume.countDown()
            assertFalse(finished.get(2, TimeUnit.SECONDS))
        } finally {
            resume.countDown()
            worker.join(2000)
        }
    }

    @Test fun switchingAwayAndBackKeepsPreviouslyStartedWorkInvalid() {
        val gate = CatalogueRevision()
        val requestA = gate.capture("A")
        gate.invalidate()
        val requestB = gate.capture("B")
        gate.invalidate()
        assertFalse(gate.accepts(requestA, "A"))
        assertFalse(gate.accepts(requestB, "A"))
        assertTrue(gate.accepts(gate.capture("A"), "A"))
    }

    @Test fun aRemovedAccountOrDifferentPolicyIsRejectedEvenBeforePreferenceListenerRuns() {
        val gate = CatalogueRevision()
        val request = gate.capture("personal:xtream:A")
        assertFalse(gate.accepts(request, "personal:xtream:"))
        assertFalse(gate.accepts(request, "personal:addons"))
        assertFalse(gate.accepts(request, "kid:xtream:A"))
        assertTrue(gate.accepts(request, "personal:xtream:A"))
    }
}
