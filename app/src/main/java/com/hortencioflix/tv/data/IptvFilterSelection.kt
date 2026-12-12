package com.hortencioflix.tv.data

internal object IptvFilterSelection {
    /** An unavailable country suspends the filter, not the saved user preference. */
    fun activeRegion(preferred: String, filterVisible: Boolean, available: Set<String>): String =
        if (filterVisible && preferred in available) preferred else ""

    data class Removal(val clearRemembered: Boolean, val clearScreen: Boolean)

    /** A lista aberta pode ser diferente da última carregada com êxito. */
    fun onListRemoved(removed: String, opening: String, remembered: String, showingFavorites: Boolean): Removal =
        Removal(clearRemembered = removed == remembered, clearScreen = !showingFavorites && removed == opening)
}
