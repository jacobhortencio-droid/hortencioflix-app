package com.hortencioflix.tv.ui

import android.content.Intent
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import coil.load
import coil.dispose
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.HomeData
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.Stremio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------- Cartaz (usado nas filas e na grelha) ----------------

class PosterVH(v: View) : RecyclerView.ViewHolder(v) {
    val frame: FrameLayout = v.findViewById(R.id.poster_frame)
    val image: ImageView = v.findViewById(R.id.poster_image)
    val fallback: TextView = v.findViewById(R.id.poster_fallback)
    val progress: ProgressBar = v.findViewById(R.id.poster_progress)
    val title: TextView = v.findViewById(R.id.poster_title)
    val sub: TextView = v.findViewById(R.id.poster_sub)
    val badge: TextView = v.findViewById(R.id.poster_badge)
    private var artworkGeneration = 0L

    init {
        v.setOnFocusChangeListener { view, f ->
            title.setTextColor(view.context.themeColor(if (f) R.attr.hfFocus else R.attr.hfText))
        }
    }

    fun bind(m: MetaItem, cellWidth: Int, onClick: (MetaItem) -> Unit, onLong: ((MetaItem) -> Unit)? = null, panoramic: Boolean = false) {
        val ctx = itemView.context
        val motion = ctx.allowsEditorialMotion()
        if (!motion) itemView.stateListAnimator = null
        else if (itemView.stateListAnimator == null) {
            itemView.stateListAnimator = android.animation.AnimatorInflater.loadStateListAnimator(ctx, R.animator.press_scale)
        }
        if (cellWidth > 0) {
            val lp = itemView.layoutParams
            lp.width = cellWidth - ctx.dp(8)
            itemView.layoutParams = lp
            val flp = frame.layoutParams
            flp.height = ((cellWidth - ctx.dp(8)) * 1.5f).toInt()
            frame.layoutParams = flp
        } else {
            val k = com.hortencioflix.tv.data.Prefs.posterScale()
            val lp = itemView.layoutParams
            lp.width = ctx.dp(((if (panoramic) 224 else 124) * k).toInt())
            itemView.layoutParams = lp
            val flp = frame.layoutParams
            flp.height = ctx.dp(((if (panoramic) 126 else 186) * k).toInt())
            frame.layoutParams = flp
        }
        title.setTextColor(ctx.themeColor(if (itemView.hasFocus()) R.attr.hfFocus else R.attr.hfText))
        val shownName = m.name.takeIf { it.isNotBlank() && it != "null" } ?: "Sem título"
        title.text = shownName
        fallback.text = shownName
        val rating = Regex("IMDb (\\d+(?:\\.\\d)?)").find(m.info)?.groupValues?.get(1)
        val q = Regex("\\b(4K|1080p|720p)\\b").find(m.info)?.value
        val b = listOfNotNull(q, rating?.let { "★ $it" }).joinToString(" ")
        badge.text = b
        badge.visibility = if (b.isEmpty()) View.GONE else View.VISIBLE
        image.dispose()
        image.setImageDrawable(null)
        val request = ++artworkGeneration
        val wide = panoramic && m.background.isNotBlank() && m.background != m.poster
        fallback.visibility = View.VISIBLE
        fun loadArt(uri: String, landscape: Boolean) {
            if (uri.isBlank() || request != artworkGeneration) return
            image.scaleType = if (panoramic && !landscape) ImageView.ScaleType.FIT_CENTER else ImageView.ScaleType.CENTER_CROP
            val requested = CinemaCardLayout.artworkSize(itemView.layoutParams.width, frame.layoutParams.height)
            image.load(uri) {
                size(requested.first, requested.second)
                crossfade(if (motion) 180 else 0)
                listener(onSuccess = { _, _ ->
                    if (request == artworkGeneration) fallback.visibility = View.INVISIBLE
                }, onError = { _, _ ->
                    if (request == artworkGeneration && landscape && m.poster.isNotBlank()) {
                        image.post { if (request == artworkGeneration) loadArt(m.poster, false) }
                    }
                })
            }
        }
        loadArt(if (wide) m.background else m.poster, wide)
        val watched = m.progress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        progress.progress = (watched * 100).toInt()
        progress.visibility = if (watched > 0f) View.VISIBLE else View.GONE
        val mediaKind = when (m.type) {
            "movie" -> ctx.getString(R.string.cinema_card_movie)
            "series" -> ctx.getString(R.string.cinema_card_series)
            else -> ""
        }
        sub.text = if (watched > 0f) {
            m.info.ifBlank { ctx.getString(R.string.cinema_watched_percent, (watched * 100).toInt()) }
        } else mediaKind
        sub.visibility = if (sub.text.isNotBlank()) View.VISIBLE else View.GONE
        itemView.setOnClickListener { onClick(m) }
        if (onLong != null) itemView.setOnLongClickListener { onLong(m); true } else itemView.setOnLongClickListener(null)
    }

    fun recycle() {
        artworkGeneration++
        image.dispose()
        image.setImageDrawable(null)
        itemView.setOnClickListener(null)
        itemView.setOnLongClickListener(null)
        progress.progress = 0
        progress.visibility = View.GONE
    }
}

/** Linha de etiquetas (pesquisas recentes) numa grelha. */
data class ChipsRow(val items: List<String>)

/** Cabeçalho com uma ação à direita (ex.: «Pesquisas recentes» · «Limpar»). */
class HeaderAction(val title: String, val action: String, val onAction: () -> Unit)

private class LibraryMessage(val title: Int, val message: Int, val action: Int = 0, val onAction: () -> Unit = {})
private data class LibrarySummary(val profile: String, val counts: String)

