package com.hortencioflix.tv.ui

import android.view.View
import android.widget.TextView
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.Prefs

internal fun View.bindCatalogueScope() {
    val strip = findViewById<View>(R.id.catalogue_scope_strip) ?: return
    val movie = Addons.vodSource("movie")
    val series = Addons.vodSource("series")
    if (Prefs.isKids || movie == "hybrid" && series == "hybrid") {
        strip.visibility = View.GONE
        return
    }
    fun label(mode: String) = context.getString(when (mode) {
        "xtream" -> R.string.catalogue_mode_xtream
        "m3u" -> R.string.catalogue_mode_m3u
        "addons" -> R.string.catalogue_mode_addons
        else -> R.string.catalogue_mode_hybrid
    })
    val sourceLabel = if (movie != series) {
        context.getString(R.string.catalogue_modes_by_type, label(movie), label(series))
    } else if (movie == "xtream") {
        val name = Addons.xtreamSources().singleOrNull()?.first?.name?.trim().orEmpty()
        when {
            Addons.selectedXtreamMissing() -> context.getString(R.string.catalogue_xtream_removed_label)
            name.isNotEmpty() -> context.getString(R.string.catalogue_named_xtream, name)
            else -> label(movie)
        }
    } else label(movie)
    strip.findViewById<TextView>(R.id.catalogue_scope_name).text = sourceLabel
    strip.findViewById<View>(R.id.catalogue_scope_change).setOnClickListener {
        SettingsActivity.openCatalogue(it.context)
    }
    strip.visibility = View.VISIBLE
}
