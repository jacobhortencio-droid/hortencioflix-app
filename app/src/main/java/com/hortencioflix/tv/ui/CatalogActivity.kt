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
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.M3uCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** «Ver tudo» de um catálogo, ou Explorar (tipo, catálogo e género) com carregamento contínuo. */
class CatalogActivity : BaseActivity() {
    companion object {
        fun openRef(ctx: Context, ref: Addons.CatalogRef, title: String) =
            ctx.startActivity(Intent(ctx, CatalogActivity::class.java).putExtra("ref", ref).putExtra("title", title))

        fun openM3u(ctx: Context, type: String) =
            ctx.startActivity(Intent(ctx, CatalogActivity::class.java).putExtra("m3uType", type))

        fun explore(ctx: Context, type: String = "movie") =
            ctx.startActivity(Intent(ctx, CatalogActivity::class.java).putExtra("explore", type))
    }

    private var ref: Addons.CatalogRef? = null
    private var explore = false
    private var m3u = false
    private var directItems: List<MetaItem>? = null
    private var directPartial = false
    private var type = "movie"
    private var catalogs: List<Addons.CatalogRef> = emptyList()
    private var genre: String? = null
    private val items = ArrayList<MetaItem>()
    private var skip = 0
    private var loading = false
    private var ended = false
    private var job: Job? = null
    private var catalogueJob: Job? = null
    private var requestGeneration = 0
    private var initialScope = ""
    private var stopCatalogueWatch: (() -> Unit)? = null
    private lateinit var adapter: MetaGridAdapter
    private lateinit var progress: View
    private lateinit var empty: TextView
    private lateinit var titleView: TextView
    private lateinit var typesAdapter: RowAdapter
    private lateinit var catAdapter: RowAdapter
    private lateinit var genreAdapter: RowAdapter
    private var cellWidth = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initialScope = Addons.vodScopeKey()
        setContentView(R.layout.activity_catalog)
        titleView = findViewById(R.id.cat_title)
        progress = findViewById(R.id.progress)
        empty = findViewById(R.id.empty)
        findViewById<View>(R.id.back).setOnClickListener { finish() }