/** Grelha de cartazes com cabeçalhos (String), cartazes (MetaItem) e etiquetas (ChipsRow). */
class MetaGridAdapter(
    private val cellWidth: () -> Int,
    private val onClick: (MetaItem) -> Unit,
    private val onLong: ((MetaItem) -> Unit)? = null,
    private val onChip: ((String) -> Unit)? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var currentEntries: List<Any> = emptyList()
    var entries: List<Any>
        get() = currentEntries
        set(v) { currentEntries = v; notifyDataSetChanged() }

    /** Append a page without rebinding the visible cards or losing D-pad focus. */
    fun appendEntries(page: List<Any>) {
        if (page.isEmpty()) return
        val start = currentEntries.size
        currentEntries = currentEntries + page
        notifyItemRangeInserted(start, page.size)
    }

    fun spanLookup(span: Int) = object : GridLayoutManager.SpanSizeLookup() {
        override fun getSpanSize(position: Int) = if (entries.getOrNull(position) is MetaItem) 1 else span
    }

    override fun getItemViewType(position: Int) = when (entries[position]) {
        is String -> 0
        is ChipsRow -> 2
        is HeaderAction -> 3
        is LibraryMessage -> 4
        is LibrarySummary -> 5
        else -> 1
    }
    override fun getItemCount() = entries.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val ctx = parent.context
        return when (viewType) {
            0 -> {
                val tv = TextView(ctx)
                tv.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                tv.setPadding(ctx.dp(4), ctx.dp(16), 0, ctx.dp(8))
                tv.setTextColor(ctx.themeColor(R.attr.hfText))
                tv.textSize = 17f
                tv.setTypeface(null, android.graphics.Typeface.BOLD)
                object : RecyclerView.ViewHolder(tv) {}
            }
            2 -> {
                val rv = RecyclerView(ctx)
                rv.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                rv.layoutManager = LinearLayoutManager(ctx, LinearLayoutManager.HORIZONTAL, false)
                object : RecyclerView.ViewHolder(rv) {}
            }
            3 -> {
                val row = android.widget.LinearLayout(ctx)
                row.orientation = android.widget.LinearLayout.HORIZONTAL
                row.gravity = android.view.Gravity.CENTER_VERTICAL
                row.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                row.setPadding(ctx.dp(4), ctx.dp(16), 0, ctx.dp(8))
                val t = TextView(ctx)
                t.setTextColor(ctx.themeColor(R.attr.hfText))
                t.textSize = 17f
                t.typeface = androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.hf_display)
                row.addView(t, android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                val act = TextView(ctx)
                act.setTextColor(ctx.themeColor(R.attr.hfAccent))
                act.textSize = 13f
                act.setTypeface(null, android.graphics.Typeface.BOLD)
                act.setPadding(ctx.dp(12), ctx.dp(6), ctx.dp(8), ctx.dp(6))
                act.minHeight = ctx.dp(48)
                act.gravity = android.view.Gravity.CENTER
                act.isClickable = true
                act.isFocusable = true
                val tv = android.util.TypedValue()
                ctx.theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
                act.setBackgroundResource(tv.resourceId)
                row.addView(act, android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                object : RecyclerView.ViewHolder(row) {}
            }
            4 -> object : RecyclerView.ViewHolder(LayoutInflater.from(ctx).inflate(R.layout.item_library_message, parent, false)) {}
            5 -> object : RecyclerView.ViewHolder(LayoutInflater.from(ctx).inflate(R.layout.item_library_summary, parent, false)) {}
            else -> PosterVH(LayoutInflater.from(ctx).inflate(R.layout.item_poster, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val e = entries[position]) {
            is String -> {
                val tv = holder.itemView as TextView
                tv.text = e
                androidx.core.view.ViewCompat.setAccessibilityHeading(tv, true)
                val big = position == 0 && e == tv.context.getString(R.string.library_title)
                tv.textSize = if (big) 30f else 19f
                tv.typeface = androidx.core.content.res.ResourcesCompat.getFont(tv.context, R.font.hf_display)
                tv.setPadding(tv.paddingLeft, tv.context.dp(if (big) 24 else 16), 0, tv.context.dp(8))
            }
            is HeaderAction -> {
                val row = holder.itemView as android.widget.LinearLayout
                (row.getChildAt(0) as TextView).text = e.title
                (row.getChildAt(1) as TextView).apply { text = e.action; setOnClickListener { e.onAction() } }
            }
            is ChipsRow -> {
                val rv = holder.itemView as RecyclerView
                rv.chipStyle()
                rv.adapter = RowAdapter(e.items.map { Row(it) }, chip = true, onClick = { _, r -> onChip?.invoke(r.title) })
            }
            is LibrarySummary -> {
                holder.itemView.findViewById<TextView>(R.id.library_summary_profile).text = e.profile
                holder.itemView.findViewById<TextView>(R.id.library_summary_counts).apply {
                    text = e.counts
                    visibility = if (e.counts.isBlank()) View.GONE else View.VISIBLE
                }
            }
            is LibraryMessage -> {
                holder.itemView.findViewById<TextView>(R.id.library_message_title).apply {
                    setText(e.title)
                    androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
                }
                holder.itemView.findViewById<TextView>(R.id.library_message_body).setText(e.message)
                holder.itemView.findViewById<Button>(R.id.library_message_action).apply {
                    visibility = if (e.action == 0) View.GONE else View.VISIBLE
                    if (e.action != 0) setText(e.action)
                    setOnClickListener { e.onAction() }
                }
            }
            is MetaItem -> (holder as PosterVH).bind(e, cellWidth(), onClick, onLong)
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is PosterVH) holder.recycle()
        super.onViewRecycled(holder)
    }
}

class PosterAdapter(private var items: List<MetaItem>, private val onLong: ((MetaItem) -> Unit)? = null, private val onClick: (MetaItem) -> Unit) : RecyclerView.Adapter<PosterVH>() {
    var panoramic = false
    fun update(list: List<MetaItem>) { items = list; notifyDataSetChanged() }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        PosterVH(LayoutInflater.from(parent.context).inflate(R.layout.item_poster, parent, false))
    override fun getItemCount() = items.size
    override fun onBindViewHolder(h: PosterVH, position: Int) = h.bind(items[position], 0, onClick, onLong, panoramic)
    override fun onViewRecycled(holder: PosterVH) {
        holder.recycle()
        super.onViewRecycled(holder)
    }
}

/** Pergunta se quer retirar o título de «Continuar a ver». */
fun continueMenu(ctx: android.content.Context, m: MetaItem, done: () -> Unit) {
    ctx.dialog().setTitle(m.name)
        .setItems(arrayOf("▶  Continuar a ver", "✕  Remover de «Continuar a ver»")) { _, w ->
            if (w == 0) DetailsActivity.open(ctx, m, true)
            else {
                Thread { HomeData.removeContinue(m.id) }.start()
                done()
            }
        }.show()
}

/** Tocar num título de «Continuar a ver»: abre a página do título (predefinição) ou retoma logo (Definições). */
fun resumeOnTap() = com.hortencioflix.tv.data.Prefs.str("continueTap") == "play"

private fun Fragment.openMeta(m: MetaItem, play: Boolean = false) {
    val ctx = context ?: return
    DetailsActivity.open(ctx, m, play)
}

// ---------------- Início (telemóvel) ----------------

internal fun Context.allowsEditorialMotion(): Boolean {
    val accessibility = getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    val power = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
    val systemEnabled = if (Build.VERSION.SDK_INT >= 26) android.animation.ValueAnimator.areAnimatorsEnabled()
    else try {
        android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    } catch (_: SecurityException) {
        false
    }
    return CinemaMotionPolicy.editorialAllowed(
        Prefs.str("reduceMotion", "0") == "1",
        accessibility?.isTouchExplorationEnabled == true,
        power?.isPowerSaveMode == true,
        systemEnabled
    )
}

class MobileHomeFragment : Fragment() {
    companion object {
        const val CONTINUE = "Continuar a ver"
        const val NEW_EPS = "Novos episódios"
        private const val HERO_ROTATION_MS = 8_000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var hero: List<MetaItem> = emptyList()
    private var heroIndex = 0
    private var restoredHeroId: String? = null
    private var restoredHeroType: String? = null
    private var heroControlledByUser = false
    private var autoRotationEnabled = false
    private var continueItems: List<MetaItem> = emptyList()
    private var library: List<MetaItem> = emptyList()
    private var newEps: List<MetaItem> = emptyList()
    private var traktWatch: List<MetaItem> = emptyList()
    private var traktRecs: List<MetaItem> = emptyList()
    private var catalogs: List<Pair<String, List<MetaItem>>> = emptyList()
    private var heroHolder: HeroVH? = null
    private val pool = RecyclerView.RecycledViewPool()
    private lateinit var adapter: HomeAdapter
    private lateinit var refresh: SwipeRefreshLayout
    private var catalogueStatus = HomeCatalogueStatus.LOADING
    private var loadJob: Job? = null
    private var enrichmentJob: Job? = null
    private var loaded = false
    private data class ShelfAnchor(val id: String, val type: String, val index: Int, val offset: Int)
    private val shelfAnchors = mutableMapOf<String, ShelfAnchor>()
    private var sourceKey = ""
    private var stopCatalogueWatch: (() -> Unit)? = null
    private var generation = 0
    private var continueJob: Job? = null

    private fun currentSourceKey(): String = listOf(Addons.vodScopeKey(), Prefs.isKids.toString(),
        com.hortencioflix.tv.data.Iptv.lists().map { java.security.MessageDigest.getInstance("SHA-256")
            .digest(it.url.toByteArray(Charsets.UTF_8)).joinToString("") { b -> "%02x".format(b.toInt() and 255) } }.sorted().joinToString(","),
        Addons.list().sorted().joinToString(",")).joinToString("|")
    private var rowsView: RecyclerView? = null

    private val rotate = object : Runnable {
        override fun run() {
            if (hero.size > 1 && heroHolder != null && allowsRotation()) {
                heroIndex = (heroIndex + 1) % hero.size
                adapter.updateHeroRow()
                handler.postDelayed(this, HERO_ROTATION_MS)
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_mobile_home, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        restoredHeroId = savedInstanceState?.getString("hero.id")
        restoredHeroType = savedInstanceState?.getString("hero.type")
        if (savedInstanceState != null) heroControlledByUser = savedInstanceState.getBoolean("hero.manual")
        refresh = view.findViewById(R.id.refresh)
        bindMasthead(view)
        bindHomeNavigation(view)
        val ctx = requireContext()
        refresh.setProgressBackgroundColorSchemeColor(ctx.themeColor(R.attr.hfPanel))
        refresh.setColorSchemeColors(ctx.themeColor(R.attr.hfAccent), ContextCompat.getColor(ctx, R.color.gold))
        refresh.setOnRefreshListener { load(true) }
        val rows = view.findViewById<RecyclerView>(R.id.rows)
        rows.layoutManager = LinearLayoutManager(ctx)
        // Keep the interactive hero in one holder while asynchronous rows change.
        rows.itemAnimator = null
        autoRotationEnabled = Prefs.str("heroAutoRotate", "0") == "1"
        adapter = HomeAdapter()
        rows.adapter = adapter
        rowsView = rows
        adapter.rebuild()
        load(false)
    }

    private fun bindHomeNavigation(root: View) {
        val tabs = root.findViewById<View>(R.id.cinema_mobile_tabs)
        tabs.visibility = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
            View.GONE else View.VISIBLE
        val menu = root.findViewById<android.widget.LinearLayout>(R.id.cinema_mobile_menu)
        menu.removeAllViews()
        menu.cinemaTab(R.string.cinema_home_tab, current = true) { rowsView?.scrollToPosition(0) }
        menu.cinemaTab(R.string.cinema_movies_tab) { requireActivity().openCinemaDestination("movie") }
        menu.cinemaTab(R.string.cinema_series_tab) { requireActivity().openCinemaDestination("series") }
        menu.cinemaTab(R.string.tv_home_live) { startActivity(Intent(requireContext(), IptvActivity::class.java)) }
    }

    private fun bindMasthead(root: View) {
        root.bindCatalogueScope()
        val brand = root.findViewById<TextView>(R.id.hero_brand)
        val label = getString(R.string.app_name)
        val word = android.text.SpannableString(label)
        val suffix = label.indexOf("flix", ignoreCase = true)
        if (suffix >= 0) {
            val color = if (Prefs.themeMode == "light") brand.context.themeColor(R.attr.hfAccent)
                else ContextCompat.getColor(brand.context, R.color.cinema_amber)
            word.setSpan(android.text.style.ForegroundColorSpan(color), suffix, suffix + 4,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        brand.text = word
        root.findViewById<View>(R.id.cinema_explore).apply {
            val landscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            visibility = if (landscape || Addons.permitsMetadataCatalogues()) View.VISIBLE else View.GONE
            contentDescription = getString(if (landscape) R.string.cinema_more else R.string.tv_home_explore)
            setOnClickListener {
                val host = requireActivity()
                val options = mutableListOf<Pair<Int, () -> Unit>>()
                if (landscape) {
                    options.add(R.string.cinema_movies_tab to { host.openCinemaDestination("movie") })
                    options.add(R.string.cinema_series_tab to { host.openCinemaDestination("series") })
                    options.add(R.string.tv_home_live to { startActivity(Intent(host, IptvActivity::class.java)) })
                } else if (Addons.permitsMetadataCatalogues()) {
                    options.add(R.string.tv_home_explore to {
                        CatalogActivity.explore(host, if (Addons.allowsVod("movie", "addons")) "movie" else "series")
                    })
                }
                if (Addons.permitsMetadataCatalogues() && Prefs.torboxKey.isNotEmpty()) {
                    options.add(R.string.tv_home_torbox to { startActivity(Intent(host, TorboxActivity::class.java)) })
                }
                if (options.size == 1) options[0].second()
                else if (options.isNotEmpty()) host.glassChoice(getString(R.string.cinema_more),
                    options.map { getString(it.first) }) { index -> options.getOrNull(index)?.second?.invoke() }
            }
        }
        val avatar = root.findViewById<TextView>(R.id.hero_profile)
        val name = Prefs.currentProfile().name
        avatar.text = name.trim().take(1).uppercase().ifEmpty { "P" }
        avatar.contentDescription = getString(R.string.home_switch_profile, name)
        avatar.setOnClickListener { activity?.let { Profiles.pick(it) } }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        val selected = hero.getOrNull(heroIndex)
        outState.putString("hero.id", selected?.id ?: restoredHeroId)
        outState.putString("hero.type", selected?.type ?: restoredHeroType)
        outState.putBoolean("hero.manual", heroControlledByUser)
        super.onSaveInstanceState(outState)
    }

    private fun updateHero(items: List<MetaItem>) {
        val current = hero.getOrNull(heroIndex)
        val selectedId = restoredHeroId ?: current?.id
        val selectedType = restoredHeroType ?: current?.type
        hero = items.take(6)
        val index = hero.indexOfFirst { it.id == selectedId && it.type == selectedType }
        heroIndex = index.coerceAtLeast(0)
        if (index >= 0) {
            restoredHeroId = null
            restoredHeroType = null
        }
    }

    override fun onResume() {
        super.onResume()
        stopCatalogueWatch?.invoke()
        stopCatalogueWatch = Prefs.observeCatalogueChanges {
            if (isResumed && view != null && sourceKey != currentSourceKey()) load(false)
        }
        view?.let(::bindMasthead)
        val enabled = Prefs.str("heroAutoRotate", "0") == "1"
        if (enabled != autoRotationEnabled) {
            autoRotationEnabled = enabled
            heroControlledByUser = false
        }
        scheduleRotation()
        if (sourceKey != currentSourceKey()) {
            load(false)
        } else if (catalogueStatus == HomeCatalogueStatus.NO_SOURCES && hasSources()) {
            load(false)
        } else if (loaded) refreshContinue()
    }

    override fun onPause() {
        stopCatalogueWatch?.invoke()
        stopCatalogueWatch = null
        super.onPause()
        handler.removeCallbacks(rotate)
        heroHolder?.stopMotion()
    }

    override fun onDestroyView() {
        handler.removeCallbacks(rotate)
        generation++
        continueJob?.cancel()
        loadJob?.cancel()
        loadJob = null
        enrichmentJob?.cancel()
        enrichmentJob = null
        heroHolder?.stopMotion()
        heroHolder = null
        rowsView?.adapter = null
        rowsView = null
        super.onDestroyView()
    }

    private fun refreshContinue() {
        continueJob?.cancel()
        val request = generation
        val key = currentSourceKey()
        continueJob = viewLifecycleOwner.lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) { HomeData.continueItems() }
            if (request != generation || key != currentSourceKey()) return@launch
            continueItems = items
            adapter.rebuild()
        }
    }

    private fun load(force: Boolean) {
        val key = currentSourceKey()
        val changed = sourceKey != key
        if (loadJob?.isActive == true && !changed && !force) return
        loadJob?.cancel()
        continueJob?.cancel()
        enrichmentJob?.cancel()
        val request = ++generation
        val profile = Prefs.profileId
        sourceKey = key
        if (changed) {
            shelfAnchors.clear()
            catalogs = emptyList()
            continueItems = emptyList()
            library = emptyList()
            newEps = emptyList()
            traktWatch = emptyList()
            traktRecs = emptyList()
            updateHero(emptyList())
            loaded = false
        }
        val scope = viewLifecycleOwner.lifecycleScope
        val activeRefresh = refresh
        catalogueStatus = if (Addons.selectedXtreamMissing()) HomeCatalogueStatus.REMOVED else HomeCatalogueStatus.LOADING
        view?.let(::bindMasthead)
        adapter.rebuild()
        loadJob = scope.launch {
            try {
                if (catalogs.isEmpty() && !force) {
                    // Mostrar logo o que ficou guardado da última vez.
                    val cached = withContext(Dispatchers.IO) { HomeData.loadRows() to HomeData.continueItems() }
                    if (request != generation || key != currentSourceKey()) return@launch
                    if (cached.first.isNotEmpty()) {
                        loaded = true
                        catalogs = cached.first
                        continueItems = cached.second
                        updateHero(catalogs.first().second)
                        adapter.rebuild()
                    }
                }
                withContext(Dispatchers.IO) { HomeData.syncIfNeeded(force) }
                val rows = Addons.homeRows()
                if (request != generation || key != currentSourceKey()) return@launch
                if (rows.isNotEmpty()) withContext(Dispatchers.IO) { HomeData.saveRows(rows, profile) }
                val lists = withContext(Dispatchers.IO) { HomeData.continueItems() to (if (Addons.permitsMetadataCatalogues()) Stremio.libraryItems() else emptyList()) }
                if (request != generation || key != currentSourceKey()) return@launch
                continueItems = lists.first
                library = Addons.filterVodRows(listOf("library" to lists.second)).flatMap { it.second }
                if (rows.isNotEmpty() || catalogs.isEmpty()) {
                    catalogs = rows
                    updateHero(rows.firstOrNull()?.second.orEmpty())
                    restoredHeroId = null
                    restoredHeroType = null
                }
                catalogueStatus = HomeCatalogueStatus.afterLoad(rows.isNotEmpty(), catalogs.isNotEmpty(), hasSources(), Addons.selectedXtreamMissing())
                adapter.rebuild()
                loaded = true
                scheduleRotation()
                enrichmentJob = scope.launch {
                    launch {
                        val episodes = withContext(Dispatchers.IO) {
                            try { HomeData.newEpisodes() }
                            catch (e: CancellationException) { throw e }
                            catch (e: Exception) { emptyList() }
                        }
                        if (request != generation || key != currentSourceKey()) return@launch
                        if (episodes != newEps) {
                            newEps = episodes
                            adapter.rebuild()
                        }
                    }
                    if (Addons.permitsMetadataCatalogues() && com.hortencioflix.tv.data.Trakt.linked) launch {
                        val r = withContext(Dispatchers.IO) {
                            try { com.hortencioflix.tv.data.Trakt.watchlist() to com.hortencioflix.tv.data.Trakt.recommendations() }
                            catch (e: CancellationException) { throw e }
                            catch (e: Exception) { emptyList<MetaItem>() to emptyList() }
                        }
                        if (request != generation || key != currentSourceKey()) return@launch
                        if (r.first != traktWatch || r.second != traktRecs) {
                            traktWatch = r.first
                            traktRecs = r.second
                            adapter.rebuild()
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                catalogueStatus = HomeCatalogueStatus.afterLoad(false, catalogs.isNotEmpty(), hasSources(), Addons.selectedXtreamMissing())
                adapter.rebuild()
            } finally {
                if (request == generation) activeRefresh.isRefreshing = false
            }
        }
    }

    private fun hasSources() = Addons.hasActiveVodSource()

    // Destaque, atalhos, estado do catálogo e filas.
    private data class HomeRow(
        val key: String,
        val type: Int,
        val title: String = "",
        val items: List<MetaItem> = emptyList(),
        val selection: Int = 0,
        val status: HomeCatalogueStatus? = null,
        val torbox: Boolean = false
    )

    private inner class HomeAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private var rows: List<HomeRow> = emptyList()

        private fun heroRow() = HomeRow("hero", 0, items = hero.toList(), selection = heroIndex)

        fun updateHeroRow() {
            if (hero.isEmpty() || rows.firstOrNull()?.type != 0) return
            val next = heroRow()
            if (next == rows.first()) return
            rows = listOf(next) + rows.drop(1)
            notifyItemChanged(0)
        }

        fun rebuild() {
            val s = ArrayList<Pair<String, List<MetaItem>>>()
            if (continueItems.isNotEmpty()) s.add(CONTINUE to continueItems)
            if (newEps.isNotEmpty()) s.add(NEW_EPS to newEps)
            if (traktWatch.isNotEmpty()) s.add("Trakt · para ver" to traktWatch)
            if (traktRecs.isNotEmpty()) s.add("Trakt · recomendados para ti" to traktRecs)
            if (library.isNotEmpty()) s.add("A minha biblioteca" to library)
            s.addAll(catalogs)
            val next = ArrayList<HomeRow>()
            if (hero.isNotEmpty()) next.add(heroRow())
            if (Addons.permitsMetadataCatalogues() &&
                (hero.isEmpty() || resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)) {
                next.add(HomeRow("shortcuts", 2, torbox = Addons.permitsMetadataCatalogues() && Prefs.torboxKey.isNotEmpty()))
            }
            if (catalogueStatus != HomeCatalogueStatus.READY)
                next.add(HomeRow("notice", 3, status = catalogueStatus))
            if (catalogueStatus == HomeCatalogueStatus.LOADING && catalogs.isEmpty())
                next.add(HomeRow("placeholder", 4))
            val duplicates = HashMap<String, Int>()
            for ((title, items) in com.hortencioflix.tv.data.HomeLayout.apply(Addons.filterVodRows(s))) {
                val occurrence = duplicates[title] ?: 0
                duplicates[title] = occurrence + 1
                next.add(HomeRow("section:$occurrence:$title", 1, title = title, items = items.toList()))
            }
            val previous = rows
            // RecyclerView can preserve the old first visible shortcut when a hero is
            // inserted above it. Reveal the new hero only when the user was at the top.
            val list = rowsView
            val manager = list?.layoutManager as? LinearLayoutManager
            val revealHero = next.firstOrNull()?.type == 0 && previous.firstOrNull()?.type != 0 &&
                (list == null || !list.canScrollVertically(-1))
            val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
                override fun getOldListSize() = previous.size
                override fun getNewListSize() = next.size
                override fun areItemsTheSame(old: Int, new: Int) = previous[old].key == next[new].key
                override fun areContentsTheSame(old: Int, new: Int) = previous[old] == next[new]
            }, false)
            rows = next
            diff.dispatchUpdatesTo(this)
            if (revealHero) manager?.scrollToPositionWithOffset(0, 0)
        }

        override fun getItemViewType(position: Int) = rows[position].type
        override fun getItemCount() = rows.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inf = LayoutInflater.from(parent.context)
            if (viewType == 0) {
                val v = inf.inflate(R.layout.item_hero, parent, false)
                return HeroVH(v)
            }
            if (viewType == 2) {
                val rv = RecyclerView(parent.context)
                rv.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                rv.setPadding(parent.context.dp(12), parent.context.dp(4), parent.context.dp(12), parent.context.dp(8))
                rv.chipStyle()
                rv.layoutManager = LinearLayoutManager(parent.context, LinearLayoutManager.HORIZONTAL, false)
                return object : RecyclerView.ViewHolder(rv) {}
            }
            if (viewType == 3) return NoticeVH(inf.inflate(R.layout.item_home_notice, parent, false))
            if (viewType == 4) return object : RecyclerView.ViewHolder(inf.inflate(R.layout.item_home_placeholder, parent, false)) {}
            val v = inf.inflate(R.layout.item_row_section, parent, false)
            val list = v.findViewById<RecyclerView>(R.id.section_list)
            list.layoutManager = LinearLayoutManager(parent.context, LinearLayoutManager.HORIZONTAL, false)
            list.setRecycledViewPool(pool)
            return SectionVH(v)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val row = rows[position]
            when (holder) {
                is HeroVH -> row.items.getOrNull(row.selection)?.let { holder.bind(it, row.selection, row.items.size) }
                is NoticeVH -> row.status?.let(holder::bind)
                is SectionVH -> holder.bind(row.key, row.title, row.items)
                else -> if (row.type == 2) {
                    val rv = holder.itemView as RecyclerView
                    val chips = arrayListOf(
                        Row("Explorar", tag = "explore", icon = R.drawable.ic_explore),
                        Row("Filmes", tag = "movie", icon = R.drawable.ic_movie),
                        Row("Séries", tag = "series", icon = R.drawable.ic_tv)
                    )
                    if (row.torbox) chips.add(Row("TorBox", tag = "torbox", icon = R.drawable.ic_download))
                    rv.adapter = RowAdapter(chips, chip = true, onClick = { _, r ->
                        if (r.tag == "torbox") rv.context.startActivity(Intent(rv.context, TorboxActivity::class.java))
                        else if (r.tag == "explore") CatalogActivity.explore(rv.context,
                            if (Addons.allowsVod("movie", "addons")) "movie" else "series")
                        else requireActivity().openCinemaDestination(r.tag as String)
                    })
                }
            }
        }

        override fun onViewDetachedFromWindow(holder: RecyclerView.ViewHolder) {
            super.onViewDetachedFromWindow(holder)
            if (holder is HeroVH) {
                holder.stopMotion()
                if (heroHolder === holder) {
                    heroHolder = null
                    handler.removeCallbacks(rotate)
                }
            }
        }

        override fun onViewAttachedToWindow(holder: RecyclerView.ViewHolder) {
            super.onViewAttachedToWindow(holder)
            if (holder is HeroVH) {
                heroHolder = holder
                scheduleRotation()
            }
        }

        override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
            if (holder is SectionVH) holder.rememberShelf()
            if (holder is HeroVH) {
                holder.stopMotion()
                holder.clearArtwork()
                if (heroHolder === holder) {
                    heroHolder = null
                    handler.removeCallbacks(rotate)
                }
            }
            super.onViewRecycled(holder)
        }
    }

    private inner class NoticeVH(v: View) : RecyclerView.ViewHolder(v) {
        private val title: TextView = v.findViewById(R.id.home_notice_title)
        private val text: TextView = v.findViewById(R.id.home_notice_text)
        private val action: Button = v.findViewById(R.id.home_notice_action)

        init { ViewCompat.setAccessibilityHeading(title, true) }

        fun bind(status: HomeCatalogueStatus) {
            val (heading, message, label) = when (status) {
                HomeCatalogueStatus.LOADING -> Triple(R.string.home_loading_title, R.string.home_loading_text, 0)
                HomeCatalogueStatus.SAVED -> Triple(R.string.home_cached_title, R.string.home_cached_text, R.string.home_retry)
                HomeCatalogueStatus.NO_SOURCES -> Triple(R.string.home_no_sources_title, R.string.home_no_sources_text, R.string.home_manage_sources)
                HomeCatalogueStatus.UNAVAILABLE -> Triple(R.string.home_unavailable_title,
                    if (Addons.permitsMetadataCatalogues()) R.string.home_unavailable_text else R.string.catalogue_direct_empty,
                    R.string.home_retry)
                HomeCatalogueStatus.REMOVED -> Triple(R.string.catalogue_source_removed, R.string.catalogue_choose_source, R.string.catalogue_change_scope)
                HomeCatalogueStatus.READY -> return
            }
            title.setText(heading)
            text.setText(message)
            action.visibility = if (label == 0) View.GONE else View.VISIBLE
            if (label != 0) action.setText(label)
            action.setOnClickListener {
                if (status == HomeCatalogueStatus.REMOVED) {
                    SettingsActivity.openCatalogue(itemView.context)
                } else if (status == HomeCatalogueStatus.NO_SOURCES) {
                    activity?.let { MobileNav.go(it, "settings") }
                } else load(true)
            }
        }
    }

    private inner class SectionVH(v: View) : RecyclerView.ViewHolder(v) {
        val title: TextView = v.findViewById(R.id.section_title)
        val list: RecyclerView = v.findViewById(R.id.section_list)
        val more: TextView = v.findViewById(R.id.section_more)
        init { ViewCompat.setAccessibilityHeading(title, true) }
        private var shelfKey: String? = null
        private var boundSource = ""
        private var boundItems = emptyList<MetaItem>()

        fun rememberShelf() {
            val key = shelfKey ?: return
            shelfKey = null
            if (boundSource != sourceKey) return
            val layout = list.layoutManager as LinearLayoutManager
            val index = layout.findFirstVisibleItemPosition()
            val child = layout.findViewByPosition(index) ?: return
            val item = boundItems.getOrNull(index) ?: return
            val offset = if (list.layoutDirection == View.LAYOUT_DIRECTION_RTL)
                list.width - list.paddingRight - layout.getDecoratedRight(child)
            else layout.getDecoratedLeft(child) - list.paddingLeft
            shelfAnchors[key] = ShelfAnchor(item.id, item.type, index, offset)
            boundItems = emptyList()
        }

        fun bind(key: String, t: String, items: List<MetaItem>) {
            rememberShelf()
            shelfKey = key
            boundSource = sourceKey
            boundItems = items
            title.text = t
            val ref = Addons.catalogRefs[t]
            more.visibility = if (ref != null || Addons.isXtreamHomeRow(t) || Addons.isM3uHomeRow(t)) View.VISIBLE else View.GONE
            more.setOnClickListener {
                val ctx = context ?: return@setOnClickListener
                when (t) {
                    Addons.XTREAM_MOVIES_ROW -> XtreamActivity.openConfigured(ctx, "movie")
                    Addons.XTREAM_SERIES_ROW -> XtreamActivity.openConfigured(ctx, "series")
                    Addons.M3U_MOVIES_ROW -> CatalogActivity.openM3u(ctx, "movie")
                    Addons.M3U_SERIES_ROW -> CatalogActivity.openM3u(ctx, "series")
                    else -> if (ref != null) CatalogActivity.openRef(ctx, ref, t)
                }
            }
            val isContinue = t == CONTINUE
            // Adaptador novo por fila: o comportamento muda consoante a fila.
            list.adapter = if (isContinue) PosterAdapter(items, onLong = { m ->
                continueMenu(requireContext(), m) {
                    continueItems = continueItems.filter { it.id != m.id }
                    adapter.rebuild()
                }
            }) { openMeta(it, play = resumeOnTap()) }.apply { panoramic = true } else if (t == NEW_EPS) PosterAdapter(items) { openMeta(it) } else PosterAdapter(items) { openMeta(it) }
            val anchor = shelfAnchors[key]
            val index = if (anchor == null) 0 else items.indexOfFirst {
                it.id == anchor.id && it.type == anchor.type
            }.takeIf { it >= 0 } ?: anchor.index.coerceAtMost(items.lastIndex)
            if (items.isNotEmpty()) (list.layoutManager as LinearLayoutManager)
                .scrollToPositionWithOffset(index, anchor?.offset ?: 0)
        }
    }

    private fun heroStep(dir: Int) {
        if (hero.size < 2) return
        heroControlledByUser = true
        heroIndex = (heroIndex + dir + hero.size) % hero.size
        adapter.updateHeroRow()
        scheduleRotation()
    }

    private fun allowsRotation() =
        autoRotationEnabled && !heroControlledByUser && isResumed &&
            heroHolder?.itemView?.hasFocus() != true && context?.allowsEditorialMotion() == true

    private fun scheduleRotation() {
        handler.removeCallbacks(rotate)
        if (hero.size > 1 && heroHolder != null && allowsRotation()) handler.postDelayed(rotate, HERO_ROTATION_MS)
    }

    private inner class HeroVH(v: View) : RecyclerView.ViewHolder(v) {
        private val controls: android.widget.LinearLayout = v.findViewById(R.id.hero_dots)
        private val position: TextView = v.findViewById(R.id.hero_position)
        private var lastMode: CinemaHeroLayout.Mode? = null

        init {
            val composition: android.widget.LinearLayout = v.findViewById(R.id.hero_composition)
            val stage: View = v.findViewById(R.id.hero_stage)
            val editorial: View = v.findViewById(R.id.hero_editorial)
            composition.addOnLayoutChangeListener { view, left, _, right, _, _, _, _, _ ->
                val width = right - left
                if (width <= 0) return@addOnLayoutChangeListener
                val ctx = view.context
                val density = ctx.resources.displayMetrics.density
                val config = ctx.resources.configuration
                val mode = CinemaHeroLayout.resolve((width / density).toInt(), config.screenHeightDp,
                    config.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE, config.fontScale)
                if (lastMode == mode) return@addOnLayoutChangeListener
                lastMode = mode
                composition.orientation = if (mode.split) android.widget.LinearLayout.HORIZONTAL else android.widget.LinearLayout.VERTICAL
                stage.visibility = if (mode.compact && !mode.split) View.GONE else View.VISIBLE
                if (mode.split) {
                    stage.layoutParams = android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, if (mode.compact) .8f else 1.08f)
                    editorial.layoutParams = android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, if (mode.compact) 1.2f else 1f)
                } else {
                    val overlap = ctx.dp(mode.overlapDp)
                    stage.layoutParams = android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ctx.dp(mode.stageHeightDp) + overlap / 2)
                    editorial.layoutParams = android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = -overlap }
                }
                layoutControls(mode)
            }
            for ((id, direction) in listOf(R.id.hero_previous to -1, R.id.hero_next to 1)) {
                v.findViewById<View>(id).apply {
                    setOnTouchListener { _, event ->
                        if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                            heroControlledByUser = true
                            handler.removeCallbacks(rotate)
                        }
                        false // Keep normal click, keyboard and accessibility dispatch.
                    }
                    setOnClickListener { heroStep(direction) }
                }
            }
            val gestures = android.view.GestureDetector(v.context, object : android.view.GestureDetector.SimpleOnGestureListener() {
                override fun onDown(e: android.view.MotionEvent): Boolean {
                    heroControlledByUser = true
                    handler.removeCallbacks(rotate)
                    return true
                }

                override fun onSingleTapUp(e: android.view.MotionEvent) = stage.performClick()

                override fun onFling(
                    e1: android.view.MotionEvent?, e2: android.view.MotionEvent, velocityX: Float, velocityY: Float,
                ): Boolean {
                    if (kotlin.math.abs(velocityX) <= maxOf(kotlin.math.abs(velocityY), 600f)) return false
                    heroStep(if (velocityX < 0) 1 else -1)
                    return true
                }
            })
            stage.setOnTouchListener { _, event -> gestures.onTouchEvent(event) }
        }
        private fun layoutControls(mode: CinemaHeroLayout.Mode) {
            val ctx = itemView.context
            val inline = mode.inline
            val row = itemView.findViewById<android.widget.LinearLayout>(R.id.hero_controls)
            row.orientation = if (inline) android.widget.LinearLayout.HORIZONTAL else android.widget.LinearLayout.VERTICAL
            val details = itemView.findViewById<Button>(R.id.hero_details)
            details.layoutParams = (details.layoutParams as android.widget.LinearLayout.LayoutParams).apply {
                width = if (inline) 0 else ViewGroup.LayoutParams.MATCH_PARENT
                weight = if (inline) 1f else 0f
                topMargin = if (inline) 0 else ctx.dp(10)
                gravity = android.view.Gravity.START
            }
            details.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, if (inline) 0 else R.drawable.ic_chevron, 0)
            controls.layoutParams = (controls.layoutParams as android.widget.LinearLayout.LayoutParams).apply {
                width = if (inline) ViewGroup.LayoutParams.WRAP_CONTENT else ViewGroup.LayoutParams.MATCH_PARENT
                topMargin = if (inline) 0 else ctx.dp(2)
                marginStart = if (inline) ctx.dp(8) else 0
            }
            row.setPadding(0, if (inline) ctx.dp(8) else 0, 0, 0)
            title.textSize = if (mode.compact) 24f else if (mode.split || mode.densePortrait) 28f else 32f
            title.maxLines = if (mode.split || mode.compact || mode.densePortrait) 2 else 3
            info.maxLines = if (mode.compact || mode.densePortrait) 1 else 2
            desc.maxLines = if (mode.split || mode.densePortrait) 2 else 3
            desc.visibility = if (mode.compact || mode.densePortrait || desc.text.isBlank()) View.GONE else View.VISIBLE
            itemView.findViewById<View>(R.id.hero_kicker).visibility = if (mode.compact || mode.densePortrait) View.GONE else View.VISIBLE
        }

        val image: ImageView = v.findViewById(R.id.hero_image)
        val title: TextView = v.findViewById(R.id.hero_title)
        val info: TextView = v.findViewById(R.id.hero_info)
        val desc: TextView = v.findViewById(R.id.hero_desc)

        private val marks: android.widget.LinearLayout = v.findViewById(R.id.cinema_page_marks)

        private fun updatePageMarks(index: Int, count: Int, animate: Boolean) {
            marks.visibility = if (count > 1 && resources.configuration.orientation ==
                android.content.res.Configuration.ORIENTATION_PORTRAIT) View.VISIBLE else View.GONE
            if (marks.visibility != View.VISIBLE) return
            val ctx = marks.context
            if (marks.childCount != count) {
                marks.removeAllViews()
                repeat(count) {
                    val mark = View(ctx).apply {
                        background = android.graphics.drawable.GradientDrawable().apply {
                            cornerRadius = ctx.dp(2).toFloat()
                            setColor(ContextCompat.getColor(ctx, R.color.cinema_amber))
                        }
                    }
                    marks.addView(mark, android.widget.LinearLayout.LayoutParams(ctx.dp(14), ctx.dp(4)).apply {
                        marginEnd = ctx.dp(3)
                    })
                }
            }
            for (i in 0 until count) {
                val mark = marks.getChildAt(i)
                val scale = if (i == index) 1f else .30f
                val opacity = if (i == index) 1f else .45f
                mark.animate().cancel()
                if (animate) mark.animate().scaleX(scale).alpha(opacity).setDuration(190).start()
                else {
                    mark.scaleX = scale
                    mark.alpha = opacity
                }
            }
        }

        fun stopMotion(resetMarks: Boolean = true) {
            if (resetMarks) for (i in 0 until marks.childCount) {
                val mark = marks.getChildAt(i)
                mark.animate().cancel()
                mark.scaleX = if (i == heroIndex) 1f else .30f
                mark.alpha = if (i == heroIndex) 1f else .45f
            }
            image.animate().cancel()
            image.scaleX = 1f
            image.scaleY = 1f
            for (t in listOf(title, info, desc)) {
                t.animate().cancel()
                t.alpha = 1f
                t.translationY = 0f
            }
        }

        private var bound: MetaItem? = null

        fun clearArtwork() {
            bound = null
            image.dispose()
            image.setImageDrawable(null)
        }

        fun bind(m: MetaItem, index: Int, count: Int) {
            val ctx = itemView.context
            val motion = ctx.allowsEditorialMotion()
            val bg = when {
                m.background.isNotEmpty() -> m.background
                m.poster.isNotEmpty() -> m.poster
                m.id.startsWith("tt") -> "https://images.metahub.space/background/medium/${m.id}/img"
                else -> ""
            }
            val changed = bound?.let { it.id != m.id || it.type != m.type } ?: true
            val reload = bound != m
            bound = m
            stopMotion(resetMarks = false)
            val posterOnly = m.background.isBlank() && m.poster.isNotBlank()
            image.scaleType = if (posterOnly) ImageView.ScaleType.FIT_CENTER else ImageView.ScaleType.CENTER_CROP
            if (reload) image.load(bg.ifBlank { null }) {
                crossfade(if (motion) 200 else 0)
                if (changed && motion && !posterOnly) listener(onSuccess = { _, _ ->
                    if (bound == m && image.isAttachedToWindow && isResumed && ctx.allowsEditorialMotion()) {
                        image.scaleX = 1.045f
                        image.scaleY = 1.045f
                        image.animate().scaleX(1f).scaleY(1f).setDuration(460).start()
                    }
                })
            }
            if (motion && changed) {
                for ((i, t) in listOf(title, info, desc).withIndex()) {
                    t.alpha = 0f
                    t.translationY = ctx.dp(8).toFloat()
                    t.animate().alpha(1f).translationY(0f).setStartDelay(60L * i).setDuration(280).start()
                }
            }
            controls.visibility = if (count > 1) View.VISIBLE else View.GONE
            updatePageMarks(index, count, motion && changed)
            position.text = getString(R.string.home_hero_count, index + 1, count)
            position.contentDescription = getString(R.string.home_select_hero, index + 1, count)
            title.text = m.name
            info.text = listOf(if (m.type == "series") "Série" else "Filme", m.info).filter { it.isNotEmpty() }.joinToString("   ·   ")
            desc.text = m.description
            desc.visibility = if (m.description.isBlank() || lastMode?.compact == true || lastMode?.densePortrait == true) View.GONE else View.VISIBLE
            itemView.findViewById<View>(R.id.hero_details).setOnClickListener { openMeta(m) }
            itemView.findViewById<View>(R.id.hero_stage).apply {
                setOnClickListener { openMeta(m) }
                isFocusable = false
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            }
        }
    }
}

