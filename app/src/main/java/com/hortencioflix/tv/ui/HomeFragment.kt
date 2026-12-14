package com.hortencioflix.tv.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.leanback.app.BrowseSupportFragment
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeFragment : BrowseSupportFragment() {
    private class SpotlightRow(adapter: ArrayObjectAdapter) : ListRow(HeaderItem(4L, "Em destaque"), adapter)

    private data class FocusOrigin(
        val row: ListRow, val item: MetaItem,
        val shelf: java.lang.ref.WeakReference<androidx.leanback.widget.ListRowPresenter.ViewHolder>
    )
    private var returnTo: FocusOrigin? = null
    private val rowsAdapter = ArrayObjectAdapter(ClassPresenterSelector().apply {
        addClassPresenter(ListRow::class.java, ListRowPresenter())
        addClassPresenter(SpotlightRow::class.java, ListRowPresenter(FocusHighlight.ZOOM_FACTOR_NONE, false))
    })
    private val continueAdapter = ArrayObjectAdapter(CardPresenter())
    private val continueRow = ListRow(HeaderItem(1L, "Continuar a ver"), continueAdapter)
    private val spotlightAdapter = ArrayObjectAdapter(TvSpotlightPresenter())
    private val spotlightRow = SpotlightRow(spotlightAdapter)
    private var loaded = false
    private var loading = false
    private var isTv = true
    private var loadJob: Job? = null
    private var continueJob: Job? = null
    private var sourceKey = ""
    private var generation = 0

    private fun currentSourceKey(): String = listOf(
        Prefs.profileId, Prefs.isKids.toString(), Addons.vodSource("movie"), Addons.vodSource("series"),
        com.hortencioflix.tv.data.Iptv.lists().map {
            com.hortencioflix.tv.data.Xtream.fromListUrl(it.url)?.accountId
                ?: java.security.MessageDigest.getInstance("SHA-256")
                    .digest(it.url.toByteArray(Charsets.UTF_8)).joinToString("") { b -> "%02x".format(b.toInt() and 255) }
        }.distinct().sorted().joinToString(",")
    ).joinToString("|")

    private fun appTitle(suffix: String = ""): String? = if (isTv) getString(R.string.app_name) + suffix else null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isTv = requireContext().packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        title = appTitle()
        headersState = HEADERS_DISABLED
        isHeadersTransitionOnBackEnabled = false
        brandColor = requireContext().themeColor(R.attr.hfBgSolid)
        if (isTv) badgeDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.logo_wordmark)
        searchAffordanceColor = requireContext().themeColor(R.attr.hfAccent)
        adapter = rowsAdapter
        // No telemóvel o título fica por cima dos cartazes ao deslizar: só o mostramos na TV.
        if (isTv) setOnSearchClickedListener { startActivity(Intent(requireContext(), SearchActivity::class.java)) }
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
        val actions = ArrayObjectAdapter(ActionPresenter())
        actions.add(ActionItem("search", getString(R.string.tv_home_search)))
        actions.add(ActionItem("live", getString(R.string.tv_home_live)))
        if (isTv) actions.add(ActionItem("library", getString(R.string.library_title)))
        actions.add(ActionItem("explore", getString(R.string.tv_home_explore)))
        if (!Prefs.isKids) actions.add(ActionItem("xtreamVod", "Filmes e séries Xtream"))
        if (Prefs.torboxKey.isNotEmpty()) actions.add(ActionItem("torbox", getString(R.string.tv_home_torbox)))
        actions.add(ActionItem("settings", getString(R.string.tv_home_settings)))
        actions.add(ActionItem("reload", getString(R.string.tv_home_reload)))
        rowsAdapter.add(ListRow(HeaderItem(0L, getString(R.string.tv_home_navigation)), actions))
        load(false)
    }

    override fun onResume() {
        super.onResume()
        if (sourceKey != currentSourceKey()) {
            returnTo = null
            load(false)
        } else if (loaded) refreshContinue()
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
        continueJob = lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) {
                HomeData.continueItems()
            }
            if (request != generation || !isAdded) return@launch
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
            if (items.isNotEmpty() && idx < 0) rowsAdapter.add(if (rowsAdapter.indexOf(spotlightRow) >= 0) 2 else 1, continueRow)
            // Leanback keeps unchanged holders focused. Only restore the shelf we actually replaced.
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
        while (rowsAdapter.size() > 1) rowsAdapter.removeItems(1, rowsAdapter.size() - 1)
        val spotlight = visibleRows.asSequence().flatMap { it.second.asSequence() }
            .firstOrNull { it.background.isNotBlank() && (it.type == "movie" || it.type == "series") }
        spotlightAdapter.clear()
        if (isTv && spotlight != null) {
            spotlightAdapter.add(spotlight)
            rowsAdapter.add(spotlightRow)
        }
        var id = 10L
        // Início personalizado (Definições › Organizar o Início)
        val all = (if (visibleLibrary.isNotEmpty()) listOf("A minha biblioteca" to visibleLibrary) else emptyList()) + visibleRows
        for ((t, items) in com.hortencioflix.tv.data.HomeLayout.apply(all)) {
            if (t == "A minha biblioteca" && items === visibleLibrary) {
                val a = ArrayObjectAdapter(CardPresenter())
                a.addAll(0, visibleLibrary)
                rowsAdapter.add(ListRow(HeaderItem(2L, t), a))
                continue
            }
            val sel = ClassPresenterSelector()
            sel.addClassPresenter(MetaItem::class.java, CardPresenter())
            sel.addClassPresenter(ActionItem::class.java, ActionPresenter())
            val a = ArrayObjectAdapter(sel)
            a.addAll(0, items)
            if (Addons.isXtreamHomeRow(t) || Addons.isM3uHomeRow(t) || Addons.catalogRefs[t] != null) a.add(ActionItem("more:$t", "Ver tudo ›"))
            rowsAdapter.add(ListRow(HeaderItem(id++, t), a))
        }
        refreshContinue()
    }

    private fun load(forceSync: Boolean) {
        val key = currentSourceKey()
        if (loading && sourceKey == key) return
        if (sourceKey != key) {
            loadJob?.cancel()
            continueJob?.cancel()
            loaded = false
            while (rowsAdapter.size() > 1) rowsAdapter.removeItems(1, rowsAdapter.size() - 1)
        }
        sourceKey = key
        val request = ++generation
        loading = true
        title = appTitle("  ·  a carregar…")
        loadJob = lifecycleScope.launch {
            try {
                if (!loaded && !forceSync) {
                    val cached = withContext(Dispatchers.IO) { HomeData.loadRows() }
                    if (cached.isNotEmpty()) showRows(cached, emptyList())
                }
                withContext(Dispatchers.IO) { HomeData.syncIfNeeded(forceSync) }
                val fresh = Addons.homeRows()
                if (request != generation || key != currentSourceKey()) return@launch
                if (fresh.isNotEmpty()) withContext(Dispatchers.IO) { HomeData.saveRows(fresh) }
                val rows = if (fresh.isEmpty()) withContext(Dispatchers.IO) { HomeData.loadRows() } else fresh
                val lib = withContext(Dispatchers.IO) { Stremio.libraryItems() }
                if (request != generation || key != currentSourceKey() || !isAdded) return@launch
                showRows(rows, lib)
                if (rows.isEmpty()) {
                    requireContext().toast("Sem catálogos. Verifica a ligação à Internet ou os add-ons nas Definições.")
                }
                loaded = true
                refreshContinue()
                val eps = withContext(Dispatchers.IO) { try { HomeData.newEpisodes() } catch (e: Exception) { emptyList() } }
                if (request != generation || key != currentSourceKey() || !isAdded) return@launch
                val visibleEpisodes = Addons.filterVodRows(listOf("episodes" to eps)).flatMap { it.second }
                if (visibleEpisodes.isNotEmpty()) {
                    val a = ArrayObjectAdapter(CardPresenter())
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
                    if (isAdded) title = appTitle()
                }
            }
        }
    }
}
