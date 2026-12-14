package com.hortencioflix.tv.ui

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.hortencioflix.tv.R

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