// ---------------- Biblioteca (telemóvel) ----------------

class LibraryFragment : Fragment() {
    private enum class Filter(val label: Int) {
        ALL(R.string.library_all),
        MOVIES(R.string.library_movies),
        SERIES(R.string.library_series),
        IN_PROGRESS(R.string.library_in_progress);

        fun matches(item: MetaItem): Boolean = when (this) {
            MOVIES -> item.type == "movie"
            SERIES -> item.type == "series"
            else -> true
        }
    }

    private lateinit var grid: RecyclerView
    private lateinit var adapter: MetaGridAdapter
    private var contIds: Set<String> = emptySet()
    private var filter = Filter.ALL
    private var sortAz = false
    private var cont: List<MetaItem> = emptyList()
    private var lib: List<MetaItem> = emptyList()
    private var reloadJob: Job? = null
    private var loaded = false
    private var failed = false
    private var libraryProfile: String? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        RecyclerView(requireContext()).apply {
            id = R.id.library_grid
            clipToPadding = false
            setPadding(context.dp(16), context.dp(8), context.dp(16), context.dp(16))
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        grid = view as RecyclerView
        val ctx = view.context
        val available = resources.displayMetrics.widthPixels - ctx.dp(32)
        val span = (available / ctx.dp((120 * Prefs.posterScale()).toInt())).coerceAtLeast(2)
        adapter = MetaGridAdapter({ available / span }, { m ->
            openMeta(m, play = m.id in contIds && resumeOnTap())
        }, { m ->
            if (m.id in contIds) continueMenu(ctx, m) { reload() }
        }, ::selectChip)
        grid.layoutManager = GridLayoutManager(ctx, span).apply { spanSizeLookup = adapter.spanLookup(span) }
        grid.adapter = adapter
        ensureLibraryProfile()
        filter = Filter.values().firstOrNull { it.name == Prefs.str("libraryFilter") } ?: Filter.ALL
        sortAz = Prefs.str("librarySort") == "az"
        render()
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun selectChip(label: String) {
        val selection = label.removePrefix("● ")
        val selectedFilter = Filter.values().firstOrNull { getString(it.label) == selection }
        if (selectedFilter != null) {
            filter = selectedFilter
            Prefs.put("libraryFilter", filter.name)
        } else {
            sortAz = !sortAz
            Prefs.put("librarySort", if (sortAz) "az" else "recent")
        }
        render()
    }

    private fun ensureLibraryProfile() {
        val profile = Prefs.profileId
        if (libraryProfile == profile) return
        libraryProfile = profile
        cont = emptyList()
        lib = emptyList()
        contIds = emptySet()
        loaded = false
        failed = false
        filter = Filter.values().firstOrNull { it.name == Prefs.str("libraryFilter") } ?: Filter.ALL
        sortAz = Prefs.str("librarySort") == "az"
    }

    override fun onDestroyView() {
        reloadJob?.cancel()
        reloadJob = null
        grid.adapter = null
        super.onDestroyView()
    }

    private fun reload() {
        reloadJob?.cancel()
        ensureLibraryProfile()
        reloadJob = viewLifecycleOwner.lifecycleScope.launch {
            val profile = Prefs.profileId
            failed = false
            render()
            try {
                val result = withContext(Dispatchers.IO) { HomeData.continueItems() to (if (Addons.permitsMetadataCatalogues()) Stremio.libraryItems() else emptyList()) }
                if (profile != Prefs.profileId) return@launch
                cont = result.first
                lib = Addons.filterVodRows(listOf("library" to result.second)).flatMap { it.second }
                contIds = cont.map { it.id }.toSet()
                loaded = true
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (profile != Prefs.profileId) return@launch
                failed = true
            }
            if (profile == Prefs.profileId) render()
        }
    }

    private fun render() {
        val entries = ArrayList<Any>()
        entries.add(getString(R.string.library_title))
        entries.add(LibrarySummary(getString(R.string.cinema_library_profile, Prefs.currentProfile().name),
            if (loaded && !failed) getString(R.string.cinema_library_counts, cont.size, lib.size) else ""))
        val chips = Filter.values().map { if (it == filter) "● ${getString(it.label)}" else getString(it.label) }
        entries.add(ChipsRow(chips + getString(if (sortAz) R.string.library_sort_az else R.string.library_sort_recent)))
        val continuing = cont.filter(filter::matches)
        val saved = if (filter == Filter.IN_PROGRESS) emptyList() else lib.filter { it.id !in contIds && filter.matches(it) }
        val ordered = if (sortAz) saved.sortedBy { it.name.lowercase() } else saved
        if (continuing.isNotEmpty()) {
            entries.add(getString(R.string.library_continue))
            entries.addAll(continuing)
        }
        if (ordered.isNotEmpty()) {
            entries.add(getString(R.string.library_saved, ordered.size))
            entries.addAll(ordered)
        }
        if (continuing.isEmpty() && ordered.isEmpty()) entries.add(emptyMessage())
        adapter.entries = entries
    }

    private fun emptyMessage(): LibraryMessage = when {
        failed -> LibraryMessage(R.string.library_error, R.string.library_error_body, R.string.home_retry, ::reload)
        !loaded -> LibraryMessage(R.string.library_loading, R.string.library_loading_body)
        filter != Filter.ALL -> LibraryMessage(R.string.library_filtered, R.string.library_filtered_body, R.string.library_show_all) {
            selectChip(getString(R.string.library_all))
        }
        !Stremio.loggedIn -> LibraryMessage(R.string.library_disconnected, R.string.library_disconnected_body, R.string.library_settings) {
            activity?.let { MobileNav.go(it, "settings") }
        }
        else -> LibraryMessage(R.string.library_empty, R.string.library_empty_body)
    }
}
