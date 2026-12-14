package com.hortencioflix.tv.data

/** Pure catalog policy, independent of Android preferences and network access. */
internal object VodPolicy {
    fun selectedAccountAllows(account: String, selection: String): Boolean =
        selection.isEmpty() || selection == account

    fun allows(type: String, mode: String, provider: String, kids: Boolean): Boolean {
        if (kids) return provider == "addons"
        if (provider !in setOf("xtream", "m3u", "addons")) return false
        if (type != "movie" && type != "series") return provider == "addons" && mode != "xtream" && mode != "m3u"
        return when (mode) {
            "xtream", "m3u", "addons" -> mode == provider
            else -> true
        }
    }
}
