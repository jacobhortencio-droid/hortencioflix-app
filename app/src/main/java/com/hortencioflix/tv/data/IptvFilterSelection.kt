package com.hortencioflix.tv.data

internal object IptvFilterSelection {
    /** An unavailable country suspends the filter, not the saved user preference. */
    fun activeRegion(preferred: String, filterVisible: Boolean, available: Set<String>): String =
        if (filterVisible && preferred in available) preferred else ""
}
