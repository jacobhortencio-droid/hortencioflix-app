package com.hortencioflix.tv.ui

/** Shared policy for native editorial animations and the short brand reveal. */
internal object CinemaMotionPolicy {
    fun editorialAllowed(reducedMotion: Boolean, touchExploration: Boolean,
                         powerSave: Boolean, systemAnimations: Boolean): Boolean =
        !reducedMotion && !touchExploration && !powerSave && systemAnimations

    fun introAllowed(editorialAllowed: Boolean, introEnabled: Boolean, scale: Float): Boolean =
        editorialAllowed && introEnabled && scale.isFinite() && scale in .01f..1f
}
