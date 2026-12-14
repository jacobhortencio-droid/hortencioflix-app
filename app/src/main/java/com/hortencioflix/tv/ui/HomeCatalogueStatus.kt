package com.hortencioflix.tv.ui

internal enum class HomeCatalogueStatus {
    LOADING, READY, SAVED, NO_SOURCES, UNAVAILABLE, REMOVED;

    companion object {
        fun afterLoad(hasFresh: Boolean, hasSaved: Boolean, hasSources: Boolean, removed: Boolean = false) = when {
            removed -> REMOVED
            hasFresh -> READY
            hasSaved -> SAVED
            !hasSources -> NO_SOURCES
            else -> UNAVAILABLE
        }
    }
}
