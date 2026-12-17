package com.hortencioflix.tv.ui

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import coil.load
import coil.dispose
import com.hortencioflix.tv.data.MetaItem
import java.util.Locale

/** Direct-film editorial sheet shared by Mobile and TV; never selects a different provider. */
internal object XtreamMovieSheet {
    private fun duration(seconds: Long): String =
        String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)

    fun show(activity: Activity, item: MetaItem, resume: Long, watched: Boolean,
             isCurrent: () -> Boolean, onPlay: (Long) -> Unit): Dialog? {
        if (!isCurrent()) return null
        val ctx = activity
        val dm = ctx.resources.displayMetrics
        val maxWidth = minOf(dm.widthPixels - ctx.dp(32), ctx.dp(820)).coerceAtLeast(ctx.dp(240))
        val landscape = dm.widthPixels > dm.heightPixels
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dp(20), ctx.dp(16), ctx.dp(20), ctx.dp(16))
        }
        val editorial = LinearLayout(ctx).apply {
            orientation = if (landscape) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val art = FrameLayout(ctx).apply {
            background = Glass.panel(ctx, 18)
            clipToOutline = true
        }
        val wide = item.background.isNotBlank() && item.background != item.poster
        val fallback = TextView(ctx).apply {
            text = "HORTÊNCIOFLIX"
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        art.addView(fallback, FrameLayout.LayoutParams(-1, -1))
        val image = ImageView(ctx).apply {
            scaleType = if (wide) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        art.addView(image, FrameLayout.LayoutParams(-1, -1))
        val artworkWidth = if (landscape) minOf(maxWidth / 3, ctx.dp(260)) else maxWidth - ctx.dp(40)
        val artworkHeight = if (landscape && !wide) ctx.dp(270) else ctx.dp(if (landscape) 170 else 172)
        editorial.addView(art, LinearLayout.LayoutParams(artworkWidth.coerceAtLeast(1), artworkHeight).apply {
            if (landscape) marginEnd = ctx.dp(18) else bottomMargin = ctx.dp(12)
        })
        fun loadArtwork(url: String, panoramic: Boolean) {
            if (url.isBlank()) return
            image.scaleType = if (panoramic) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
            val size = CinemaCardLayout.artworkSize(artworkWidth, artworkHeight)
            image.load(url) {
                size(size.first, size.second)
                crossfade(if (ctx.allowsEditorialMotion()) 180 else 0)
                listener(onSuccess = { _, _ -> fallback.visibility = View.INVISIBLE },
                    onError = { _, _ -> if (panoramic && item.poster.isNotBlank()) image.post { if (image.isAttachedToWindow) loadArtwork(item.poster, false) } })
            }
        }
        val copy = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        fun label(text: String, size: Float, strong: Boolean = false) = TextView(ctx).apply {
            this.text = text
            textSize = size
            setTextColor(if (strong) Color.WHITE else Color.rgb(218, 225, 236))
            if (strong) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, ctx.dp(4), 0, ctx.dp(7))
        }
        copy.addView(label("FILME  ·  XTREAM", 13f, true))
        copy.addView(label(item.name.ifBlank { "Sem título" }, 25f, true))
        if (item.info.isNotBlank()) copy.addView(label(item.info.take(160), 14f))
        copy.addView(label(item.description.take(1500).ifBlank { "O fornecedor não disponibilizou uma sinopse." }, 15f))
        val position = resume.coerceAtLeast(0)
        copy.addView(label(when {
            position > 0 -> "Retomar em " + duration(position)
            watched -> "Já visto neste perfil"
            else -> "Reprodução a partir da conta selecionada"
        }, 14f, true))
        if (position > 0 && item.progress.isFinite() && item.progress in 0.01f..1f) {
            copy.addView(ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = CinemaCardLayout.watchedPercent(item.progress)
                contentDescription = progress.toString() + " por cento visto"
            }, LinearLayout.LayoutParams(-1, ctx.dp(8)))
        }
        editorial.addView(copy, if (landscape) LinearLayout.LayoutParams(0, -2, 1f) else LinearLayout.LayoutParams(-1, -2))
        box.addView(editorial)
        val scroll = ScrollView(ctx).apply { isFillViewport = false; addView(box) }
        val dialog = Glass.dialog(activity, scroll, maxWidth, minOf(dm.heightPixels - ctx.dp(40), ctx.dp(680)).coerceAtLeast(ctx.dp(200)))
        fun action(title: String, callback: () -> Unit): Button = Button(ctx).apply {
            text = title
            isAllCaps = false
            minHeight = ctx.dp(52)
            setOnClickListener { if (isCurrent()) callback() else dialog.dismiss() }
        }
        val primary = action(if (position > 0) "Retomar filme" else if (watched) "Rever filme" else "Reproduzir") {
            dialog.dismiss(); onPlay(position)
        }
        box.addView(primary, LinearLayout.LayoutParams(-1, -2).apply { topMargin = ctx.dp(14) })
        if (position > 0) box.addView(action("Ver do início") { dialog.dismiss(); onPlay(0) })
        box.addView(action("Voltar") { dialog.dismiss() })
        dialog.setOnDismissListener { image.dispose() }
        dialog.show()
        loadArtwork(if (wide) item.background else item.poster, wide)
        primary.requestFocus()
        return dialog
    }
}
