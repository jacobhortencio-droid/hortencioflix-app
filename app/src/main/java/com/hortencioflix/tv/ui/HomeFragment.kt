package com.hortencioflix.tv.ui

import android.content.Intent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.os.Bundle
import androidx.leanback.app.RowsSupportFragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.ClassPresenterSelector
import androidx.leanback.widget.FocusHighlight
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.lifecycle.lifecycleScope
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.ActionItem
import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.HomeData
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.Stremio
import androidx.core.view.isVisible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeFragment : RowsSupportFragment() {
    private class SpotlightRow(adapter: ArrayObjectAdapter) : ListRow(adapter)

    private data class FocusOrigin(
        val row: ListRow, val item: MetaItem,
        val shelf: java.lang.ref.WeakReference<androidx.leanback.widget.ListRowPresenter.ViewHolder>
    )
    private var returnTo: FocusOrigin? = null
    private val rowsAdapter by lazy {
        // Cinema cards expand within a reserved slot; Leanback zoom would overlap neighbouring slots.
        val zoom = FocusHighlight.ZOOM_FACTOR_NONE
        ArrayObjectAdapter(ClassPresenterSelector().apply {
            addClassPresenter(ListRow::class.java, ListRowPresenter(zoom, false))
            addClassPresenter(SpotlightRow::class.java, ListRowPresenter(FocusHighlight.ZOOM_FACTOR_NONE, false))
        })
    }
    private val continueAdapter = ArrayObjectAdapter(CinemaTvCardPresenter(panoramic = true))
    private val continueRow = ListRow(HeaderItem(1L, "Continuar a ver"), continueAdapter)
    private val spotlightAdapter = ArrayObjectAdapter(TvSpotlightPresenter())
    private val spotlightRow = SpotlightRow(spotlightAdapter)
    private var loaded = false
    private var loading = false
    private var loadJob: Job? = null
    private var continueJob: Job? = null
    private var sourceKey = ""
    private var stopCatalogueWatch: (() -> Unit)? = null
    private var generation = 0
    private var renderedRows: List<Pair<String, List<MetaItem>>>? = null
    private var renderedLibrary: List<MetaItem>? = null

    private fun currentSourceKey(): String = listOf(
        Addons.vodScopeKey(), Prefs.isKids.toString(),
        com.hortencioflix.tv.data.Iptv.lists().map {
            com.hortencioflix.tv.data.Xtream.fromListUrl(it.url)?.accountId
                ?: java.security.MessageDigest.getInstance("SHA-256")
                    .digest(it.url.toByteArray(Charsets.UTF_8)).joinToString("") { b -> "%02x".format(b.toInt() and 255) }
        }.distinct().sorted().joinToString(",")
    ).joinToString("|")

    private fun updateMessage() {
        val host = activity ?: return
        val panel = host.findViewById<View>(R.id.cinema_tv_catalogue_notice) ?: return
        val message = host.findViewById<TextView>(R.id.cinema_tv_message)
        val retry = host.findViewById<View>(R.id.cinema_tv_catalogue_retry)
        host.window.decorView.bindCatalogueScope()
        val removed = Addons.selectedXtreamMissing()
        panel.isVisible = removed || rowsAdapter.size() == 0
        if (!panel.isVisible) return
        retry.isVisible = !loading && !removed
        message.setText(when {
            removed -> R.string.catalogue_choose_source
            loading -> R.string.cinema_tv_loading
            !Addons.permitsMetadataCatalogues() -> R.string.catalogue_direct_empty
            else -> R.string.cinema_tv_empty
        })
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val menu = requireActivity().findViewById<LinearLayout>(R.id.cinema_tv_menu)
        androidx.core.view.ViewCompat.setAccessibilityPaneTitle(menu, getString(R.string.tv_home_navigation))
        menu.removeAllViews()
        val home = menu.cinemaTab(R.string.cinema_home_tab, R.drawable.ic_home, current = true) {
            if (rowsAdapter.size() > 0) {
                setSelectedPosition(0, false)
                view.requestFocus()
            } else load(true)
        }
        menu.cinemaTab(R.string.cinema_movies_tab) { requireActivity().openCinemaDestination("movie") }
        menu.cinemaTab(R.string.cinema_series_tab) { requireActivity().openCinemaDestination("series") }
        menu.cinemaTab(R.string.tv_home_search, R.drawable.ic_search) { action("search") }
        menu.cinemaTab(R.string.library_title, R.drawable.ic_library) { action("library") }
        menu.cinemaTab(R.string.tv_home_live, R.drawable.ic_live) { action("live") }
        menu.cinemaTab(R.string.tv_home_settings, R.drawable.ic_settings) { action("settings") }
        menu.cinemaTab(R.string.cinema_more, R.drawable.ic_more) {
            val options = mutableListOf<Pair<Int, String>>()
            if (Addons.permitsMetadataCatalogues()) options.add(R.string.tv_home_explore to "explore")
            if (!Prefs.isKids) options.add(R.string.cinema_xtream_tab to "xtreamVod")
            if (Addons.permitsMetadataCatalogues() && Prefs.torboxKey.isNotEmpty()) options.add(R.string.tv_home_torbox to "torbox")
            options.add(R.string.tv_home_reload to "reload")
            requireActivity().glassChoice(getString(R.string.cinema_more), options.map { getString(it.first) }) {
                action(options[it].second)
            }
        }
        // A mouse or touchpad can leave a TV in touch mode across activity launches.
        home.isFocusableInTouchMode = true
        if (savedInstanceState == null) home.requestFocus()
        requireActivity().findViewById<View>(R.id.cinema_tv_catalogue_retry).setOnClickListener {
            // The button hides during loading; return focus to a stable navigation target first.
            home.requestFocus()
            load(true)
        }
        updateMessage()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        adapter = rowsAdapter
        onItemViewClickedListener = OnItemViewClickedListener { _, item, rowHolder, row ->
            when (item) {
                is MetaItem -> {
                    if (row is ListRow && rowHolder is ListRowPresenter.ViewHolder) {
                        returnTo = FocusOrigin(row, item, java.lang.ref.WeakReference(rowHolder))
                    }
                    DetailsActivity.open(requireContext(), item)
                }
                is ActionItem -> action(item.key)
            }
        }
        load(false)
    }

    override fun onResume() {
        super.onResume()
        stopCatalogueWatch?.invoke()
        stopCatalogueWatch = Prefs.observeCatalogueChanges {
            if (isResumed && sourceKey != currentSourceKey()) { returnTo = null; load(false) }
        }
        requireActivity().findViewById<TextView>(R.id.cinema_tv_profile).apply {
            val name = Prefs.currentProfile().name
            text = name.trim().take(1).uppercase().ifEmpty { "P" }
            contentDescription = getString(R.string.home_switch_profile, name)
            setOnClickListener { activity?.let { Profiles.pick(it) } }
        }
        if (sourceKey != currentSourceKey()) {
            returnTo = null
            load(false)
        } else if (loaded) refreshContinue()
    }

    override fun onPause() {
        stopCatalogueWatch?.invoke()
        stopCatalogueWatch = null
        super.onPause()
    }

    private fun action(key: String) {
        val ctx = requireContext()
        when (key) {
            "search" -> startActivity(Intent(ctx, SearchActivity::class.java))
            "live" -> startActivity(Intent(ctx, IptvActivity::class.java))
            "library" -> startActivity(Intent(ctx, TvLibraryActivity::class.java))
            "settings" -> startActivity(Intent(ctx, SettingsActivity::class.java))
            "reload" -> load(true)
            "explore" -> CatalogActivity.explore(ctx)
            "xtreamVod" -> XtreamActivity.openConfigured(ctx)
            "torbox" -> startActivity(Intent(ctx, TorboxActivity::class.java))
            else -> if (key.startsWith("more:")) {
                val t = key.removePrefix("more:")
                when (t) {
                    Addons.XTREAM_MOVIES_ROW -> XtreamActivity.openConfigured(ctx, "movie")
                    Addons.XTREAM_SERIES_ROW -> XtreamActivity.openConfigured(ctx, "series")
                    Addons.M3U_MOVIES_ROW -> CatalogActivity.openM3u(ctx, "movie")
                    Addons.M3U_SERIES_ROW -> CatalogActivity.openM3u(ctx, "series")
                    else -> Addons.catalogRefs[t]?.let { CatalogActivity.openRef(ctx, it, t) }
                }
            }
        }
    }

    private fun refreshContinue() {
        continueJob?.cancel()
        val request = generation
        val scope = currentSourceKey()
        continueJob = lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) {
                HomeData.continueItems()
            }
            if (request != generation || !isAdded || scope != currentSourceKey()) return@launch
            val origin = returnTo
            returnTo = null
            val shelf = origin?.shelf?.get()?.gridView
            val previousColumn = shelf?.selectedPosition
            if (continueAdapter.size() == items.size && items.indices.all { continueAdapter.get(it) == items[it] }) {
                return@launch
            }
            continueAdapter.clear()
            continueAdapter.addAll(0, items)
            val idx = rowsAdapter.indexOf(continueRow)
            if (items.isEmpty() && idx >= 0) rowsAdapter.remove(continueRow)
            if (items.isNotEmpty() && idx < 0) rowsAdapter.add(if (rowsAdapter.indexOf(spotlightRow) >= 0) 1 else 0, continueRow)
            // Leanback keeps unchanged holders focused. Only restore the shelf we actually replaced.
            updateMessage()
            if (origin != null && origin.row === continueRow && shelf != null && previousColumn != null &&
                idx >= 0 && items.isNotEmpty() && isResumed && shelf.isAttachedToWindow && shelf.hasFocus()) {
                val column = items.indexOfFirst { it.id == origin.item.id && it.type == origin.item.type }
                shelf.setSelectedPosition(if (column >= 0) column else previousColumn.coerceIn(items.indices))
            }
        }
    }

    private fun showRows(rows: List<Pair<String, List<MetaItem>>>, lib: List<MetaItem>) {
        val visibleRows = Addons.filterVodRows(rows)
        val visibleLibrary = Addons.filterVodRows(listOf("library" to lib)).flatMap { it.second }
        if (visibleRows == renderedRows && visibleLibrary == renderedLibrary) {
            updateMessage()
            refreshContinue()
            return
        }
        val previousSpotlight = if (spotlightAdapter.size() > 0) spotlightAdapter.get(0) as? MetaItem else null
        renderedRows = visibleRows
        renderedLibrary = visibleLibrary
        rowsAdapter.clear()
        val candidates = visibleRows.asSequence().flatMap { it.second.asSequence() }
            .filter { it.type == "movie" || it.type == "series" }
        val spotlight = previousSpotlight?.let { previous ->
            candidates.firstOrNull { it.id == previous.id && it.type == previous.type }
        } ?: candidates.firstOrNull { it.background.isNotBlank() }
            ?: candidates.firstOrNull { it.poster.isNotBlank() } ?: candidates.firstOrNull()
        spotlightAdapter.clear()
        if (spotlight != null) {
            spotlightAdapter.add(spotlight)
            rowsAdapter.add(spotlightRow)
        }
        var id = 10L
        // Início personalizado (Definições › Organizar o Início)
        val all = (if (visibleLibrary.isNotEmpty()) listOf("A minha biblioteca" to visibleLibrary) else emptyList()) + visibleRows
        for ((t, items) in com.hortencioflix.tv.data.HomeLayout.apply(all)) {
            if (t == "A minha biblioteca" && items === visibleLibrary) {
                val a = ArrayObjectAdapter(CinemaTvCardPresenter())
                a.addAll(0, visibleLibrary)
                rowsAdapter.add(ListRow(HeaderItem(2L, t), a))
                continue
            }
            val sel = ClassPresenterSelector()
            sel.addClassPresenter(MetaItem::class.java, CinemaTvCardPresenter())
            sel.addClassPresenter(ActionItem::class.java, ActionPresenter())
            val a = ArrayObjectAdapter(sel)
            a.addAll(0, items)
            if (Addons.isXtreamHomeRow(t) || Addons.isM3uHomeRow(t) || Addons.catalogRefs[t] != null) a.add(ActionItem("more:$t", "Ver tudo ›"))
            rowsAdapter.add(ListRow(HeaderItem(id++, t), a))
        }
        updateMessage()
        refreshContinue()
    }

    private fun load(forceSync: Boolean) {
        val key = currentSourceKey()
        if (loading && sourceKey == key) return
        if (sourceKey != key) {
            loadJob?.cancel()
            continueJob?.cancel()
            loaded = false
            renderedRows = null
            renderedLibrary = null
            rowsAdapter.clear()
            spotlightAdapter.clear()
            continueAdapter.clear()
        }
        sourceKey = key
        val profile = Prefs.profileId
        val request = ++generation
        loading = true
        updateMessage()
        loadJob = lifecycleScope.launch {
            try {
                if (!loaded && !forceSync) {
                    val cached = withContext(Dispatchers.IO) { HomeData.loadRows() }
                    if (request != generation || key != currentSourceKey() || !isAdded) return@launch
                    if (cached.isNotEmpty()) showRows(cached, emptyList())
                }
                withContext(Dispatchers.IO) { HomeData.syncIfNeeded(forceSync) }
                val fresh = Addons.homeRows()
                if (request != generation || key != currentSourceKey()) return@launch
                if (fresh.isNotEmpty()) withContext(Dispatchers.IO) { HomeData.saveRows(fresh, profile) }
                val rows = if (fresh.isEmpty()) withContext(Dispatchers.IO) { HomeData.loadRows() } else fresh
                val lib = withContext(Dispatchers.IO) { if (Addons.permitsMetadataCatalogues()) Stremio.libraryItems() else emptyList() }
                if (request != generation || key != currentSourceKey() || !isAdded) return@launch
                showRows(rows, lib)
                loaded = true
                refreshContinue()
                val eps = withContext(Dispatchers.IO) { try { HomeData.newEpisodes() } catch (e: Exception) { emptyList() } }
                if (request != generation || key != currentSourceKey() || !isAdded) return@launch
                val visibleEpisodes = Addons.filterVodRows(listOf("episodes" to eps)).flatMap { it.second }
                if (visibleEpisodes.isNotEmpty()) {
                    val a = ArrayObjectAdapter(CinemaTvCardPresenter())
                    a.addAll(0, visibleEpisodes)
                    rowsAdapter.add(minOf(2, rowsAdapter.size()), ListRow(HeaderItem(3L, "Novos episódios"), a))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (request == generation) context?.toast("Não foi possível carregar o Início.")
            } finally {
                if (request == generation) {
                    loading = false
                    if (isAdded) updateMessage()
                }
            }
        }
    }
}
