package com.hortencioflix.tv.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Episode
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.SubFinder
import com.hortencioflix.tv.data.Session
import com.hortencioflix.tv.data.Xtream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Filmes e séries de uma conta Xtream (com categorias). */
class XtreamActivity : BaseActivity() {
    companion object {
        fun open(ctx: Context, listUrl: String, name: String) =
            ctx.startActivity(Intent(ctx, XtreamActivity::class.java).putExtra("url", listUrl).putExtra("name", name))
    }

    private lateinit var xt: Xtream
    private var type = "movie"
    private var cats: List<Xtream.Category> = emptyList()
    private var cat: Xtream.Category? = null
    private val pageSize = 120
    private var requestSeq = 0L
    private var allItems: List<MetaItem> = emptyList()
    private var filteredItems: List<MetaItem> = emptyList()
    private var searchQuery = ""
    private var visibleCount = pageSize
    private var loadingMore = false
    private var job: Job? = null
    private var searchJob: Job? = null
    private lateinit var adapter: MetaGridAdapter
    private lateinit var typesAdapter: RowAdapter
    private lateinit var catAdapter: RowAdapter
    private lateinit var progress: View
    private lateinit var empty: TextView
    private var cellWidth = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Prefs.isKids) { toast("Catálogo Xtream indisponível no perfil infantil."); finish(); return }
        setContentView(R.layout.activity_catalog)
        val x = Xtream.fromListUrl(intent.getStringExtra("url") ?: "")
        if (x == null) { toast("Esta lista não é uma conta Xtream."); finish(); return }
        xt = x
        findViewById<TextView>(R.id.cat_title).text = intent.getStringExtra("name") ?: "Xtream"
        findViewById<View>(R.id.back).setOnClickListener { finish() }
        progress = findViewById(R.id.progress)
        empty = findViewById(R.id.empty)
        val grid = findViewById<RecyclerView>(R.id.grid)
        val dm = resources.displayMetrics
        val avail = dm.widthPixels - dp(24)
        val span = maxOf(3, avail / dp(((if (dm.widthPixels > dm.heightPixels) 140 else 120) * Prefs.posterScale()).toInt()))
        cellWidth = avail / span
        adapter = MetaGridAdapter({ cellWidth }, { onItem(it) })
        val lm = GridLayoutManager(this, span)
        lm.spanSizeLookup = adapter.spanLookup(span)
        grid.layoutManager = lm
        grid.adapter = adapter
        grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val active = if (searchQuery.isEmpty()) allItems else filteredItems
                if (dy <= 0 || loadingMore || visibleCount >= active.size) return
                val last = lm.findLastVisibleItemPosition()
                if (last >= visibleCount - 24) {
                    loadingMore = true
                    visibleCount = minOf(visibleCount + pageSize, active.size)
                    adapter.entries = ArrayList<Any>(active.take(visibleCount))
                    loadingMore = false
                }
            }
        })
        val searchBox = android.widget.EditText(this).apply {
            hint = "Pesquisar nesta categoria…"
            setSingleLine(true)
            setTextColor(themeColor(R.attr.hfText))
            setHintTextColor(themeColor(R.attr.hfMuted))
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundResource(R.drawable.search_bg)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: android.text.Editable?) = applySearch(s?.toString().orEmpty())
            })
        }
        (findViewById<View>(R.id.types).parent as? android.widget.LinearLayout)?.let { root ->
            val lp = android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.MATCH_PARENT, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(16), dp(8), dp(16), 0)
            }
            root.addView(searchBox, 1, lp)
        }

        typesAdapter = RowAdapter(emptyList(), chip = true, onClick = { _, row ->
            val selected = row.tag as String
            if (selected != type) {
                type = selected
                cats = emptyList()
                cat = null
            }
            loadCatalog(refreshCategories = true)
        })
        catAdapter = RowAdapter(emptyList(), chip = true, onClick = { _, row ->
            val selected = row.tag as Xtream.Category
            if (selected in cats) {
                cat = selected
                loadCatalog()
            }
        })
        for ((id, a) in listOf(R.id.types to typesAdapter, R.id.catalogs to catAdapter)) {
            val rv = findViewById<RecyclerView>(id)
            rv.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
            rv.adapter = a
            rv.visibility = View.VISIBLE
        }
        loadCatalog(refreshCategories = true)
    }

    private fun chips() {
        typesAdapter.update(listOf("movie" to "🎬 Filmes", "series" to "📺 Séries").map { (k, v) -> Row((if (k == type) "● " else "") + v, tag = k) })
        catAdapter.update(cats.map { c -> Row((if (c == cat) "● " else "") + c.name, tag = c) })
    }

    private fun loadCatalog(refreshCategories: Boolean = false) {
        job?.cancel()
        chips()
        progress.visibility = View.VISIBLE
        empty.visibility = View.GONE
        adapter.entries = emptyList()
        val movies = type == "movie"
        val seq = ++requestSeq
        allItems = emptyList()
        visibleCount = pageSize
        job = lifecycleScope.launch {
            var failed = false
            if (refreshCategories) {
                val catResult = withContext(Dispatchers.IO) {
                    if (movies) xt.vodCategoriesResult() else xt.seriesCategoriesResult()
                }
                if (seq != requestSeq) return@launch
                failed = catResult.failed
                cats = catResult.items
                cat = cats.firstOrNull()
                chips()
            }
            val category = cat?.id
            val result = withContext(Dispatchers.IO) {
                if (movies) xt.vodResult(category) else xt.seriesResult(category)
            }
            if (seq != requestSeq) return@launch
            progress.visibility = View.GONE
            allItems = result.items
            applySearch(searchQuery)
            if (result.items.isEmpty()) {
                empty.text = if (failed || result.failed) {
                    "Não foi possível contactar a conta Xtream. Verifica a ligação e as credenciais."
                } else {
                    "Sem conteúdo nesta categoria (ou a conta não inclui filmes/séries)."
                }
                empty.visibility = View.VISIBLE
            }
        }
    }

    private fun applySearch(raw: String) {
        searchQuery = raw.trim()
        searchJob?.cancel()
        val snapshot = allItems
        val query = searchQuery
        val baseName = intent.getStringExtra("name") ?: "Xtream"
        if (query.isEmpty()) {
            filteredItems = snapshot
            visibleCount = minOf(pageSize, snapshot.size)
            adapter.entries = ArrayList<Any>(snapshot.take(visibleCount))
            findViewById<TextView>(R.id.cat_title).text = if (snapshot.isEmpty()) baseName else "$baseName · ${snapshot.size}"
            return
        }
        searchJob = lifecycleScope.launch {
            kotlinx.coroutines.delay(150)
            val matches = withContext(Dispatchers.Default) {
                val q = query.lowercase()
                snapshot.filter { it.name.lowercase().contains(q) }
            }
            if (searchQuery != query || allItems !== snapshot) return@launch
            filteredItems = matches
            visibleCount = minOf(pageSize, matches.size)
            adapter.entries = ArrayList<Any>(matches.take(visibleCount))
            findViewById<TextView>(R.id.cat_title).text = "$baseName · ${matches.size}/${snapshot.size}"
        }
    }

    private fun onItem(m: MetaItem) {
        if (m.id.startsWith("xtv:")) {
            val s = xt.strictStreamFor(m.id) ?: return
            progress.visibility = View.VISIBLE
            lifecycleScope.launch {
                val found = if (Prefs.subLang == "off") null else withContext(Dispatchers.IO) {
                    try { kotlinx.coroutines.withTimeoutOrNull(3500) { SubFinder.find(m.name, "movie") } } catch (e: Exception) { null }
                }
                progress.visibility = View.GONE
                Session.vod(m, m.id, listOf(s), 0, found?.subs ?: emptyList(), emptyList(), Prefs.resumeFor(m.id, m.id))
                if (found != null && found.subs.isEmpty()) toast("Não encontrei legendas para «${found.title}».")
                PlayerActivity.start(this@XtreamActivity)
            }
            return
        }
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            val seriesId = xt.strictRawSeriesId(m.id) ?: run { progress.visibility = View.GONE; toast("Esta série pertence a outra conta Xtream."); return@launch }
            val eps = withContext(Dispatchers.IO) { xt.episodes(seriesId) }
            progress.visibility = View.GONE
            if (eps.isEmpty()) { toast("Esta série não tem episódios."); return@launch }
            val seasons = eps.map { it.season }.distinct()
            if (seasons.size == 1) pickEpisode(m, eps, seasons[0])
            else choiceDialog(m.name, seasons.map { "Temporada $it  ·  ${eps.count { e -> e.season == it }} episódios" }) { pickEpisode(m, eps, seasons[it]) }
        }
    }

    private fun pickEpisode(m: MetaItem, all: List<Episode>, season: Int) {
        val list = all.filter { it.season == season }
        choiceDialog("${m.name} · T$season", list.map { e -> (if (Prefs.isWatched(e.id)) "✓ " else "") + "E${e.episode}  ${e.name}" }) { i ->
            val ep = list[i]
            val s = xt.strictStreamFor(ep.id) ?: return@choiceDialog
            progress.visibility = View.VISIBLE
            lifecycleScope.launch {
                val found = if (Prefs.subLang == "off") null else withContext(Dispatchers.IO) {
                    try { kotlinx.coroutines.withTimeoutOrNull(3500) { SubFinder.find(m.name, "series", ep.season, ep.episode) } } catch (e: Exception) { null }
                }
                progress.visibility = View.GONE
                Session.vod(m, ep.id, listOf(s), 0, found?.subs ?: emptyList(), all, Prefs.resumeFor(ep.id, ""))
                Session.directStream = { id -> xt.strictStreamFor(id) }
                PlayerActivity.start(this@XtreamActivity)
            }
        }
    }
}
