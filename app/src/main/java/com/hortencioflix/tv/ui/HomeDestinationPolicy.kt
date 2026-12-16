package com.hortencioflix.tv.ui

import com.hortencioflix.tv.data.VodPolicy

/** The destination must obey the same per-type policy as the visible catalogue. */
internal object HomeDestinationPolicy {
    fun providers(type: String, mode: String, kids: Boolean, available: Set<String>): List<String> {
        if (type != "movie" && type != "series") return emptyList()
        return listOf("addons", "xtream", "m3u").filter {
            it in available && VodPolicy.allows(type, mode, it, kids)
        }
    }
}
