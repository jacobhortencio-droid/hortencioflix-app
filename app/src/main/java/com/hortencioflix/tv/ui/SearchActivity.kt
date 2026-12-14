package com.hortencioflix.tv.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.view.doOnNextLayout
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.HomeData
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.Prefs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SearchActivity : BaseActivity() {
    private lateinit var query: EditText
    private lateinit var status: TextView
    private lateinit var progress: View
    private lateinit var emptyPanel: View
    private lateinit var emptyTitle: TextView
    private lateinit var emptyBody: TextView
    private lateinit var emptyAction: TextView
    private lateinit var adapter: MetaGridAdapter
    private var job: Job? = null
    private var results: List<MetaItem> = emptyList()
    private var popular: List<MetaItem> = emptyList()
    private var sourceScope = ""
    private var stopCatalogueWatch: (() -> Unit)? = null
    private var filter = "all"
    private var searchProfile = ""
    private var pendingAnchor: SearchContinuity.Anchor? = null
    private var lastQuery = ""
    private var loading = false
    private var failed = false
    private var incomplete = false
    private var cellWidth = 0
    private lateinit var chips: Map<String, TextView>
    private lateinit var grid: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = MobileNav.isTv(this)
        setContentView(if (tv) R.layout.activity_search_tv else R.layout.activity_search)
        query = findViewById(R.id.query)
        status = findViewById(R.id.status)
        progress = findViewById(R.id.progress)
        emptyPanel = findViewById(R.id.search_empty)
        emptyTitle = findViewById(R.id.search_empty_title)
        emptyBody = findViewById(R.id.search_empty_body)
        emptyAction = findViewById(R.id.search_empty_action)
        val clear = findViewById<View>(R.id.clear)
        ViewCompat.setAccessibilityHeading(findViewById(R.id.search_heading), true)
        ViewCompat.setAccessibilityHeading(emptyTitle, true)
        searchProfile = Prefs.profileId
        sourceScope = Addons.vodScopeKey()
        val saved = savedInstanceState?.takeIf { it.getString("searchProfile") == searchProfile }
        filter = SearchContinuity.filter(saved?.getString("searchFilter") ?: Prefs.str("searchType"))
        if (saved != null && saved.getString("anchorScope") == sourceScope) {
            val id = saved.getString("anchorId")
            val type = saved.getString("anchorType")
            if (!id.isNullOrEmpty() && !type.isNullOrEmpty()) {
                pendingAnchor = SearchContinuity.Anchor(sourceScope, saved.getString("searchText").orEmpty().trim(),
                    filter, SearchContinuity.TitleKey(type, id), saved.getInt("anchorOffset"), saved.getBoolean("anchorFocused"))
            }
        }

        grid = findViewById(R.id.grid)
        cellWidth = dp(120)
        adapter = MetaGridAdapter({ cellWidth }, { open(it) }, null, { q -> query.setText(q); query.setSelection(q.length); submit(q) })
        val lm = GridLayoutManager(this, 3)
        lm.spanSizeLookup = adapter.spanLookup(lm.spanCount)
        grid.layoutManager = lm
        grid.adapter = adapter
        grid.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft && right > left) {
                val available = right - left - grid.paddingStart - grid.paddingEnd
                val target = dp(((if (tv) 126 else 120) * Prefs.posterScale()).toInt())
                val span = (available / target).coerceAtLeast(2)
                cellWidth = (available / span).coerceAtLeast(1)
                lm.spanCount = span
                lm.spanSizeLookup = adapter.spanLookup(span)
                grid.post { adapter.notifyItemRangeChanged(0, adapter.itemCount) }
            }
        }
        grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(query.windowToken, 0)
            }
        })

        chips = mapOf("all" to findViewById(R.id.f_all), "movie" to findViewById(R.id.f_movie), "series" to findViewById(R.id.f_series))
        for ((k, v) in chips) v.setOnClickListener { selectFilter(k) }

        query.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim() ?: ""
                clear.visibility = if (q.isEmpty()) View.GONE else View.VISIBLE
                schedule(q)
            }
        })
        query.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            ) {
                submit(query.text.toString().trim())
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(query.windowToken, 0)
                true
            } else false
        }
        clear.setOnClickListener { query.setText(""); query.requestFocus() }
        query.isSaveEnabled = false
        saved?.getString("searchText")?.let { text ->
            query.setText(text)
            query.setSelection(text.length)
        }

        lifecycleScope.launch {
            val scope = sourceScope
            val suggestions = withContext(Dispatchers.IO) {
                val rows = HomeData.loadRows().filter { r -> r.second.any { it.type == "movie" || it.type == "series" } }
                val a = rows.getOrNull(0)?.second ?: emptyList()
                val b = rows.getOrNull(1)?.second ?: emptyList()
                val mixed = ArrayList<MetaItem>()
                for (i in 0 until maxOf(a.size, b.size)) { a.getOrNull(i)?.let { mixed.add(it) }; b.getOrNull(i)?.let { mixed.add(it) } }
                mixed.distinctBy { it.id }.take(30)
            }
            if (scope == Addons.vodScopeKey()) {
                popular = suggestions
                if (lastQuery.isEmpty()) render()
            }
        }
        render()
        MobileNav.attach(this, "search")
        // Na TV o cursor começa na caixa de pesquisa; no telemóvel o teclado só abre quando tocas nela
        // (antes tapava logo metade das sugestões).
        if (tv) query.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        stopCatalogueWatch?.invoke()
        stopCatalogueWatch = Prefs.observeCatalogueChanges(::refreshCatalogueScope)
        refreshCatalogueScope()
    }

    override fun onPause() {
        stopCatalogueWatch?.invoke()
        stopCatalogueWatch = null
        super.onPause()
    }

    private fun refreshCatalogueScope() {
        val scope = Addons.vodScopeKey()
        if (sourceScope != scope) {
            sourceScope = scope
            popular = emptyList()
            pendingAnchor = null
            if (searchProfile != Prefs.profileId) {
                searchProfile = Prefs.profileId
                filter = SearchContinuity.filter(Prefs.str("searchType"))
                if (query.text.isNotEmpty()) query.setText("") else schedule("")
            } else schedule(query.text.toString().trim())
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("searchText", query.text.toString())
        outState.putString("searchFilter", filter)
        outState.putString("searchProfile", searchProfile)
        (visibleAnchor() ?: pendingAnchor)?.let { anchor ->
            outState.putString("anchorScope", anchor.scope)
            outState.putString("anchorId", anchor.title.id)
            outState.putString("anchorType", anchor.title.type)
            outState.putInt("anchorOffset", anchor.offset)
            outState.putBoolean("anchorFocused", anchor.focused)
        }
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (query.text.isNotEmpty()) { query.setText(""); return }
        if (MobileNav.back(this)) return
        @Suppress("DEPRECATION")
        super.onBackPressed()
    }

    private fun selectFilter(value: String) {
        val chosen = SearchContinuity.filter(value)
        if (chosen != filter) {
            filter = chosen
            pendingAnchor = null
            if (searchProfile == Prefs.profileId) Prefs.put("searchType", chosen)
            (grid.layoutManager as GridLayoutManager).scrollToPositionWithOffset(0, 0)
        }
        render()
    }

    private fun visibleAnchor(): SearchContinuity.Anchor? {
        if (lastQuery.length < 2 || loading || sourceScope != Addons.vodScopeKey()) return null
        val layout = grid.layoutManager as GridLayoutManager
        val focused = grid.focusedChild
        val position = if (focused != null) grid.getChildAdapterPosition(focused) else layout.findFirstVisibleItemPosition()
        val title = adapter.entries.getOrNull(position) as? MetaItem ?: return null
        val card = layout.findViewByPosition(position) ?: return null
        return SearchContinuity.Anchor(sourceScope, lastQuery, filter, SearchContinuity.TitleKey(title.type, title.id),
            (layout.getDecoratedTop(card) - grid.paddingTop).coerceIn(-grid.height, grid.height), focused != null)
    }

    private fun restoreAnchor() {
        val anchor = pendingAnchor ?: return
        if (loading) return
        pendingAnchor = null
        if (!anchor.applies(sourceScope, lastQuery, filter)) return
        val position = adapter.entries.indexOfFirst { it is MetaItem && it.id == anchor.title.id && it.type == anchor.title.type }
        if (position < 0) return
        val layout = grid.layoutManager as GridLayoutManager
        layout.scrollToPositionWithOffset(position, anchor.offset.coerceIn(-grid.height, grid.height))
        if (anchor.focused && MobileNav.isTv(this)) grid.doOnNextLayout {
            if (anchor.applies(Addons.vodScopeKey(), lastQuery, filter)) {
                val entry = adapter.entries.getOrNull(position) as? MetaItem
                if (entry != null && entry.id == anchor.title.id && entry.type == anchor.title.type)
                    layout.findViewByPosition(position)?.requestFocus()
            }
        }
    }

    private fun open(m: MetaItem) {
        if (sourceScope != Addons.vodScopeKey() ||
            Addons.filterVodRows(listOf("selected" to listOf(m))).isEmpty()) {
            refreshCatalogueScope()
            return
        }
        if (lastQuery.length >= 2) Prefs.addRecentSearch(lastQuery)
        DetailsActivity.open(this, m)
    }

    private fun schedule(q: String) {
        job?.cancel()
        if (pendingAnchor?.applies(sourceScope, q, filter) == false) pendingAnchor = null
        lastQuery = q
        results = emptyList()
        failed = false
        incomplete = false
        loading = q.length >= 2 && !Addons.selectedXtreamMissing()
        render()
        if (loading) job = lifecycleScope.launch { delay(600); search(q) }
    }

    private fun submit(q: String) {
        if (q.length < 2 || Addons.selectedXtreamMissing()) return
        Prefs.addRecentSearch(q)
        job?.cancel()
        job = lifecycleScope.launch { search(q) }
    }

    private suspend fun search(q: String) {
        val ticket = Prefs.catalogueRevision.capture(Addons.vodScopeKey())
        if (lastQuery != q || Addons.selectedXtreamMissing()) return
        loading = true
        failed = false
        incomplete = false
        results = emptyList()
        render()
        val items = try {
            Addons.searchMerged(q)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (lastQuery != q || !Prefs.catalogueRevision.accepts(ticket, Addons.vodScopeKey())) {
            refreshCatalogueScope()
            return
        }
        results = items?.items.orEmpty()
        incomplete = items?.incomplete == true
        failed = items == null
        loading = false
        val restoringPosition = pendingAnchor != null
        render()
        restoreAnchor()
        if (!restoringPosition && results.isNotEmpty() && allowsEditorialMotion()) grid.animateIn()
    }

    private fun render() {
        window.decorView.bindCatalogueScope()
        val scoped = Addons.filterVodRows(listOf("search" to results)).flatMap { it.second }
        for ((k, v) in chips) {
            v.isSelected = k == filter
            val label = getString(when (k) {
                "movie" -> R.string.library_movies
                "series" -> R.string.library_series
                else -> R.string.library_all
            })
            v.text = if (scoped.isNotEmpty()) getString(R.string.search_filter_with_count, label,
                if (k == "all") scoped.size else scoped.count { it.type == k }) else label
        }
        emptyPanel.isVisible = false
        progress.isVisible = loading
        if (Addons.selectedXtreamMissing()) {
            if (adapter.entries.isNotEmpty()) adapter.entries = emptyList()
            showEmpty(getString(R.string.catalogue_source_removed), R.string.catalogue_choose_source, R.string.catalogue_change_scope) {
                SettingsActivity.openCatalogue(this)
            }
            return
        }
        val e = ArrayList<Any>()
        fun pass(m: MetaItem) = filter == "all" || m.type == filter
        status.isVisible = lastQuery.isNotEmpty()
        if (lastQuery.length < 2) {
            status.setText(R.string.search_short)
            val rec = Prefs.recentSearches()
            if (rec.isNotEmpty()) {
                e.add(HeaderAction("Pesquisas recentes", "Limpar") { Prefs.clearRecentSearches(); render() })
                e.add(ChipsRow(rec))
            }
            val pop = Addons.filterVodRows(listOf("suggestions" to popular)).flatMap { it.second }.filter { pass(it) }
            if (pop.isNotEmpty()) { e.add(getString(R.string.availability_search_popular)); e.addAll(pop) }
        } else {
            val list = scoped.filter { pass(it) }
            when {
                loading -> status.text = getString(R.string.search_loading, lastQuery)
                list.isNotEmpty() -> {
                    val summary = resources.getQuantityString(R.plurals.availability_search_discovery_results, list.size, list.size, lastQuery)
                    status.text = if (incomplete) getString(R.string.search_partial_results, summary) else summary
                }
                failed || (incomplete && results.isEmpty()) ->
                    showEmpty(getString(R.string.search_retry_title), R.string.search_retry_body, R.string.home_retry) { submit(lastQuery) }
                results.isNotEmpty() -> showEmpty(getString(R.string.search_filtered_title), R.string.search_filtered_body, R.string.library_show_all) {
                    selectFilter("all")
                    if (MobileNav.isTv(this)) chips.getValue("all").requestFocus()
                }
                else -> showEmpty(getString(R.string.search_empty_title, lastQuery), R.string.search_empty_body, R.string.search_clear) {
                    query.setText("")
                    query.requestFocus()
                }
            }
            e.addAll(list)
        }
        if (adapter.entries != e) adapter.entries = e
    }

    private fun showEmpty(title: String, body: Int, action: Int, onAction: () -> Unit) {
        status.isVisible = false
        emptyTitle.text = title
        emptyBody.setText(body)
        emptyAction.setText(action)
        emptyAction.setOnClickListener { onAction() }
        emptyPanel.isVisible = true
    }
}
