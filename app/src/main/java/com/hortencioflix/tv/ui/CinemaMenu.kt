package com.hortencioflix.tv.ui

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.Iptv
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.Xtream

/** Text remains independently focusable, including when a larger font requires scrolling. */
internal fun LinearLayout.cinemaTab(label: Int, icon: Int = 0, current: Boolean = false,
                                   action: () -> Unit): TextView {
    val ctx = context
    val tab = TextView(ctx).apply {
        id = View.generateViewId()
        setText(label)
        isClickable = true
        isFocusable = true
        isSelected = current
        gravity = Gravity.CENTER
        typeface = ResourcesCompat.getFont(ctx, R.font.hf_body)
        textSize = if (icon == 0) 14f else 15f
        setTextColor(ContextCompat.getColor(ctx, R.color.cinema_text))
        setBackgroundResource(R.drawable.cinema_tab)
        minHeight = ctx.dp(48)
        val inset = ctx.dp(if (icon == 0) 13 else 8)
        setPadding(inset, ctx.dp(6), inset, ctx.dp(6))
        if (icon != 0) {
            val glyph = ContextCompat.getDrawable(ctx, icon)?.mutate()
            glyph?.setBounds(0, 0, ctx.dp(17), ctx.dp(17))
            glyph?.setTint(ContextCompat.getColor(ctx, R.color.cinema_amber))
            compoundDrawablePadding = ctx.dp(7)
            setCompoundDrawablesRelative(glyph, null, null, null)
        }
        setOnClickListener { action() }
        setOnFocusChangeListener { v, focused ->
            v.animate().cancel()
            val motion = ctx.allowsEditorialMotion()
            val lift = if (focused) -ctx.dp(2).toFloat() else 0f
            if (motion) v.animate().translationY(lift).setDuration(150).start()
            else v.translationY = 0f
        }
    }
    addView(tab, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = ctx.dp(4) })
    return tab
}

/** Shared mobile and TV destination; no provider fallback after a source disappears. */
internal fun Activity.openCinemaDestination(type: String) {
    fun choices(): List<String> {
        val available = mutableSetOf<String>()
        if (Prefs.isKids || Addons.list().isNotEmpty()) available.add("addons")
        if (Addons.xtreamSources().isNotEmpty()) available.add("xtream")
        if (!Prefs.isKids && Iptv.lists().any { Xtream.fromListUrl(it.url) == null }) available.add("m3u")
        return HomeDestinationPolicy.providers(type, Addons.vodSource(type), Prefs.isKids, available)
    }

    val scope = Addons.vodScopeKey()
    val options = choices()
    fun unavailable() = android.widget.Toast.makeText(this,
        R.string.cinema_source_unavailable, android.widget.Toast.LENGTH_LONG).show()
    fun open(provider: String) {
        if (isFinishing || isDestroyed || scope != Addons.vodScopeKey() || provider !in choices()) {
            unavailable()
            return
        }
        when (provider) {
            "addons" -> CatalogActivity.explore(this, type)
            "xtream" -> XtreamActivity.openConfigured(this, type)
            "m3u" -> CatalogActivity.openM3u(this, type)
        }
    }
    when (options.size) {
        0 -> unavailable()
        1 -> open(options[0])
        else -> glassChoice(getString(if (type == "series") R.string.cinema_series_tab else R.string.cinema_movies_tab),
            options.map { getString(when (it) {
                "xtream" -> R.string.cinema_source_xtream
                "m3u" -> R.string.cinema_source_m3u
                else -> R.string.cinema_source_addons
            }) }) { index -> options.getOrNull(index)?.let(::open) }
    }
}