        val grid = findViewById<RecyclerView>(R.id.grid)
        val dm = resources.displayMetrics
        val avail = dm.widthPixels - dp(24)
        val span = maxOf(3, avail / dp(((if (dm.widthPixels > dm.heightPixels) 140 else 120) * Prefs.posterScale()).toInt()))
        cellWidth = avail / span
        adapter = MetaGridAdapter({ cellWidth }, { if (activeCatalogue()) DetailsActivity.open(this, it) })
        val lm = GridLayoutManager(this, span)
        lm.spanSizeLookup = adapter.spanLookup(span)
        grid.layoutManager = lm
        grid.adapter = adapter
        grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (lm.findLastVisibleItemPosition() >= items.size - span * 2) loadMore()
            }
        })

        typesAdapter = RowAdapter(emptyList(), chip = true, onClick = { _, r ->
            val next = r.tag as String
            if (next != type && activeCatalogue() && Addons.allowsVod(next, "addons")) {
                type = next
                loadCatalogs()
            }
        })
        catAdapter = RowAdapter(emptyList(), chip = true, onClick = { _, r -> ref = r.tag as Addons.CatalogRef; genre = null; refreshChips(); reset() })
        genreAdapter = RowAdapter(emptyList(), chip = true, onClick = { _, r -> genre = r.tag as String?; refreshChips(); reset() })
        for ((id, a) in listOf(R.id.types to typesAdapter, R.id.catalogs to catAdapter, R.id.genres to genreAdapter)) {
            val rv = findViewById<RecyclerView>(id)
            rv.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
            rv.adapter = a
            rv.chipStyle()
            rv.setHasFixedSize(false)
        }

        @Suppress("DEPRECATION")
        val r = intent.getSerializableExtra("ref") as? Addons.CatalogRef
        val ex = intent.getStringExtra("explore")
        val directType = intent.getStringExtra("m3uType")
        if (directType != null) {
            m3u = true
            type = if (directType == "series") "series" else "movie"
            titleView.text = if (type == "series") Addons.M3U_SERIES_ROW else Addons.M3U_MOVIES_ROW
            if (!Addons.allowsVod(type, "m3u")) { finish(); return }
            reset()
        } else if (ex != null) {
            explore = true
            type = if (ex == "series") "series" else "movie"
            if (!Addons.allowsVod(type, "addons")) { finish(); return }
            titleView.text = "Explorar"
            findViewById<View>(R.id.types).visibility = View.VISIBLE
            loadCatalogs()
        } else if (r != null) {
            if (!Addons.allowsVod(r.type, "addons")) { finish(); return }
            type = r.type
            ref = r
            genre = r.fixedGenre
            titleView.text = intent.getStringExtra("title") ?: r.name
            refreshChips()
            reset()
        } else finish()
    }

    private fun activeCatalogue(): Boolean =
        !isFinishing && !isDestroyed && initialScope == Addons.vodScopeKey()

    private fun invalidateCatalogue() {
        requestGeneration++
        catalogueJob?.cancel()
        job?.cancel()
        directItems = null
        items.clear()
        adapter.entries = emptyList()
        finish()
    }

    override fun onResume() {
        super.onResume()
        if (!activeCatalogue()) {
            if (!isFinishing) invalidateCatalogue()
            return
        }
        stopCatalogueWatch?.invoke()
        stopCatalogueWatch = Prefs.observeCatalogueChanges {
            if (!activeCatalogue() && !isFinishing) invalidateCatalogue()
        }
    }

    override fun onPause() {
        stopCatalogueWatch?.invoke()
        stopCatalogueWatch = null
        super.onPause()
    }

    private fun loadCatalogs() {
        if (!activeCatalogue()) return
        catalogueJob?.cancel()
        job?.cancel()
        val request = ++requestGeneration
        val requestedType = type
        ref = null
        genre = null
        catalogs = emptyList()
        items.clear()
        adapter.entries = emptyList()
        skip = 0
        ended = false
        loading = true
        empty.visibility = View.GONE
        progress.visibility = View.VISIBLE
        refreshChips()
        catalogueJob = lifecycleScope.launch {
            val result = try { Addons.browseCatalogs(requestedType) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                if (request == requestGeneration && activeCatalogue()) {
                    progress.visibility = View.GONE
                    loading = false
                    empty.text = "Não foi possível carregar os catálogos."
                    empty.visibility = View.VISIBLE
                }
                return@launch
            }
            if (request != requestGeneration || !activeCatalogue() || requestedType != type) return@launch
            catalogs = result
            ref = catalogs.firstOrNull()
            refreshChips()
            reset()
        }
    }

    private fun refreshChips() {
        if (explore) {
            typesAdapter.update(listOf("movie" to "Filmes", "series" to "Séries")
                .filter { Addons.allowsVod(it.first, "addons") }
                .map { (k, v) -> Row((if (k == type) "● " else "") + v, tag = k) })
            val showCats = catalogs.size > 1
            findViewById<View>(R.id.catalogs).visibility = if (showCats) View.VISIBLE else View.GONE
            catAdapter.update(catalogs.map { c ->
                val label = c.name.ifEmpty { c.id } + (if (catalogs.count { it.name == c.name } > 1) " · ${c.addonName}" else "")
                Row((if (c == ref) "● " else "") + label, tag = c)
            })
        }
        val g = ref?.genres ?: emptyList()
        val showGenres = ref?.supportsGenre == true && g.isNotEmpty()
        findViewById<View>(R.id.genres).visibility = if (showGenres) View.VISIBLE else View.GONE
        if (showGenres) genreAdapter.update(listOf(Row((if (genre == null) "● " else "") + "Todos", tag = null)) + g.map { Row((if (it == genre) "● " else "") + it, tag = it) })
    }

    private fun reset() {
        requestGeneration++
        job?.cancel()
        items.clear()
        skip = 0
        ended = false
        loading = false
        progress.visibility = View.GONE
        empty.visibility = View.GONE
        adapter.entries = emptyList()
        loadMore()
    }

    private fun loadMore() {
        if (!activeCatalogue() || loading || ended) return
        if (m3u) { loadM3uPage(); return }
        val r = ref ?: run {
            empty.text = "Não há catálogos deste tipo nos teus add-ons."
            empty.visibility = View.VISIBLE
            return
        }
        if (!Addons.allowsVod(r.type, "addons")) return
        val request = requestGeneration
        val requestedGenre = genre ?: r.fixedGenre
        val offset = skip
        loading = true
        empty.visibility = View.GONE
        if (items.isEmpty()) progress.visibility = View.VISIBLE
        job = lifecycleScope.launch {
            try {
                val page = Addons.catalogPage(r, requestedGenre, offset)
                if (request != requestGeneration || !activeCatalogue() || ref != r) return@launch
                val seen = items.mapTo(HashSet()) { it.type to it.id }
                val fresh = Addons.filterVodRows(listOf("catalogue" to page.filter { it.type == r.type }))
                    .flatMap { it.second }.filter { seen.add(it.type to it.id) }
                if (fresh.isEmpty() || !r.supportsSkip) ended = true
                skip += page.size
                val first = items.isEmpty()
                items.addAll(fresh)
                adapter.appendEntries(fresh)
                if (first && fresh.isNotEmpty()) findViewById<RecyclerView>(R.id.grid).animateIn()
                if (items.isEmpty()) { empty.text = "Sem resultados."; empty.visibility = View.VISIBLE }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (request == requestGeneration && activeCatalogue()) {
                    empty.text = "Não foi possível carregar o catálogo."
                    empty.visibility = View.VISIBLE
                }
            } finally {
                if (request == requestGeneration && activeCatalogue()) {
                    progress.visibility = View.GONE
                    loading = false
                }
            }
        }
    }

    private fun loadM3uPage() {
        if (!activeCatalogue() || loading || ended || !Addons.allowsVod(type, "m3u")) return
        val request = requestGeneration
        loading = true
        empty.visibility = View.GONE
        if (items.isEmpty()) progress.visibility = View.VISIBLE
        job = lifecycleScope.launch {
            try {
                val all = directItems ?: M3uCatalog.load().let { result ->
                    if (request != requestGeneration || !activeCatalogue()) return@launch
                    directPartial = result.incomplete
                    Addons.filterVodRows(listOf("m3u" to result.items.filter { it.type == type }))
                        .flatMap { it.second }.also { directItems = it }
                }
                if (request != requestGeneration || !activeCatalogue() || !Addons.allowsVod(type, "m3u")) return@launch
                val end = minOf(skip + 60, all.size)
                val page = all.subList(skip, end)
                items.addAll(page)
                adapter.appendEntries(page)
                skip = end
                ended = skip >= all.size
                titleView.text = (if (type == "series") Addons.M3U_SERIES_ROW else Addons.M3U_MOVIES_ROW) +
                    " · ${all.size}" + if (directPartial) " (parcial)" else ""
                if (items.isEmpty()) {
                    empty.text = if (directPartial) "Não foi possível carregar todas as listas." else "Sem conteúdos M3U deste tipo."
                    empty.visibility = View.VISIBLE
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (request == requestGeneration && activeCatalogue()) {
                    empty.text = "Não foi possível carregar o catálogo M3U."
                    empty.visibility = View.VISIBLE
                }
            } finally {
                if (request == requestGeneration && activeCatalogue()) {
                    progress.visibility = View.GONE
                    loading = false
                }
            }
        }
    }

}
