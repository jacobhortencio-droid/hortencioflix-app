package com.hortencioflix.tv.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.EditText
import android.widget.Button
import android.widget.LinearLayout
import android.text.TextWatcher
import android.text.Editable
import android.text.InputType
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import java.text.Normalizer
import java.util.Locale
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
        fun open(ctx: Context, listUrl: String, name: String, type: String = "movie") {
            if (Prefs.isKids) return
            ctx.startActivity(Intent(ctx, XtreamActivity::class.java).putExtra("url", listUrl)
                .putExtra("name", name).putExtra("catalogType", type))
        }

        /** Resolve only the explicitly encoded account; never guess a legacy provider. */
        fun openTitle(ctx: Context, meta: MetaItem): Boolean {
            if (!meta.id.startsWith("xtv:") && !meta.id.startsWith("xts:")) return false
            if (Prefs.isKids || !com.hortencioflix.tv.data.Addons.allowsVod(meta.type, "xtream")) return true
            val parts = meta.id.split(':')
            val scoped = (parts[0] == "xtv" && parts.size == 4) || (parts[0] == "xts" && parts.size == 3)
            val source = if (scoped) com.hortencioflix.tv.data.Iptv.lists().firstOrNull {
                Xtream.fromListUrl(it.url)?.accountId == parts[1]
            } else null
            if (source == null) {
                android.widget.Toast.makeText(ctx, "Conta Xtream não identificada. Abre o catálogo da conta original.", android.widget.Toast.LENGTH_LONG).show()
                return true
            }
            ctx.startActivity(Intent(ctx, XtreamActivity::class.java)
                .putExtra("url", source.url).putExtra("name", source.name).putExtra("title", meta))
            return true
        }

        /** Shared entry point for TV, mobile and settings; never fall back to a different provider. */
        fun openConfigured(ctx: Context, type: String = "movie") {
            if (Prefs.isKids) return
            val accounts = com.hortencioflix.tv.data.Iptv.lists()
                .filter { Xtream.fromListUrl(it.url) != null }
                .distinctBy { Xtream.fromListUrl(it.url)?.accountId }
            when (accounts.size) {
                0 -> android.widget.Toast.makeText(ctx, "Adiciona uma conta Xtream em TV ao vivo.", android.widget.Toast.LENGTH_LONG).show()
                1 -> open(ctx, accounts[0].url, accounts[0].name, type)
                else -> android.app.AlertDialog.Builder(ctx)
                    .setTitle("Escolher conta Xtream")
                    .setItems(accounts.map { it.name }.toTypedArray()) { _, i ->
                        accounts.getOrNull(i)?.let { selected ->
                            val identity = Xtream.fromListUrl(selected.url)?.accountId
                            val current = com.hortencioflix.tv.data.Iptv.lists().firstOrNull {
                                identity != null && Xtream.fromListUrl(it.url)?.accountId == identity
                            }
                            if (!Prefs.isKids && current != null) open(ctx, current.url, current.name, type)
                            else android.widget.Toast.makeText(ctx, "A conta já não está disponível.", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }
    }

    private lateinit var xt: Xtream
    private var type = "movie"
    private var cats: List<Xtream.Category> = emptyList()
    private var cat: Xtream.Category? = null
    private var job: Job? = null
    private lateinit var adapter: MetaGridAdapter
    private lateinit var typesAdapter: RowAdapter
    private lateinit var catAdapter: RowAdapter
    private lateinit var progress: View
    private lateinit var empty: TextView
    private var cellWidth = 0
    private lateinit var grid: RecyclerView
    private lateinit var search: EditText
    private lateinit var count: TextView
    private lateinit var refreshButton: Button
    private var catalogFailed = false
    private var searchJob: Job? = null
    private var generation = 0
    private var loadingCatalog = false
    private var catalog: List<MetaItem> = emptyList()
    private var filtered: List<MetaItem> = emptyList()
    private var shown = 0
    private val pageSize = 60

    private val diacritics = Regex("\\p{M}+")
    private fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(diacritics, "").lowercase(Locale.ROOT).trim()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Prefs.isKids) { finish(); return }
        type = savedInstanceState?.getString("catalogType") ?: intent.getStringExtra("catalogType") ?: "movie"
        if (type != "series") type = "movie"
        setContentView(R.layout.activity_catalog)
        val x = Xtream.fromListUrl(intent.getStringExtra("url") ?: "")
        if (x == null) { toast("Esta lista não é uma conta Xtream."); finish(); return }
        xt = x
        findViewById<TextView>(R.id.cat_title).text = intent.getStringExtra("name") ?: "Xtream"
        findViewById<View>(R.id.back).setOnClickListener { finish() }
        progress = findViewById(R.id.progress)
        empty = findViewById(R.id.empty)
        grid = findViewById(R.id.grid)
        val dm = resources.displayMetrics
        val avail = dm.widthPixels - dp(24)
        val span = maxOf(3, avail / dp(((if (dm.widthPixels > dm.heightPixels) 140 else 120) * Prefs.posterScale()).toInt()))
        cellWidth = avail / span
        adapter = MetaGridAdapter({ cellWidth }, { onItem(it) })
        val lm = GridLayoutManager(this, span)
        lm.spanSizeLookup = adapter.spanLookup(span)
        grid.layoutManager = lm
        grid.adapter = adapter
        val root = grid.parent.parent as LinearLayout
        search = EditText(this).apply {
            hint = "Pesquisar neste catálogo"
            contentDescription = "Pesquisar filmes ou séries"
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
            textSize = 16f
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        count = TextView(this).apply {
            textSize = 12f
            setPadding(dp(16), dp(2), dp(16), dp(4))
        }
        val position = root.indexOfChild(grid.parent as View)
        root.addView(search, position, LinearLayout.LayoutParams(-1, -2).apply {
            marginStart = dp(16)
            marginEnd = dp(16)
        })
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        refreshButton = Button(this).apply {
            text = "Atualizar"
            contentDescription = "Atualizar catálogo Xtream"
            setOnClickListener { loadCatalog(refreshCategories = cats.isEmpty(), force = true) }
        }
        statusRow.addView(count, LinearLayout.LayoutParams(0, -2, 1f))
        statusRow.addView(refreshButton, LinearLayout.LayoutParams(-2, -2))
        root.addView(statusRow, position + 1, LinearLayout.LayoutParams(-1, -2))
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { filterCatalog() }
            override fun afterTextChanged(s: Editable?) {}
        })
        grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (dy >= 0 && shown < filtered.size && lm.findLastVisibleItemPosition() >= shown - span * 2) {
                    val request = generation
                    rv.post {
                        if (request == generation && !rv.isComputingLayout &&
                            lm.findLastVisibleItemPosition() >= shown - span * 2) appendPage()
                    }
                }
            }
        })

        typesAdapter = RowAdapter(emptyList(), chip = true, onClick = { _, row ->
            val selected = row.tag as String
            if (selected != type) {
                type = selected
                cats = emptyList()
                cat = null
                loadCatalog(refreshCategories = true)
            }
        })
        catAdapter = RowAdapter(emptyList(), chip = true, onClick = { _, row ->
            val selected = row.tag as Xtream.Category
            if (selected in cats && selected != cat) {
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
        val requested = intent.getSerializableExtra("title") as? MetaItem
        if (requested != null) {
            type = requested.type
            intent.removeExtra("title")
        }
        loadCatalog(refreshCategories = true)
        if (requested != null) onItem(requested)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("catalogType", type)
        super.onSaveInstanceState(outState)
    }

    private fun chips() {
        typesAdapter.update(listOf("movie" to "🎬 Filmes", "series" to "📺 Séries").map { (k, v) -> Row((if (k == type) "● " else "") + v, tag = k) })
        catAdapter.update(cats.map { c -> Row((if (c == cat) "● " else "") + c.name, tag = c) })
    }

    private fun loadCatalog(refreshCategories: Boolean = false, force: Boolean = false) {
        job?.cancel()
        searchJob?.cancel()
        val request = ++generation
        loadingCatalog = true
        catalogFailed = false
        refreshButton.isEnabled = false
        catalog = emptyList()
        filtered = emptyList()
        shown = 0
        count.text = "A carregar catálogo…"
        chips()
        progress.visibility = View.VISIBLE
        empty.visibility = View.GONE
        adapter.entries = emptyList()
        val movies = type == "movie"
        job = lifecycleScope.launch {
            if (refreshCategories) {
                cats = withContext(Dispatchers.IO) { if (movies) xt.vodCategories() else xt.seriesCategories() }
                cats = listOf(Xtream.Category("", "Todas")) + cats.filter { it.id.isNotBlank() }
                cat = cats.firstOrNull()
                chips()
            }
            val category = cat?.id?.takeIf { it.isNotBlank() }
            try {
                val items = withContext(Dispatchers.IO) { if (movies) xt.vod(category, force) else xt.series(category, force) }
                if (request != generation) return@launch
                catalog = items
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (request != generation) return@launch
                catalogFailed = true
                empty.text = "Não foi possível carregar o catálogo. Verifica a ligação ou a conta e toca em Atualizar."
                empty.visibility = View.VISIBLE
                count.text = "Catálogo indisponível"
            } finally {
                if (request == generation) {
                    progress.visibility = View.GONE
                    loadingCatalog = false
                    refreshButton.isEnabled = true
                }
            }
            if (!catalogFailed && request == generation) filterCatalog()
        }
    }

    private fun filterCatalog() {
        searchJob?.cancel()
        if (loadingCatalog || catalogFailed) return
        val request = generation
        val query = normalize(search.text.toString())
        val snapshot = catalog
        searchJob = lifecycleScope.launch {
            if (query.isNotEmpty()) delay(220)
            val matches = withContext(Dispatchers.Default) {
                if (query.isEmpty()) snapshot else {
                    val tokens = query.split(Regex("\\s+")).filter { it.isNotEmpty() }
                    snapshot.filter { item ->
                        ensureActive()
                        val name = normalize(item.name)
                        tokens.all { name.contains(it) }
                    }
                }
            }
            if (request != generation) return@launch
            filtered = matches
            shown = 0
            adapter.entries = emptyList()
            if (matches.isNotEmpty()) grid.scrollToPosition(0)
            empty.text = if (query.isEmpty()) "Sem conteúdo nesta categoria. Experimenta outra categoria." else "Não foram encontrados títulos para esta pesquisa."
            empty.visibility = if (matches.isEmpty()) View.VISIBLE else View.GONE
            appendPage()
        }
    }

    private fun appendPage() {
        if (loadingCatalog || catalogFailed || shown >= filtered.size) {
            if (!loadingCatalog && !catalogFailed) count.text = "$shown de ${filtered.size} títulos"
            return
        }
        val end = minOf(shown + pageSize, filtered.size)
        val page = filtered.subList(shown, end).toList()
        shown = end
        adapter.appendEntries(page)
        count.text = "$shown de ${filtered.size} títulos"
    }

    private fun onItem(m: MetaItem) {
        if (m.id.startsWith("xtv:")) {
            val s = xt.streamFor(m.id) ?: return
            progress.visibility = View.VISIBLE
            lifecycleScope.launch {
                val found = withContext(Dispatchers.IO) { try { kotlinx.coroutines.withTimeoutOrNull(7000) { SubFinder.find(m.name, "movie") } } catch (e: CancellationException) { throw e } catch (_: Exception) { null } }
                progress.visibility = View.GONE
                Session.vod(m, m.id, listOf(s), 0, found?.subs ?: emptyList(), emptyList(), Prefs.resumeFor(m.id, m.id))
                if (found != null && found.subs.isEmpty()) toast("Não encontrei legendas para «${found.title}».")
                PlayerActivity.start(this@XtreamActivity)
            }
            return
        }
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            val eps = withContext(Dispatchers.IO) { xt.episodes(m.id.removePrefix("xts:")) }
            progress.visibility = View.GONE
            if (eps.isEmpty()) { toast("Esta série não tem episódios."); return@launch }
            val resume = eps.firstOrNull { it.id == m.videoId }
            if (resume != null) {
                playEpisode(m, eps, resume)
                return@launch
            }
            val seasons = eps.map { it.season }.distinct()
            if (seasons.size == 1) pickEpisode(m, eps, seasons[0])
            else choiceDialog(m.name, seasons.map { "Temporada $it  ·  ${eps.count { e -> e.season == it }} episódios" }) { pickEpisode(m, eps, seasons[it]) }
        }
    }

    private fun pickEpisode(m: MetaItem, all: List<Episode>, season: Int) {
        val list = all.filter { it.season == season }
        choiceDialog("${m.name} · T$season", list.map { e -> (if (Prefs.isWatched(e.id)) "✓ " else "") + "E${e.episode}  ${e.name}" }) { i ->
            playEpisode(m, all, list[i])
        }
    }

    private fun playEpisode(m: MetaItem, all: List<Episode>, ep: Episode) {
        val s = xt.streamFor(ep.id) ?: return
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            val found = withContext(Dispatchers.IO) {
                try { kotlinx.coroutines.withTimeoutOrNull(7000) { SubFinder.find(m.name, "series", ep.season, ep.episode) } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { null }
            }
            progress.visibility = View.GONE
            Session.vod(m, ep.id, listOf(s), 0, found?.subs ?: emptyList(), all, Prefs.resumeFor(ep.id, ""))
            Session.directStream = { id -> xt.streamFor(id) }
            PlayerActivity.start(this@XtreamActivity)
        }
    }
}
