package com.hortencioflix.tv.ui

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Episode
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.Prefs

/** Bounded, read-only selection panel. Playback is owned by XtreamActivity. */
internal object XtreamEpisodePicker {
    fun show(
        activity: Activity,
        meta: MetaItem,
        episodes: List<Episode>,
        isCurrent: () -> Boolean,
        onPick: (Episode) -> Unit
    ): Dialog? {
        if (episodes.isEmpty() || !isCurrent()) return null
        val ctx = activity
        val bySeason = episodes.groupBy { it.season }
        val seasons = bySeason.keys.toList()
        val saved = Prefs.visibleProgress()
        val completed = Prefs.completedXtreamVideos()
        val progress = HashMap<String, Pair<Long, Long>>()
        for (i in 0 until saved.length()) {
            val entry = saved.optJSONObject(i) ?: continue
            if (entry.optString("m") == meta.id) {
                progress.putIfAbsent(entry.optString("v"), entry.optLong("t") to entry.optLong("d"))
            }
        }
        // Immutable snapshot for this dialog; caller owns source and profile invalidation.
        val rows = bySeason.mapValues { (_, items) ->
            items.map { ep ->
                val local = progress[ep.id]
                EpisodePresentation.Row(ep, ep.id == meta.videoId || local != null, Prefs.isWatched(ep.id) || ep.id in completed,
                    local?.first?.coerceAtLeast(0) ?: 0L, local?.second ?: 0L)
            }
        }
        val filters = EpisodePresentation.Filter.values()
        val filterNames = listOf(R.string.details_episode_all, R.string.details_episode_unwatched,
            R.string.details_episode_in_progress, R.string.details_episode_watched)
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dp(16), ctx.dp(12), ctx.dp(16), ctx.dp(12))
        }
        box.addView(Glass.title(ctx, meta.name).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        })
        fun selector(labels: List<String>, description: String): Spinner = Spinner(ctx).apply {
            contentDescription = description
            minimumHeight = ctx.dp(48)
            adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_item, labels).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
        }
        val seasonPicker = selector(seasons.map {
            if (it == 0) ctx.getString(R.string.cinema_episode_specials)
            else ctx.getString(R.string.cinema_episode_season, it)
        }, ctx.getString(R.string.details_episodes))
        val filterPicker = selector(filterNames.map { ctx.getString(it) }, ctx.getString(R.string.details_episode_filter))
        box.addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(seasonPicker, LinearLayout.LayoutParams(0, -2, 1f))
            addView(filterPicker, LinearLayout.LayoutParams(0, -2, 1f))
        })
        val summary = TextView(ctx).apply {
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(ctx.dp(8), ctx.dp(4), ctx.dp(8), ctx.dp(4))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        box.addView(summary)
        val list = RecyclerView(ctx).apply {
            layoutManager = LinearLayoutManager(ctx)
            itemAnimator = null
            clipToPadding = false
        }
        val empty = TextView(ctx).apply {
            text = ctx.getString(R.string.details_episode_empty)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            visibility = View.GONE
        }
        val body = android.widget.FrameLayout(ctx)
        body.addView(list, android.widget.FrameLayout.LayoutParams(-1, -1))
        body.addView(empty, android.widget.FrameLayout.LayoutParams(-1, -1))
        box.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        fun control(label: Int) = Button(ctx).apply {
            setText(label)
            isAllCaps = false
            minHeight = ctx.dp(48)
        }
        val previous = control(R.string.cinema_episode_previous_short).apply {
            contentDescription = ctx.getString(R.string.details_episode_previous)
        }
        val next = control(R.string.cinema_episode_next_short).apply {
            contentDescription = ctx.getString(R.string.details_episode_next)
        }
        val close = control(R.string.cinema_episode_close)
        box.addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(previous, LinearLayout.LayoutParams(0, -2, 1f))
            addView(next, LinearLayout.LayoutParams(0, -2, 1f))
            addView(close, LinearLayout.LayoutParams(0, -2, 1f))
        })
        val dialog = Glass.dialog(activity, box,
            minOf(ctx.resources.displayMetrics.widthPixels - ctx.dp(32), ctx.dp(740)),
            (ctx.resources.displayMetrics.heightPixels * .88f).toInt())
        val initial = EpisodePresentation.preferred(rows.values.flatten(), meta.videoId)
        val initialSeason = initial?.episode?.season
        val initialRows = initialSeason?.let { rows[it] }.orEmpty()
        val initialPage = initial?.let { EpisodePresentation.pageFor(initialRows, EpisodePresentation.Filter.ALL, it.episode.id) } ?: 0
        var page = initialPage
        var displayed: List<EpisodePresentation.Row> = emptyList()
        val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = displayed.size
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val text = TextView(parent.context).apply {
                    layoutParams = RecyclerView.LayoutParams(-1, -2)
                    minHeight = ctx.dp(56)
                    isFocusable = true
                    isClickable = true
                    textSize = 16f
                    maxLines = 3
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(Color.WHITE)
                    setPadding(ctx.dp(12), ctx.dp(10), ctx.dp(12), ctx.dp(10))
                    background = Glass.rowBg(ctx)
                }
                return object : RecyclerView.ViewHolder(text) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val row = displayed[position]
                val ep = row.episode
                val state = when {
                    row.watched -> ctx.getString(R.string.details_episode_watched)
                    row.progress > 0 -> ctx.getString(R.string.cinema_watched_percent, row.progress)
                    row.inProgress -> ctx.getString(R.string.details_episode_in_progress)
                    else -> ctx.getString(R.string.details_episode_unwatched)
                }
                (holder.itemView as TextView).text =
                    ctx.getString(R.string.cinema_episode_number, ep.episode, ep.name) + "\n" + state
                holder.itemView.setOnClickListener {
                    val selected = displayed.getOrNull(holder.bindingAdapterPosition)
                    if (!isCurrent() || selected?.episode?.id != ep.id) {
                        if (!isCurrent()) dialog.dismiss()
                        return@setOnClickListener
                    }
                    dialog.dismiss()
                    onPick(ep)
                }
            }
        }
        list.adapter = adapter
        fun render(reset: Boolean = false) {
            if (!isCurrent()) { dialog.dismiss(); return }
            if (reset) page = 0
            val season = seasons.getOrNull(seasonPicker.selectedItemPosition) ?: seasons.first()
            val filter = filters.getOrNull(filterPicker.selectedItemPosition) ?: EpisodePresentation.Filter.ALL
            val all = rows[season].orEmpty()
            val result = EpisodePresentation.page(all, filter, page)
            page = result.index
            displayed = result.rows
            adapter.notifyDataSetChanged()
            list.scrollToPosition(0)
            empty.visibility = if (displayed.isEmpty()) View.VISIBLE else View.GONE
            summary.text = ctx.getString(R.string.details_episode_summary, all.count { it.watched }, all.size) +
                " · " + ctx.getString(R.string.details_episode_page, result.index + 1, result.pages, result.count)
            previous.isEnabled = page > 0
            next.isEnabled = page + 1 < result.pages
        }
        val changed = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = render(true)
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        previous.setOnClickListener {
            page--
            render()
            if (!previous.isEnabled) next.requestFocus()
        }
        next.setOnClickListener {
            page++
            render()
            if (!next.isEnabled) previous.requestFocus()
        }
        close.setOnClickListener { dialog.dismiss() }
        // Spinner callbacks may be deferred: make the first selection explicit before attaching listeners.
        seasonPicker.onItemSelectedListener = null
        filterPicker.onItemSelectedListener = null
        seasonPicker.setSelection(initialSeason?.let { seasons.indexOf(it).coerceAtLeast(0) } ?: 0, false)
        dialog.show()
        render()
        list.post {
            if (!dialog.isShowing || !isCurrent()) return@post
            seasonPicker.onItemSelectedListener = changed
            filterPicker.onItemSelectedListener = changed
            val index = displayed.indexOfFirst { it.episode.id == initial?.episode?.id }
            if (index >= 0) list.scrollToPosition(index)
        }
        seasonPicker.requestFocus()
        return dialog
    }
}
