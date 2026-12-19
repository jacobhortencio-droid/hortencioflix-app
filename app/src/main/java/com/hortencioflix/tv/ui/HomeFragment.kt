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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeFragment : BrowseSupportFragment() {
    private class SpotlightRow(adapter: ArrayObjectAdapter) : ListRow(HeaderItem(4L, "Em destaque"), adapter)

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
        onItemViewClickedListener = OnItemViewClickedListener { _, item, _, _ ->
            when (item) {
                is MetaItem -> DetailsActivity.open(requireContext(), item)
                is ActionItem -> action(item.key)
            }
        }
        val actions = ArrayObjectAdapter(ActionPresenter())
        actions.add(ActionItem("search", getString(R.string.tv_home_search)))
        actions.add(ActionItem("live", getString(R.string.tv_home_live)))
        if (!Prefs.isKids && xtreamLists().isNotEmpty()) actions.add(ActionItem("xtream_vod", "Filmes & Séries"))
        if (isTv) actions.add(ActionItem("library", getString(R.string.library_title)))
        actions.add(ActionItem("explore", getString(R.string.tv_home_explore)))
        if (Prefs.torboxKey.isNotEmpty()) actions.add(ActionItem("torbox", getString(R.string.tv_home_torbox)))
        actions.add(ActionItem("settings", getString(R.string.tv_home_settings)))
        actions.add(ActionItem("reload", getString(R.string.tv_home_reload)))
        rowsAdapter.add(ListRow(HeaderItem(0L, getString(R.string.tv_home_navigation)), actions))
        load(false)
    }

    override fun onResume() {
        super.onResume()
        if (loaded) refreshContinue()
    }

    private fun action(key: String) {
        val ctx = requireContext()
        when (key) {
            "search" -> startActivity(Intent(ctx, SearchActivity::class.java))
            "live" -> startActivity(Intent(ctx, IptvActivity::class.java))
            "xtream_vod" -> openXtreamCatalog(ctx)
            "library" -> startActivity(Intent(ctx, TvLibraryActivity::class.java))
            "settings" -> startActivity(Intent(ctx, SettingsActivity::class.java))
            "reload" -> load(true)
            "explore" -> CatalogActivity.explore(ctx)
            "torbox" -> startActivity(Intent(ctx, TorboxActivity::class.java))
            else -> if (key.startsWith("more:")) {
                val t = key.removePrefix("more:")
                Addons.catalogRefs[t]?.let { CatalogActivity.openRef(ctx, it, t) }
            }
        }
    }

    private fun refreshContinue() {
        lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) {
                HomeData.continueItems()
            }
            continueAdapter.clear()
            continueAdapter.addAll(0, items)
            val idx = rowsAdapter.indexOf(continueRow)
            if (items.isEmpty() && idx >= 0) rowsAdapter.remove(continueRow)
            if (items.isNotEmpty() && idx < 0) rowsAdapter.add(if (rowsAdapter.indexOf(spotlightRow) >= 0) 2 else 1, continueRow)
        }
    }

    private fun xtreamLists(): List<Pair<String, String>> {
        val arr = Prefs.iptvLists()
        val out = ArrayList<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val url = o.optString("u").ifEmpty { o.optString("url") }
            if (com.hortencioflix.tv.data.Xtream.fromListUrl(url) != null) {
                out.add(o.optString("n").ifEmpty { o.optString("name").ifEmpty { "Xtream" } } to url)
            }
        }
        return out
    }

    private fun openXtreamCatalog(ctx: android.content.Context) {
        if (Prefs.isKids) { ctx.toast("Catálogo indisponível no perfil infantil."); return }
        val lists = xtreamLists()
        when {
            lists.isEmpty() -> ctx.toast("Nenhuma conta Xtream configurada.")
            lists.size == 1 -> XtreamActivity.open(ctx, lists[0].second, lists[0].first)
            else -> ctx.dialog().setTitle("Escolher conta Xtream")
                .setItems(lists.map { it.first }.toTypedArray()) { _, i ->
                    XtreamActivity.open(ctx, lists[i].second, lists[i].first)
                }.show()
        }
    }

    private fun stableRowId(title: String): Long {
        val ref = Addons.catalogRefs[title]
        val key = if (ref != null) "${ref.base}|${ref.type}|${ref.id}" else "section:$title"
        return 100L + (key.hashCode().toLong() and 0x7FFF_FFFFL)
    }

    private fun showRows(rows: List<Pair<String, List<MetaItem>>>, lib: List<MetaItem>) {
        val prevRow = selectedPosition
        val prevItem = if (prevRow in 0 until rowsAdapter.size()) rowsAdapter.get(prevRow) as? ListRow else null
        val prevRowId = prevItem?.headerItem?.id
        val prevHeader = prevItem?.headerItem?.name
        while (rowsAdapter.size() > 1) rowsAdapter.removeItems(1, rowsAdapter.size() - 1)
        val spotlight = rows.asSequence().flatMap { it.second.asSequence() }
            .firstOrNull { it.background.isNotBlank() && (it.type == "movie" || it.type == "series") }
        spotlightAdapter.clear()
        if (isTv && spotlight != null) {
            spotlightAdapter.add(spotlight)
            rowsAdapter.add(spotlightRow)
        }
        var id = 10L
        // Início personalizado (Definições › Organizar o Início)
        val all = (if (lib.isNotEmpty()) listOf("A minha biblioteca" to lib) else emptyList()) + rows
        for ((t, items) in com.hortencioflix.tv.data.HomeLayout.apply(all)) {
            if (t == "A minha biblioteca" && items === lib) {
                val a = ArrayObjectAdapter(CardPresenter())
                a.addAll(0, lib)
                rowsAdapter.add(ListRow(HeaderItem(2L, t), a))
                continue
            }
            val sel = ClassPresenterSelector()
            sel.addClassPresenter(MetaItem::class.java, CardPresenter())
            sel.addClassPresenter(ActionItem::class.java, ActionPresenter())
            val a = ArrayObjectAdapter(sel)
            a.addAll(0, items)
            if (Addons.catalogRefs[t] != null) a.add(ActionItem("more:$t", "Ver tudo ›"))
            rowsAdapter.add(ListRow(HeaderItem(stableRowId(t), t), a))
        }
        refreshContinue()
        val targetRow = when {
            prevRowId != null -> (0 until rowsAdapter.size()).firstOrNull { (rowsAdapter.get(it) as? ListRow)?.headerItem?.id == prevRowId }
            else -> null
        } ?: when {
            prevHeader != null -> (0 until rowsAdapter.size()).firstOrNull { (rowsAdapter.get(it) as? ListRow)?.headerItem?.name == prevHeader }
            else -> null
        } ?: prevRow
        if (targetRow in 0 until rowsAdapter.size()) setSelectedPosition(targetRow, false)
    }

    private fun load(forceSync: Boolean) {
        if (loading) return
        loading = true
        title = appTitle("  ·  a carregar…")
        lifecycleScope.launch {
            try {
                if (!loaded && !forceSync) {
                    val cached = withContext(Dispatchers.IO) { HomeData.loadRows() }
                    if (cached.isNotEmpty()) showRows(cached, emptyList())
                }
                withContext(Dispatchers.IO) { HomeData.syncIfNeeded(forceSync) }
                val fresh = Addons.homeRows()
                if (fresh.isNotEmpty()) withContext(Dispatchers.IO) { HomeData.saveRows(fresh) }
                val rows = if (fresh.isEmpty()) withContext(Dispatchers.IO) { HomeData.loadRows() } else fresh
                val lib = withContext(Dispatchers.IO) { Stremio.libraryItems() }
                showRows(rows, lib)
                if (rows.isEmpty()) {
                    val hasAddons = Addons.list().isNotEmpty()
                    val hasIptv = Prefs.iptvLists().length() > 0
                    val msg = when {
                        !hasAddons && !hasIptv && !Prefs.isKids ->
                            "Nenhuma fonte configurada. Abre Definições para adicionar uma lista ou add-on autorizado."
                        !hasAddons && hasIptv ->
                            "Sem add-ons de catálogo. Abre TV ao vivo para aceder às tuas listas IPTV/Xtream."
                        else ->
                            "Sem catálogos disponíveis de momento. Verifica a ligação à Internet ou as tuas fontes em Definições."
                    }
                    requireContext().toast(msg)
                }
                loaded = true
                refreshContinue()
                val eps = withContext(Dispatchers.IO) { try { HomeData.newEpisodes() } catch (e: Exception) { emptyList() } }
                if (eps.isNotEmpty()) {
                    val a = ArrayObjectAdapter(CardPresenter())
                    a.addAll(0, eps)
                    rowsAdapter.add(minOf(2, rowsAdapter.size()), ListRow(HeaderItem(3L, "Novos episódios"), a))
                }
            } catch (e: Exception) {
                context?.toast("Erro ao carregar: ${e.message}")
            } finally {
                loading = false
                if (isAdded) title = appTitle()
            }
        }
    }
}
