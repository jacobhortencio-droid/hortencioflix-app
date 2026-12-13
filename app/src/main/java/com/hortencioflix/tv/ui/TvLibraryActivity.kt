package com.hortencioflix.tv.ui

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.leanback.app.RowsSupportFragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.lifecycle.lifecycleScope
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.HomeData
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.Stremio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TvLibraryActivity : BaseActivity() {
    private val shelves = ArrayObjectAdapter(ListRowPresenter())
    private var shown: Shelves? = null
    private var loadJob: Job? = null
    private lateinit var rows: RowsSupportFragment
    private lateinit var status: View
    private lateinit var message: TextView
    private lateinit var retry: View

    private data class Shelves(val profile: Prefs.Profile, val continuing: List<MetaItem>, val saved: List<MetaItem>)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tv_library)
        status = findViewById(R.id.tv_library_status)
        message = findViewById(R.id.tv_library_message)
        retry = findViewById(R.id.tv_library_retry)
        retry.setOnClickListener { load() }
        val back = findViewById<View>(R.id.tv_library_back)
        back.setOnClickListener { finish() }
        ViewCompat.setAccessibilityHeading(findViewById(R.id.tv_library_title), true)
        rows = supportFragmentManager.findFragmentById(R.id.tv_library_rows) as? RowsSupportFragment
            ?: RowsSupportFragment().also {
                supportFragmentManager.beginTransaction().replace(R.id.tv_library_rows, it).commitNow()
            }
        rows.adapter = shelves
        rows.onItemViewClickedListener = OnItemViewClickedListener { _, item, _, row ->
            val continuing = (row as? ListRow)?.headerItem?.id == CONTINUE_ROW
            if (item is MetaItem) DetailsActivity.open(this, item, play = continuing && resumeOnTap())
        }
        back.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        val profile = Prefs.currentProfile()
        findViewById<TextView>(R.id.tv_library_profile).text = getString(R.string.tv_library_profile, profile.name)
        if (shown?.profile?.id != profile.id) {
            shown = null
            shelves.clear()
            message.setText(R.string.library_loading)
            status.isVisible = true
        }
        if (retry.hasFocus()) findViewById<View>(R.id.tv_library_back).requestFocus()
        retry.isVisible = false
        loadJob?.cancel()
        loadJob = lifecycleScope.launch {
            val content = try {
                withContext(Dispatchers.IO) {
                    val linkedProfile = profile.id == "main" && !profile.kids
                    val continuing = HomeData.continueItems(includeStremio = linkedProfile)
                    val alreadyWatching = continuing.mapTo(hashSetOf()) { it.id }
                    val saved = if (linkedProfile) {
                        Stremio.libraryItems().filterNot { it.id in alreadyWatching }
                    } else emptyList()
                    Shelves(profile, continuing, saved)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (shelves.size() == 0) {
                    message.setText(R.string.library_error)
                    status.isVisible = true
                    retry.isVisible = true
                }
                return@launch
            }
            if (content.profile.id == Prefs.profileId) render(content)
        }
    }

    override fun onPause() {
        loadJob?.cancel()
        super.onPause()
    }

    private fun render(content: Shelves) {
        if (shown != content) {
            val selected = rows.selectedPosition
            shelves.clear()
            addShelf(CONTINUE_ROW, getString(R.string.library_continue), content.continuing)
            addShelf(2L, getString(R.string.library_saved, content.saved.size), content.saved)
            if (shelves.size() > 0) rows.setSelectedPosition(selected.coerceIn(0, shelves.size() - 1), false)
            shown = content
        }
        status.isVisible = shelves.size() == 0
        if (status.isVisible) message.setText(R.string.tv_library_empty_body)
    }

    private fun addShelf(id: Long, title: String, items: List<MetaItem>) {
        if (items.isEmpty()) return
        val cards = ArrayObjectAdapter(CardPresenter()).apply { addAll(0, items) }
        shelves.add(ListRow(HeaderItem(id, title), cards))
    }

    private companion object {
        const val CONTINUE_ROW = 1L
    }
}
