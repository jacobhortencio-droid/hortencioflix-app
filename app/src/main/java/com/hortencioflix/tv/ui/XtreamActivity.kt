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
import androidx.core.view.doOnNextLayout
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Episode
import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.Iptv
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.SubFinder
import com.hortencioflix.tv.data.Session
import com.hortencioflix.tv.data.Xtream
import com.hortencioflix.tv.data.XtreamSearchSession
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
        fun openTitle(ctx: Context, meta: MetaItem, play: Boolean = false): Boolean {
            if (!meta.id.startsWith("xtv:") && !meta.id.startsWith("xts:")) return false
            if (Prefs.isKids || !com.hortencioflix.tv.data.Addons.allowsVod(meta.type, "xtream")) return true
            val parts = meta.id.split(':')
            val scoped = (parts[0] == "xtv" && parts.size == 4) || (parts[0] == "xts" && parts.size == 3)
            val source = if (scoped) Addons.xtreamSources().firstOrNull { it.second.accountId == parts[1] }?.first else null
            if (source == null) {
                android.widget.Toast.makeText(ctx, "Conta Xtream não identificada. Abre o catálogo da conta original.", android.widget.Toast.LENGTH_LONG).show()
                return true
            }
            ctx.startActivity(Intent(ctx, XtreamActivity::class.java)
                .putExtra("url", source.url).putExtra("name", source.name).putExtra("title", meta).putExtra("playNow", play))
            return true
        }

        /** Shared entry point for TV, mobile and settings; never fall back to a different provider. */
        fun openConfigured(ctx: Context, type: String = "movie") {
            if (Prefs.isKids) return
            val accounts = Addons.xtreamSources().map { it.first }
            when (accounts.size) {
                0 -> android.widget.Toast.makeText(ctx, "Adiciona uma conta Xtream em TV ao vivo.", android.widget.Toast.LENGTH_LONG).show()
                1 -> open(ctx, accounts[0].url, accounts[0].name, type)
                else -> android.app.AlertDialog.Builder(ctx)
                    .setTitle("Escolher conta Xtream")
                    .setItems(accounts.mapIndexed { index, source -> SourceDisplay.name(source.name, "Conta Xtream ${index + 1}") }.toTypedArray()) { _, i ->
                        accounts.getOrNull(i)?.let { selected ->
                            val identity = Xtream.fromListUrl(selected.url)?.accountId
                            val current = Addons.xtreamSources().firstOrNull { it.second.accountId == identity }?.first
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
    private var initialProfile = ""
    private var observedScope = ""
    private var stopCatalogueWatch: (() -> Unit)? = null
    private var playbackJob: Job? = null
    private var episodeDialog: android.app.Dialog? = null

    private fun dismissEpisodePicker() {
        episodeDialog?.dismiss()
        episodeDialog = null
    }
    private fun currentAccount(mediaType: String): Xtream? {
        if (isFinishing || isDestroyed || Prefs.profileId != initialProfile || !Addons.allowsVod(mediaType, "xtream")) return null
        return Addons.xtreamSources().asSequence().map { it.second }.firstOrNull { it.accountId == xt.accountId }
    }
    private fun unavailable() = toast("Conta ou fonte Xtream indisponível neste perfil.")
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
    private lateinit var scanButton: Button
    private var scanState: XtreamSearchSession.State? = null
    private var scanning = false
    private var scanSerial = 0
    private var catalogFailed = false
    private var catalogIncomplete = false
    private val categoryByType = mutableMapOf<String, String>()
    private var categoriesKnown = false
    private var searchJob: Job? = null
    private var generation = 0
    private var loadingCatalog = false
    private var catalog: List<MetaItem> = emptyList()
    private var filtered: List<MetaItem> = emptyList()
    private var shown = 0
    private data class CardAnchor(val id: String, val query: String, val type: String, val category: String, val offset: Int)
    private var restoreCard: CardAnchor? = null
    private var returningCard: CardAnchor? = null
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
        initialProfile = Prefs.profileId
        xt = Addons.xtreamSources().asSequence().map { it.second }.firstOrNull { it.accountId == x.accountId }
            ?: run { unavailable(); finish(); return }
        findViewById<TextView>(R.id.cat_title).text = SourceDisplay.name(intent.getStringExtra("name").orEmpty(), "Xtream")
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
            id = R.id.xtream_catalog_query
            isSaveEnabled = false // State is restored only after the profile/account check.
            hint = "Pesquisar neste catálogo"
            contentDescription = "Pesquisar filmes ou séries"
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
            filters = arrayOf(android.text.InputFilter.LengthFilter(120))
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
            setOnClickListener { loadCatalog(refreshCategories = true, force = true) }
        }
        scanButton = Button(this).apply {
            text = "Pesquisar mais"
            contentDescription = "Pesquisar outras categorias desta conta"
            visibility = View.GONE
            minHeight = dp(48)
            setOnClickListener { if (scanning) stopScan() else expandSearch() }
        }
        statusRow.addView(count, LinearLayout.LayoutParams(0, -2, 1f))
        statusRow.addView(refreshButton, LinearLayout.LayoutParams(-2, -2))
        root.addView(statusRow, position + 1, LinearLayout.LayoutParams(-1, -2))
        root.addView(scanButton, position + 2, LinearLayout.LayoutParams(-1, -2).apply {
            marginStart = dp(16); marginEnd = dp(16)
        })
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                cancelPendingPlayback()
                clearScan()
                filterCatalog()
            }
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
                categoriesKnown = false
                cats = emptyList()
                cat = null
                loadCatalog(refreshCategories = true)
            }
        })
        catAdapter = RowAdapter(emptyList(), chip = true, onClick = { _, row ->
            val selected = row.tag as Xtream.Category
            if (selected in cats && (selected != cat || scanState != null)) {
                cat = selected
                categoryByType[type] = selected.id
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
        val playRequested = intent.getBooleanExtra("playNow", false)
        intent.removeExtra("playNow")
        if (requested != null) {
            type = requested.type
            intent.removeExtra("title")
        }
        if (!Addons.allowsVod(type, "xtream")) {
            type = if (type == "movie") "series" else "movie"
            if (!Addons.allowsVod(type, "xtream") || requested != null) { unavailable(); finish(); return }
        }
        if (savedInstanceState != null && savedInstanceState.getString("catalogAccount") == xt.accountId &&
            savedInstanceState.getString("catalogProfile") == initialProfile) {
            for (mediaType in listOf("movie", "series")) {
                savedInstanceState.getString("catalogCategory:$mediaType")?.let { categoryByType[mediaType] = it }
            }
            search.setText(savedInstanceState.getString("catalogSearch").orEmpty())
            val anchorId = savedInstanceState.getString("catalogAnchor")
            if (anchorId != null) {
                restoreCard = CardAnchor(anchorId, normalize(search.text.toString()), type,
                    categoryByType[type].orEmpty(), savedInstanceState.getInt("catalogAnchorOffset"))
            }
        }
        observedScope = Addons.vodScopeKey()
        loadCatalog(refreshCategories = true)
        if (requested != null) onItem(requested, playRequested)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("catalogType", type)
        if (::xt.isInitialized && ::search.isInitialized) {
            outState.putString("catalogAccount", xt.accountId)
            outState.putString("catalogProfile", initialProfile)
            outState.putString("catalogSearch", search.text.toString())
            categoryByType.forEach { (mediaType, id) -> outState.putString("catalogCategory:$mediaType", id) }
            val lm = grid.layoutManager as GridLayoutManager
            val position = grid.focusedChild?.let { grid.getChildAdapterPosition(it) } ?: lm.findFirstVisibleItemPosition()
            val visible = filtered.getOrNull(position)
            val card = returningCard ?: visible?.let { anchorFor(it, lm.findViewByPosition(position)?.top ?: 0) } ?: restoreCard
            if (card != null) {
                outState.putString("catalogAnchor", card.id)
                outState.putInt("catalogAnchorOffset", card.offset)
            }
        }
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        if (!::xt.isInitialized || isFinishing) return
        stopCatalogueWatch?.invoke()
        stopCatalogueWatch = Prefs.observeCatalogueChanges { refreshSourceState() }
        if (refreshSourceState()) return
        val card = returningCard ?: return
        returningCard = null
        if (filtered.isEmpty()) restoreCard = card
        else findAnchor(card)?.let { index -> showAnchor(index, card) }
    }

    override fun onPause() {
        stopCatalogueWatch?.invoke()
        stopCatalogueWatch = null
        super.onPause()
    }

    /** Clear stale rows before leaving, including when sync removes a source without reopening Settings. */
    private fun refreshSourceState(): Boolean {
        if (isFinishing || isDestroyed) return true
        if (currentAccount(type) == null) {
            generation++
            dismissEpisodePicker()
            job?.cancel()
            clearScan()
            searchJob?.cancel()
            playbackJob?.cancel()
            catalog = emptyList()
            filtered = emptyList()
            adapter.entries = emptyList()
            unavailable()
            finish()
            return true
        }
        val scope = Addons.vodScopeKey()
        if (scope != observedScope) {
            observedScope = scope
            restoreCard = returningCard ?: restoreCard
            returningCard = null
            loadCatalog(refreshCategories = true)
            return true
        }
        return false
    }

    private fun anchorFor(item: MetaItem, offset: Int = 0) =
        CardAnchor(item.id, normalize(search.text.toString()), type, cat?.id.orEmpty(), offset)

    private fun findAnchor(card: CardAnchor): Int? {
        if (card.query != normalize(search.text.toString()) || card.type != type || card.category != cat?.id.orEmpty()) return null
        return filtered.indexOfFirst { it.id == card.id }.takeIf { it >= 0 }
    }

    private fun showAnchor(index: Int, card: CardAnchor) {
        val target = minOf(filtered.size, maxOf(shown, index + 1, pageSize))
        if (target > shown) {
            adapter.appendEntries(filtered.subList(shown, target).toList())
            shown = target
        }
        (grid.layoutManager as GridLayoutManager).scrollToPositionWithOffset(index, card.offset)
        grid.doOnNextLayout {
            val current = adapter.entries.getOrNull(index) as? MetaItem
            if (!isFinishing && MobileNav.isTv(this) && current?.id == card.id) {
                grid.findViewHolderForAdapterPosition(index)?.itemView?.requestFocus()
            }
        }
        updateCount()
    }

    private fun chips() {
        typesAdapter.update(listOf("movie" to "🎬 Filmes", "series" to "📺 Séries").filter { Addons.allowsVod(it.first, "xtream") }.map { (k, v) -> Row((if (k == type) "● " else "") + v, tag = k) })
        catAdapter.update(cats.map { c -> Row((if (c == cat) "● " else "") + c.name, tag = c) })
    }

    private fun cancelPendingPlayback() {
        dismissEpisodePicker()
        if (playbackJob?.isActive != true) return
        playbackJob?.cancel()
        if (!loadingCatalog) progress.visibility = View.GONE
    }

    private fun loadCatalog(refreshCategories: Boolean = false, force: Boolean = false) {
        cancelPendingPlayback()
        val account = currentAccount(type) ?: run { unavailable(); finish(); return }
        job?.cancel()
        clearScan()
        searchJob?.cancel()
        val request = ++generation
        val ticket = Prefs.catalogueRevision.capture(Addons.vodScopeKey())
        loadingCatalog = true
        catalogFailed = false
        catalogIncomplete = false
        refreshButton.isEnabled = false
        scanButton.visibility = View.GONE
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
            try {
                if (refreshCategories) {
                    val loaded = try {
                        withContext(Dispatchers.IO) { account.categories(movies) }
                    } catch (_: java.io.IOException) {
                        // Some providers return the complete catalogue without exposing category metadata.
                        null
                    }
                    if (request != generation) return@launch
                    if (!Prefs.catalogueRevision.accepts(ticket, Addons.vodScopeKey()) || currentAccount(type) == null) {
                        refreshSourceState()
                        return@launch
                    }
                    categoriesKnown = loaded != null
                    if (loaded != null) {
                        cats = listOf(Xtream.Category("", "Todas")) + loaded
                        val selected = cats.firstOrNull { it.id == categoryByType[type] } ?: cats.first()
                        cat = selected
                        categoryByType[type] = selected.id
                        chips()
                    }
                }
                val category = cat?.id?.takeIf { it.isNotBlank() }
                val known = cats.takeIf { categoriesKnown }
                val result = withContext(Dispatchers.IO) {
                    account.catalogue(movies, category, force, known, checkpoint = { coroutineContext.ensureActive() })
                }
                if (request != generation) return@launch
                if (!Prefs.catalogueRevision.accepts(ticket, Addons.vodScopeKey()) || currentAccount(type) == null) {
                    refreshSourceState()
                    return@launch
                }
                catalogIncomplete = result.incomplete || (!categoriesKnown && category == null)
                catalog = result.items
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (request != generation) return@launch
                if (!Prefs.catalogueRevision.accepts(ticket, Addons.vodScopeKey()) || currentAccount(type) == null) {
                    refreshSourceState()
                    return@launch
                }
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
        val scope = Addons.vodScopeKey()
        val query = normalize(search.text.toString())
        val snapshot = catalog
        scanButton.isEnabled = false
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
            if (scope != Addons.vodScopeKey()) { refreshSourceState(); return@launch }
            filtered = matches
            shown = 0
            adapter.entries = emptyList()
            val anchor = restoreCard
            restoreCard = null
            val index = anchor?.let(::findAnchor)
            if (index != null) showAnchor(index, requireNotNull(anchor))
            else if (matches.isNotEmpty()) grid.scrollToPosition(0)
            empty.text = when {
                query.length >= 2 && cats.any { it.id.isNotBlank() } -> "Nenhum resultado no catálogo carregado. Usa Pesquisar mais para consultar outras categorias."
                catalogIncomplete -> "Catálogo incompleto. Experimenta outra categoria ou toca em Atualizar."
                query.isEmpty() -> "Sem conteúdo nesta categoria. Experimenta outra categoria."
                else -> "Não foram encontrados títulos para esta pesquisa."
            }
            empty.visibility = if (matches.isEmpty()) View.VISIBLE else View.GONE
            if (index == null) appendPage()
            updateScanButton()
        }
    }

    private fun clearScan() {
        scanSerial++
        searchJob?.cancel()
        scanState = null
        scanning = false
        if (::scanButton.isInitialized) scanButton.visibility = View.GONE
    }

    private fun stopScan() {
        scanSerial++
        searchJob?.cancel()
        scanning = false
        updateScanButton()
        updateCount()
    }

    private fun updateScanButton() {
        val state = scanState
        val query = normalize(search.text.toString())
        val available = !loadingCatalog && !catalogFailed && query.length >= 2 &&
            categoriesKnown && cats.any { it.id.isNotBlank() } && (state == null || state.canContinue || scanning)
        scanButton.visibility = if (available) View.VISIBLE else View.GONE
        scanButton.isEnabled = available
        scanButton.text = if (scanning) "Interromper pesquisa" else "Pesquisar mais categorias (até 3)"
        scanButton.contentDescription = scanButton.text
    }

    private fun updateCount() {
        val state = scanState
        count.text = if (state == null) {
            (if (catalogIncomplete) "Parcial · " else "") + "$shown de ${filtered.size} títulos"
        } else {
            val coverage = "${state.covered}/${state.categories.size} categorias verificadas"
            val status = when {
                scanning -> "A pesquisar…"
                state.refused -> "Fornecedor recusou ou limitou a pesquisa"
                state.complete -> "Pesquisa concluída"
                state.hits.size >= XtreamSearchSession.MAX_HITS -> "Limite de resultados; refina a pesquisa"
                state.canContinue -> "Pesquisa parcial"
                else -> "Cobertura incompleta"
            }
            "$shown de ${filtered.size} · $coverage · $status"
        }
    }

    private fun expandSearch() {
        if (loadingCatalog || catalogFailed || scanning || searchJob?.isActive == true || refreshSourceState()) return
        val account = currentAccount(type) ?: return
        val query = normalize(search.text.toString())
        if (query.length < 2 || !categoriesKnown) return
        val initial = scanState ?: XtreamSearchSession.start(query, cats.map { it.id }, filtered)
        if (!initial.canContinue) { scanState = initial; updateScanButton(); updateCount(); return }
        val serial = ++scanSerial
        val request = generation
        val scope = Addons.vodScopeKey()
        val movie = type == "movie"
        scanning = true
        updateScanButton()
        updateCount()
        searchJob = lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    XtreamSearchSession.advance(initial, { coroutineContext.ensureActive() }) { id ->
                        account.searchCategory(movie, id, initial.query) { coroutineContext.ensureActive() }
                    }
                }
                if (serial != scanSerial || request != generation || scope != Addons.vodScopeKey() || query != normalize(search.text.toString())) return@launch
                val lm = grid.layoutManager as GridLayoutManager
                val index = grid.focusedChild?.let { grid.getChildAdapterPosition(it) } ?: lm.findFirstVisibleItemPosition()
                val anchor = filtered.getOrNull(index)?.let { anchorFor(it, lm.findViewByPosition(index)?.top ?: 0) }
                val samePrefix = result.hits.size >= filtered.size && result.hits.take(filtered.size) == filtered
                scanState = result
                filtered = result.hits
                if (!samePrefix) {
                    shown = 0
                    adapter.entries = emptyList()
                    val target = anchor?.let(::findAnchor)
                    if (target != null) showAnchor(target, requireNotNull(anchor)) else appendPage()
                } else if (shown < pageSize || lm.findLastVisibleItemPosition() >= shown - 6) appendPage()
                empty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
                empty.text = when {
                    result.refused -> "O fornecedor recusou ou limitou a consulta. Não será repetida automaticamente."
                    result.complete -> "Não foram encontrados títulos nas categorias verificadas."
                    else -> "Nenhum resultado nas categorias consultadas. A cobertura ainda não está completa."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (request == generation) toast("Não foi possível pesquisar. Tenta novamente.")
            } finally {
                if (serial == scanSerial && request == generation && query == normalize(search.text.toString())) {
                    scanning = false
                    updateScanButton()
                    updateCount()
                }
            }
        }
    }

    private fun appendPage() {
        if (loadingCatalog || catalogFailed || shown >= filtered.size) {
            if (!loadingCatalog && !catalogFailed) updateCount()
            return
        }
        val end = minOf(shown + pageSize, filtered.size)
        val page = filtered.subList(shown, end).toList()
        shown = end
        adapter.appendEntries(page)
        updateCount()
    }

    private fun onItem(m: MetaItem, playImmediately: Boolean = false) {
        if (playbackJob?.isActive == true || refreshSourceState()) return
        if (!playImmediately && searchJob?.isActive == true && !scanning && !loadingCatalog) return
        if (scanning) stopScan()
        dismissEpisodePicker()
        val scope = Addons.vodScopeKey()
        val account = currentAccount(m.type) ?: run { unavailable(); return }
        if (m.id.startsWith("xtv:") && m.type == "movie") {
            if (account.streamFor(m.id) == null) { unavailable(); return }
            val resume = Prefs.resumeFor(m.id, m.id)
            if (playImmediately) {
                launchMovie(m, resume)
            } else {
                val request = generation
                episodeDialog = XtreamMovieSheet.show(this, m, resume, Prefs.isWatched(m.id),
                    isCurrent = { !isFinishing && !isDestroyed && generation == request &&
                        scope == Addons.vodScopeKey() && currentAccount("movie") != null }) { position ->
                    episodeDialog = null
                    if (generation == request && scope == Addons.vodScopeKey()) launchMovie(m, position)
                }
            }
            return
        }
        if (!m.id.startsWith("xts:") || m.type != "series") return
        progress.visibility = View.VISIBLE
        playbackJob = lifecycleScope.launch {
            val eps = try { withContext(Dispatchers.IO) { account.episodes(m.id.removePrefix("xts:")) } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { toast("Não foi possível carregar os episódios."); return@launch }
                finally { if (!loadingCatalog) progress.visibility = View.GONE }
            if (scope != Addons.vodScopeKey()) { refreshSourceState(); return@launch }
            if (currentAccount("series") == null) { unavailable(); return@launch }
            if (eps.isEmpty()) { toast("Esta série não tem episódios."); return@launch }
            val ordered = EpisodePresentation.ordered(eps)
            if (ordered.isEmpty()) { toast("Esta série não tem episódios válidos."); return@launch }
            val resume = ordered.firstOrNull { it.id == m.videoId && Prefs.resumeFor(it.id, m.id) > 0 }
            if (playImmediately && resume != null) {
                launchEpisode(m, ordered, resume)
                return@launch
            }
            val request = generation
            episodeDialog = XtreamEpisodePicker.show(this@XtreamActivity, m, ordered,
                isCurrent = {
                    !isFinishing && !isDestroyed && generation == request &&
                        scope == Addons.vodScopeKey() && currentAccount("series") != null
                }
            ) { episode ->
                episodeDialog = null
                if (generation == request && scope == Addons.vodScopeKey() && currentAccount("series") != null) {
                    playEpisode(m, ordered, episode)
                }
            }
        }
    }

    private fun launchMovie(m: MetaItem, startAt: Long) {
        if (playbackJob?.isActive == true || refreshSourceState() || currentAccount("movie")?.streamFor(m.id) == null) return
        val scope = Addons.vodScopeKey()
        val request = generation
        progress.visibility = View.VISIBLE
        playbackJob = lifecycleScope.launch {
            val found = try {
                withContext(Dispatchers.IO) {
                    try { if (Prefs.subLang == "off") null else kotlinx.coroutines.withTimeoutOrNull(7000) { SubFinder.find(m.name, "movie") } }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { null }
                }
            } finally {
                if (!loadingCatalog) progress.visibility = View.GONE
            }
            if (request != generation || scope != Addons.vodScopeKey()) { refreshSourceState(); return@launch }
            val stream = currentAccount("movie")?.streamFor(m.id) ?: run { unavailable(); return@launch }
            Session.vod(m, m.id, listOf(stream), 0, found?.takeIf { it.type == "movie" }?.subs ?: emptyList(),
                emptyList(), startAt.coerceAtLeast(0))
            returningCard = anchorFor(m, grid.findViewHolderForAdapterPosition(filtered.indexOfFirst { it.id == m.id })?.itemView?.top ?: 0)
            PlayerActivity.start(this@XtreamActivity)
        }
    }

    override fun onDestroy() {
        dismissEpisodePicker()
        super.onDestroy()
    }

    private fun playEpisode(m: MetaItem, all: List<Episode>, ep: Episode) {
        if (playbackJob?.isActive == true) return
        playbackJob = lifecycleScope.launch { launchEpisode(m, all, ep) }
    }

    private suspend fun launchEpisode(m: MetaItem, all: List<Episode>, ep: Episode) {
        if (refreshSourceState()) return
        val scope = Addons.vodScopeKey()
        if (currentAccount("series")?.streamFor(ep.id) == null) { unavailable(); return }
        progress.visibility = View.VISIBLE
        val found = try {
            withContext(Dispatchers.IO) {
                try { if (Prefs.subLang == "off") null else kotlinx.coroutines.withTimeoutOrNull(7000) { SubFinder.find(m.name, "series", ep.season, ep.episode) } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { null }
            }
        } finally {
            if (!loadingCatalog) progress.visibility = View.GONE
        }
        if (scope != Addons.vodScopeKey()) { refreshSourceState(); return }
        val account = currentAccount("series") ?: run { unavailable(); return }
        val stream = account.streamFor(ep.id) ?: return
        val profile = initialProfile
        val identity = account.accountId
        Session.vod(m, ep.id, listOf(stream), 0, found?.takeIf { it.type == "series" }?.subs ?: emptyList(), all, Prefs.resumeFor(ep.id, m.id))
        Session.directStream = { id ->
            if (Prefs.profileId != profile || !Addons.allowsVod("series", "xtream")) null
            else Addons.xtreamSources().asSequence().map { it.second }.firstOrNull { it.accountId == identity }?.streamFor(id)
        }
        returningCard = anchorFor(m, grid.findViewHolderForAdapterPosition(filtered.indexOfFirst { it.id == m.id })?.itemView?.top ?: 0)
        PlayerActivity.start(this@XtreamActivity)
    }
}
