package com.hortencioflix.tv.data

import java.util.concurrent.atomic.AtomicLong

/** Request snapshots distinguish A → B → A from a catalogue that never changed. */
internal class CatalogueRevision {
    data class Ticket(val scope: String, val revision: Long)

    private val epoch = AtomicLong()
    val current: Long get() = epoch.get()
    fun invalidate() { epoch.incrementAndGet() }
    fun capture(scope: String) = Ticket(scope, current)
    fun accepts(ticket: Ticket, actualScope: String): Boolean =
        ticket.revision == current && ticket.scope == actualScope
}
