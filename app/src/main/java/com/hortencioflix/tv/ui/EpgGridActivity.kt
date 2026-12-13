package com.hortencioflix.tv.ui

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Channel
import com.hortencioflix.tv.data.Epg
import com.hortencioflix.tv.data.IptvLoader
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.StreamItem
import com.hortencioflix.tv.data.Session
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Guia TV em grelha (canais × horas), como numa box de operador.
 * Janela de 3 horas; ◀ ▶ (ou os botões) avançam/recuam uma hora. OK num programa a dar agora abre o canal.
 */
class EpgGridActivity : BaseActivity() {
    companion object {
        private var pending: List<Channel> = emptyList()

        fun start(ctx: Context, channels: List<Channel>) {
            pending = channels
            ctx.startActivity(Intent(ctx, EpgGridActivity::class.java))
        }
    }

    private val windowMs = 3 * 3600_000L
    private var winStart = 0L
    private var all: List<Channel> = emptyList()
    private var rows: List<Channel> = emptyList()
    private var onlyGuide = true
    private var hasGuide = false
    private lateinit var list: RecyclerView
    private lateinit var label: TextView
    private lateinit var programmeTitle: TextView
    private lateinit var programmeTime: TextView
    private lateinit var ruler: LinearLayout
    private val adapter = RowsAdapter()
    private var timelineWidth = 0
    private val chanWidth by lazy { dp(if (isTv) 188 else 138) }
    private val cinemaAmber by lazy { androidx.core.content.ContextCompat.getColor(this, R.color.cinema_amber) }
    private val cinemaNight by lazy { androidx.core.content.ContextCompat.getColor(this, R.color.cinema_night) }
    private val isTv by lazy { packageManager.hasSystemFeature("android.software.leanback") }
    private var focusRow = -1
    private var focusEdge = 0   // -1 = primeiro bloco, 1 = último

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        all = pending
        onlyGuide = savedInstanceState?.getBoolean("epg.onlyGuide") ?: true
        winStart = savedInstanceState?.getLong("epg.windowStart")?.takeIf { it > 0 } ?: currentWindow()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(themeColor(R.attr.hfBg))
            setPadding(dp(if (isTv) 36 else 16), dp(12), dp(if (isTv) 36 else 16), dp(8))
        }
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(themeColor(R.attr.hfPanel2), themeColor(R.attr.hfPanel)),
            ).apply { cornerRadius = dp(16).toFloat(); setStroke(dp(1), themeColor(R.attr.hfStroke)) }
        }
        head.addView(TextView(this).apply {
            setText(R.string.epg_title)
            textSize = if (isTv) 30f else 25f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(themeColor(R.attr.hfText))
            androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
        })
        label = TextView(this).apply {
            textSize = 14f
            setTextColor(themeColor(R.attr.hfMuted))
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        head.addView(label)
        label.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        programmeTitle = TextView(this).apply {
            setText(R.string.epg_choose_channel)
            textSize = 21f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(themeColor(R.attr.hfText))
        }
        programmeTime = TextView(this).apply {
            textSize = 14f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(themeColor(R.attr.hfMuted))
        }
        if (isTv) {
            head.addView(programmeTitle)
            head.addView(programmeTime)
        }
        if (isTv) head.addView(TextView(this).apply {
            setText(R.string.epg_legend)
            textSize = 12f
            setTextColor(themeColor(R.attr.hfMuted))
        })
        root.addView(head)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(6), 0, dp(4)) }
        fun btn(title: Int, action: () -> Unit) = TextView(this, null, 0, R.style.HfButton).apply {
            setText(title)
            minHeight = dp(48)
            setBackgroundResource(R.drawable.cinema_channel)
            if (!allowsEditorialMotion()) stateListAnimator = null
            isFocusable = true
            setOnClickListener { action() }
        }
        actions.addView(btn(R.string.epg_previous_hour) { shift(-1) })
        actions.addView(btn(R.string.epg_now) { goNow() })
        actions.addView(btn(R.string.epg_next_hour) { shift(1) })
        val filter = btn(R.string.epg_title) { onlyGuide = !onlyGuide; applyFilter() }
        actions.addView(filter)
        filterBtn = filter
        root.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFocusable = false
            addView(actions)
        })

        ruler = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(6)) }
        root.addView(ruler)

        list = RecyclerView(this)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        list.itemAnimator = null
        list.clipToPadding = false
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        applyFilter()
        root.addOnLayoutChangeListener { view, left, _, right, _, _, _, _, _ ->
            val width = (right - left - view.paddingLeft - view.paddingRight - chanWidth).coerceAtLeast(0)
            if (width != timelineWidth) {
                timelineWidth = width
                list.post { refreshWindow() }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("epg.onlyGuide", onlyGuide)
        outState.putLong("epg.windowStart", winStart)
        super.onSaveInstanceState(outState)
    }

    private var filterBtn: TextView? = null

    private fun applyFilter() {
        val withGuide = all.filter { Epg.hasGuide(it) }
        hasGuide = withGuide.isNotEmpty()
        if (!hasGuide) onlyGuide = false
        val previousCount = rows.size
        focusRow = -1
        focusEdge = 0
        programmeTitle.setText(R.string.epg_choose_channel)
        programmeTime.text = ""
        rows = if (onlyGuide) withGuide else all
        filterBtn?.text = if (onlyGuide) getString(R.string.epg_filter_with_guide, withGuide.size)
            else getString(R.string.epg_filter_all, all.size)
        filterBtn?.visibility = if (withGuide.isEmpty() || withGuide.size == all.size) View.GONE else View.VISIBLE
        if (!hasGuide) label.setText(R.string.epg_no_guide)
        if (previousCount > 0) adapter.notifyItemRangeRemoved(0, previousCount)
        if (rows.isNotEmpty()) adapter.notifyItemRangeInserted(0, rows.size)
        list.post { focusFirstVisibleProgramme() }
    }

    private fun currentWindow(): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.MINUTE, if (c.get(Calendar.MINUTE) >= 30) 30 else 0)
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun goNow() {
        winStart = currentWindow()
        refreshWindow()
    }

    private fun shift(hours: Int) {
        val now = System.currentTimeMillis()
        val next = winStart + hours * 3600_000L
        // O guia guarda só de 3 h atrás até ~14 h à frente.
        if (next < now - 3 * 3600_000L || next > now + 12 * 3600_000L) return
        winStart = next
        refreshWindow()
    }

    private fun refreshWindow() {
        val f = SimpleDateFormat("EEE HH:mm", Locale("pt", "PT"))
        val h = SimpleDateFormat("HH:mm", Locale.getDefault())
        if (hasGuide) {
            label.text = getString(R.string.epg_window_time, f.format(Date(winStart)), h.format(Date(winStart + windowMs)))
        }
        ruler.removeAllViews()
        ruler.addView(TextView(this).apply {
            setText(R.string.epg_channel_heading)
            setTypeface(typeface, Typeface.BOLD)
            textSize = 12f
            setTextColor(themeColor(R.attr.hfText))
            setPadding(dp(8), 0, 0, 0)
        }, LinearLayout.LayoutParams(chanWidth, ViewGroup.LayoutParams.WRAP_CONTENT))
        if (timelineWidth > 0) for (i in 0 until 6) {
            ruler.addView(TextView(this).apply {
                text = h.format(Date(winStart + i * 1_800_000L)); textSize = 12f
                setTextColor(this@EpgGridActivity.themeColor(R.attr.hfMuted))
            }, LinearLayout.LayoutParams(timelineWidth * (i + 1) / 6 - timelineWidth * i / 6, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        if (rows.isNotEmpty()) adapter.notifyItemRangeChanged(0, rows.size)
        if (focusRow >= 0) list.post {
            val vh = list.findViewHolderForAdapterPosition(focusRow) as? RowsAdapter.VH
            val row = vh?.timeline
            if (row != null) (if (focusEdge > 0) lastBlock(row) else firstBlock(row))?.requestFocus()
        }
    }

    private fun focusFirstVisibleProgramme(): Boolean {
        val firstVisible = (list.getChildAt(0) as? ViewGroup) ?: return false
        return firstBlock(firstVisible)?.requestFocus() == true
    }

    private fun firstBlock(g: ViewGroup): View? {
        for (i in 0 until g.childCount) { val v = g.getChildAt(i); if (v.isFocusable) return v; if (v is ViewGroup) firstBlock(v)?.let { return it } }
        return null
    }

    private fun lastBlock(g: ViewGroup): View? {
        for (i in g.childCount - 1 downTo 0) { val v = g.getChildAt(i); if (v.isFocusable) return v; if (v is ViewGroup) lastBlock(v)?.let { return it } }
        return null
    }

    /** ▶ no último programa da janela avança uma hora; ◀ no primeiro recua. */
    // Mantém o encaminhamento normal do Activity para as teclas que a grelha não consome.
    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val f = currentFocus
            val tag = f?.tag as? BlockTag
            if (isTv && tag == null && event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && focusFirstVisibleProgramme()) {
                return true
            }
            if (tag != null) {
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && tag.last) { focusRow = tag.row; focusEdge = -1; shift(1); return true }
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT && tag.first) { focusRow = tag.row; focusEdge = 1; shift(-1); return true }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private data class BlockTag(val row: Int, val first: Boolean, val last: Boolean)

    private fun open(row: Int, prog: Epg.Prog?) {
        val ch = rows.getOrNull(row) ?: return
        val now = System.currentTimeMillis()
        val playNow = {
            val idx = all.indexOf(ch).coerceAtLeast(0)
            Session.live(all, idx)
            PlayerActivity.start(this)
        }
        if (prog == null || (prog.start <= now && prog.end > now)) { playNow(); return }
        val h = SimpleDateFormat("HH:mm", Locale.getDefault())
        val d = SimpleDateFormat("EEEE, d MMM", Locale("pt", "PT"))
        val archive = ch.archive
        val recordedUrl = archive?.urlFor(prog.start, prog.end, now)
        val dialog = dialog().setTitle(prog.title)
            .setMessage("${ch.name}\n${d.format(Date(prog.start))} · ${h.format(Date(prog.start))}–${h.format(Date(prog.end))}" +
                (if (prog.desc.isNotEmpty()) "\n\n${prog.desc}" else "") +
                (if (prog.end <= now) "\n\nEste programa já terminou." else ""))
            .setNegativeButton("Fechar", null)
        if (recordedUrl != null && archive != null) {
            dialog.setPositiveButton(R.string.epg_watch_recording) { _, _ ->
                val url = archive.urlFor(prog.start, prog.end, System.currentTimeMillis())
                if (url == null) {
                    toast(getString(R.string.epg_recording_expired))
                    return@setPositiveButton
                }
                val id = "archive:${row}:${prog.start}"
                val meta = MetaItem(id, "archive", prog.title, ch.logo, description = prog.desc, info = ch.name)
                val stream = StreamItem(ch.name, "", prog.title, url, "", mapOf("User-Agent" to IptvLoader.uaFor(url)), 0, true, false)
                Session.archive(meta, stream)
                PlayerActivity.start(this)
            }
            dialog.setNeutralButton(R.string.epg_watch_live) { _, _ -> playNow() }
        } else {
            dialog.setPositiveButton(R.string.epg_watch_live) { _, _ -> playNow() }
        }
        dialog.show()
    }

    inner class RowsAdapter : RecyclerView.Adapter<RowsAdapter.VH>() {
        inner class VH(val box: LinearLayout, val name: TextView, val timeline: FrameLayout) : RecyclerView.ViewHolder(box)

        override fun getItemCount() = rows.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val ctx = parent.context
            val box = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(if (isTv) 70 else 60)) }
            val name = TextView(ctx).apply {
                textSize = if (isTv) 15f else 13f; maxLines = 2; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER_VERTICAL
                setTextColor(ctx.themeColor(R.attr.hfText)); setPadding(dp(8), 0, dp(12), 0)
                setTypeface(typeface, Typeface.BOLD)
            }
            box.addView(name, LinearLayout.LayoutParams(chanWidth, ViewGroup.LayoutParams.MATCH_PARENT))
            val tl = FrameLayout(ctx)
            box.addView(tl, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
            return VH(box, name, tl)
        }

        override fun onBindViewHolder(h: VH, position: Int) {
            val ch = rows[position]
            h.name.text = ch.name
            h.timeline.removeAllViews()
            val w = timelineWidth.takeIf { it > 0 } ?: return
            val now = System.currentTimeMillis()
            val end = winStart + windowMs
            val blocks = EpgGridGeometry.blocks(Epg.between(ch, winStart, end), winStart, end, w, dp(3))
            if (blocks.isEmpty()) {
                h.timeline.addView(block(position, null, getString(R.string.epg_no_schedule), false, true, true),
                    FrameLayout.LayoutParams(w.coerceAtLeast(1), ViewGroup.LayoutParams.MATCH_PARENT).apply { setMargins(0, dp(3), 0, dp(3)) })
            } else {
                blocks.forEachIndexed { i, geometry ->
                    val p = geometry.programme
                    val live = p.start <= now && p.end > now
                    val v = block(position, p, p.title, live, i == 0, i == blocks.lastIndex)
                    h.timeline.addView(v, FrameLayout.LayoutParams(geometry.width, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                        setMargins(geometry.left, dp(3), 0, dp(3))
                    })
                }
            }
            EpgGridGeometry.marker(now, winStart, end, w)?.let { x ->
                h.timeline.addView(View(h.timeline.context).apply {
                    setBackgroundColor(cinemaAmber)
                    isFocusable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }, FrameLayout.LayoutParams(dp(2).coerceAtMost(w - x), ViewGroup.LayoutParams.MATCH_PARENT).apply { setMargins(x, 0, 0, 0) })
            }
        }

        private fun block(row: Int, p: Epg.Prog?, title: String, live: Boolean, first: Boolean, last: Boolean): TextView {
            val ctx = this@EpgGridActivity
            val h = SimpleDateFormat("HH:mm", Locale.getDefault())
            return TextView(ctx).apply {
                text = if (p == null) title else "$title\n${h.format(Date(p.start))}"
                textSize = if (isTv) 14f else 12f; maxLines = 2; ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), 0, dp(6), 0)
                setTextColor(if (live) cinemaNight else ctx.themeColor(R.attr.hfText))
                if (live) contentDescription = "$title · ${getString(R.string.epg_live_programme)}"
                isFocusable = true
                isFocusableInTouchMode = isTv
                isClickable = true
                tag = BlockTag(row, first, last)
                val bg = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(if (live) cinemaAmber else ctx.themeColor(R.attr.hfPanel))
                    setStroke(dp(1), if (live) cinemaAmber else ctx.themeColor(R.attr.hfStroke))
                }
                background = bg
                setOnFocusChangeListener { _, has ->
                    bg.setStroke(if (has) dp(3) else dp(1), if (has) (if (live) cinemaNight else cinemaAmber) else if (live) cinemaAmber else ctx.themeColor(R.attr.hfStroke))
                    if (has) {
                        focusRow = row
                        if (isTv) {
                            programmeTitle.text = p?.title ?: getString(R.string.epg_no_programmes)
                            val name = rows.getOrNull(row)?.name.orEmpty()
                            programmeTime.text = if (p == null) name else getString(
                                R.string.epg_programme_time, name, h.format(Date(p.start)), h.format(Date(p.end)),
                            )
                        }
                    }
                }
                setOnClickListener { open(row, p) }
            }
        }
    }

}
