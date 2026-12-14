package com.hortencioflix.tv.ui

internal object SearchContinuity {
    fun filter(value: String?) = when (value) {
        "movie", "series" -> value
        else -> "all"
    }

    data class TitleKey(val type: String, val id: String)
    data class Anchor(
        val scope: String,
        val query: String,
        val filter: String,
        val title: TitleKey,
        val offset: Int,
        val focused: Boolean
    ) {
        fun applies(scope: String, query: String, filter: String) =
            this.scope == scope && this.query == query && this.filter == filter
    }
}
