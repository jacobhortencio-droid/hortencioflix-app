package com.hortencioflix.tv.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Rect
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import coil.dispose
import coil.load
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.MetaItem
import androidx.leanback.widget.Presenter

/** Home-only presenter. The outer slot never reflows or changes its focus bounds. */
internal class CinemaTvCardPresenter(private val panoramic: Boolean = false) : Presenter() {
    private class Slot(context: Context) : FrameLayout(context) {
        var focusChanged: ((Boolean) -> Unit)? = null
        override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
            super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
            focusChanged?.invoke(gainFocus)
        }
    }

    private class Card(val slot: Slot, private val panoramic: Boolean) : ViewHolder(slot) {
        private val ctx = slot.context
        private val geometry = CinemaCardLayout.resolve(panoramic)
        private val panel = FrameLayout(ctx).apply {
            setBackgroundResource(R.drawable.poster_bg)
            foreground = androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.poster_focus)
            isDuplicateParentStateEnabled = true
            clipToOutline = true
        }
        private val column = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        private val art = FrameLayout(ctx)
        private val fallback = TextView(ctx).apply {
            gravity = Gravity.CENTER
            setPadding(ctx.dp(10), ctx.dp(8), ctx.dp(10), ctx.dp(8))
            maxLines = 4
            ellipsize = TextUtils.TruncateAt.END
            textSize = 13f
            typeface = ResourcesCompat.getFont(ctx, R.font.hf_display)
            setTextColor(ctx.themeColor(R.attr.hfText))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        private val image = ImageView(ctx).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        private val progress = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressDrawable = androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.progress_track)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        private val title = TextView(ctx).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            textSize = 14f
            typeface = ResourcesCompat.getFont(ctx, R.font.hf_display)
            setTextColor(ctx.themeColor(R.attr.hfText))
        }
        private val meta = TextView(ctx).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            textSize = 12f
            setTextColor(ctx.themeColor(R.attr.hfMuted))
        }
        private var animation: ValueAnimator? = null
        private var token = 0L
        private var bound = false

        init {
            val textHeight = geometry.editorialHeight(ctx.resources.configuration.fontScale)
            slot.layoutParams = ViewGroup.LayoutParams(ctx.dp(geometry.slotWidth), ctx.dp(geometry.artHeight + textHeight))
            slot.isFocusable = true
            slot.isClickable = true
            slot.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            slot.addView(panel, FrameLayout.LayoutParams(ctx.dp(geometry.idleWidth), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER))
            panel.addView(column, FrameLayout.LayoutParams(-1, -1))
            column.addView(art, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(geometry.artHeight)))
            art.addView(fallback, FrameLayout.LayoutParams(-1, -1))
            art.addView(image, FrameLayout.LayoutParams(-1, -1))
            art.addView(progress, FrameLayout.LayoutParams(-1, ctx.dp(4), Gravity.BOTTOM))
            column.addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(ctx.dp(8), ctx.dp(6), ctx.dp(8), ctx.dp(6))
                gravity = Gravity.CENTER_VERTICAL
                addView(title, LinearLayout.LayoutParams(-1, -2))
                addView(meta, LinearLayout.LayoutParams(-1, -2))
            }, LinearLayout.LayoutParams(-1, 0, 1f))
            slot.focusChanged = { focused -> renderFocus(focused, bound) }
        }

        private fun setWidth(width: Int) {
            if (panel.layoutParams.width == width) return
            panel.layoutParams = panel.layoutParams.apply { this.width = width }
        }

        fun renderFocus(focused: Boolean, animate: Boolean) {
            animation?.cancel()
            animation = null
            val target = ctx.dp(geometry.width(focused))
            title.setTextColor(ctx.themeColor(if (focused) R.attr.hfFocus else R.attr.hfText))
            if (panel.layoutParams.width == target || !animate || !slot.isAttachedToWindow || !ctx.allowsEditorialMotion()) {
                setWidth(target)
                return
            }
            animation = ValueAnimator.ofInt(panel.layoutParams.width, target).apply {
                duration = 150L
                interpolator = DecelerateInterpolator()
                addUpdateListener { setWidth(it.animatedValue as Int) }
                start()
            }
        }

        fun bind(item: MetaItem) {
            val request = ++token
            bound = true
            image.dispose()
            image.setImageDrawable(null)
            val name = item.name.takeIf { it.isNotBlank() && it != "null" } ?: ctx.getString(R.string.cinema_card_untitled)
            title.text = name
            fallback.text = name
            fallback.visibility = View.VISIBLE
            val percent = CinemaCardLayout.watchedPercent(item.progress)
            progress.progress = percent
            progress.visibility = if (percent > 0) View.VISIBLE else View.GONE
            val kind = when (item.type) {
                "movie" -> ctx.getString(R.string.cinema_card_movie)
                "series" -> ctx.getString(R.string.cinema_card_series)
                else -> item.type
            }
            val watched = if (percent > 0) ctx.getString(R.string.cinema_watched_percent, percent) else ""
            meta.text = if (panoramic) listOf(item.info, watched).filter { it.isNotBlank() }.distinct().joinToString(" · ").ifBlank { kind } else watched.ifBlank { kind }
            slot.contentDescription = listOf(name, kind, watched).filter { it.isNotBlank() }.joinToString(", ")
            // TalkBack reads the whole focused slot, not duplicate decorative child labels.
            panel.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            val wide = panoramic && item.background.isNotBlank() && item.background != item.poster
            val primary = if (wide) item.background else item.poster
            fun loadArt(uri: String, isWide: Boolean, canFallback: Boolean) {
                if (uri.isBlank() || request != token) return
                image.scaleType = if (isWide) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
                val size = CinemaCardLayout.artworkSize(ctx.dp(geometry.slotWidth), ctx.dp(geometry.artHeight))
                image.load(uri) {
                    size(size.first, size.second)
                    crossfade(if (ctx.allowsEditorialMotion()) 180 else 0)
                    listener(onSuccess = { _, _ ->
                        if (request == token) fallback.visibility = View.INVISIBLE
                    }, onError = { _, _ ->
                        if (request == token && canFallback && item.poster.isNotBlank()) {
                            // Avoid starting a new Coil request reentrantly inside its error callback.
                            image.post { if (request == token) loadArt(item.poster, false, false) }
                        }
                    })
                }
            }
            loadArt(primary, wide, wide)
            renderFocus(slot.hasFocus(), false)
        }

        fun clear() {
            bound = false
            token++
            image.dispose()
            image.setImageDrawable(null)
            fallback.visibility = View.VISIBLE
            title.text = ""
            meta.text = ""
            fallback.text = ""
            slot.contentDescription = null
            progress.progress = 0
            progress.visibility = View.GONE
            renderFocus(false, false)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder = Card(Slot(parent.context), panoramic)
    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any?) {
        val card = viewHolder as Card
        if (item is MetaItem) card.bind(item) else card.clear()
    }
    override fun onUnbindViewHolder(viewHolder: ViewHolder) = (viewHolder as Card).clear()
    override fun onViewDetachedFromWindow(viewHolder: ViewHolder) {
        (viewHolder as Card).renderFocus(false, false)
        super.onViewDetachedFromWindow(viewHolder)
    }
    override fun onViewAttachedToWindow(viewHolder: ViewHolder) {
        super.onViewAttachedToWindow(viewHolder)
        (viewHolder as Card).renderFocus(viewHolder.view.hasFocus(), false)
    }
}
