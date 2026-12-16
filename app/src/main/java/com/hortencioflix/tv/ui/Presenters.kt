package com.hortencioflix.tv.ui

import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.leanback.widget.ImageCardView
import androidx.leanback.widget.Presenter
import coil.load
import coil.dispose
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.ActionItem
import com.hortencioflix.tv.data.MetaItem

class CardPresenter(private val compact: Boolean = false) : Presenter() {
    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val ctx = parent.context
        val card = ImageCardView(ctx)
        card.isFocusable = true
        card.foreground = ContextCompat.getDrawable(ctx, R.drawable.poster_focus)
        val width = if (compact) 124 else 156
        card.setMainImageDimensions(ctx.dp(width), ctx.dp(width * 3 / 2))
        card.setInfoAreaBackgroundColor(ctx.themeColor(R.attr.hfPanel))
        return ViewHolder(card)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any?) {
        val card = viewHolder.view as ImageCardView
        val m = item as? MetaItem ?: return
        card.titleText = m.name
        card.contentText = when {
            m.progress > 0f && m.info.isNotEmpty() -> m.info
            m.progress.isFinite() && m.progress > 0f -> "${(m.progress.coerceIn(0f, 1f) * 100).toInt()}% visto"
            m.videoId.isNotEmpty() && m.videoId != m.id -> "Continuar"
            else -> if (m.type == "series") "Série" else if (m.type == "movie") "Filme" else m.type
        }
        card.mainImageView.load(m.poster.ifBlank { null }) {
            placeholder(R.drawable.hero_projection)
            fallback(R.drawable.banner)
            error(R.drawable.banner)
            crossfade(if (card.context.allowsEditorialMotion()) 180 else 0)
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        val card = viewHolder.view as ImageCardView
        card.mainImageView.dispose()
        card.mainImage = null
    }
}

class ActionPresenter : Presenter() {
    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val ctx = parent.context
        val tv = TextView(ctx)
        tv.layoutParams = ViewGroup.LayoutParams(ctx.dp(168), ctx.dp(88))
        tv.isFocusable = true
        tv.isClickable = true
        tv.gravity = Gravity.CENTER
        tv.textSize = 16f
        tv.typeface = androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.hf_body)
        tv.maxLines = 1
        tv.ellipsize = android.text.TextUtils.TruncateAt.END
        tv.setPadding(ctx.dp(12), ctx.dp(12), ctx.dp(12), ctx.dp(12))
        tv.compoundDrawablePadding = ctx.dp(6)
        tv.setTextColor(0xFFFFF5EC.toInt())
        tv.setBackgroundResource(R.drawable.hero_page_button)
        return ViewHolder(tv)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any?) {
        val action = item as? ActionItem ?: return
        val icon = when (action.key) {
            "search" -> R.drawable.ic_search
            "live" -> R.drawable.ic_live
            "library" -> R.drawable.ic_library
            "explore" -> R.drawable.ic_explore
            "torbox" -> R.drawable.ic_download
            "settings" -> R.drawable.ic_settings
            "reload" -> R.drawable.ic_sync
            else -> R.drawable.ic_chevron
        }
        (viewHolder.view as TextView).apply {
            text = action.title
            val graphic = ContextCompat.getDrawable(context, icon)?.mutate()
            graphic?.let { androidx.core.graphics.drawable.DrawableCompat.setTint(it, ContextCompat.getColor(context, R.color.hf_brand_amber)) }
            setCompoundDrawablesRelativeWithIntrinsicBounds(null, graphic, null, null)
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {}
}

class TvSpotlightPresenter : Presenter() {
    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_tv_spotlight, parent, false)
        val config = parent.resources.configuration
        val width = (config.screenWidthDp - 112).coerceAtLeast(320)
        val size = config.fontScale.coerceIn(1f, 2f)
        view.layoutParams.height = parent.context.dp((252 * size).toInt())
        view.layoutParams.width = parent.context.dp(width)
        view.findViewById<View>(R.id.spotlight_copy).layoutParams.width = parent.context.dp(width * 53 / 100)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any?) {
        val title = item as? MetaItem ?: return
        val view = viewHolder.view
        val kind = if (title.type == "series") R.string.cinema_series_tab else R.string.cinema_movies_tab
        view.findViewById<TextView>(R.id.spotlight_meta).text =
            listOf(view.context.getString(kind).uppercase(), title.info).filter { it.isNotBlank() }.joinToString("   ·   ")
        view.findViewById<TextView>(R.id.spotlight_title).text = title.name
        view.findViewById<TextView>(R.id.spotlight_description).apply {
            text = title.description
            visibility = if (title.description.isBlank() || view.resources.configuration.fontScale > 1.3f)
                View.GONE else View.VISIBLE
        }
        val art = view.findViewById<ImageView>(R.id.spotlight_art)
        val motion = view.context.allowsEditorialMotion()
        val cover = title.background.isBlank() && title.poster.isNotBlank()
        art.scaleType = if (cover) ImageView.ScaleType.FIT_END else ImageView.ScaleType.CENTER_CROP
        art.setTag(R.id.spotlight_art, title)
        art.animate().cancel()
        art.scaleX = 1f
        art.scaleY = 1f
        art.load(title.background.ifBlank { title.poster }.ifBlank { null }) {
            placeholder(R.drawable.hero_projection)
            fallback(R.drawable.banner)
            error(R.drawable.banner)
            crossfade(if (motion) 200 else 0)
            if (motion && !cover) listener(onSuccess = { _, _ ->
                if (art.getTag(R.id.spotlight_art) == title && art.isAttachedToWindow && art.context.allowsEditorialMotion()) {
                    art.scaleX = 1.035f
                    art.scaleY = 1.035f
                    art.animate().scaleX(1f).scaleY(1f).setDuration(480).start()
                }
            })
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        viewHolder.view.findViewById<ImageView>(R.id.spotlight_art).apply {
            setTag(R.id.spotlight_art, null)
            animate().cancel()
            scaleX = 1f
            scaleY = 1f
            dispose()
            setImageDrawable(null)
        }
    }
}
