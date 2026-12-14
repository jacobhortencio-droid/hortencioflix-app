package com.hortencioflix.tv.ui

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.leanback.app.RowsSupportFragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.ListRow
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.OnItemViewClickedListener
import androidx.leanback.widget.OnItemViewSelectedListener
import androidx.lifecycle.lifecycleScope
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

class TvLibraryActivity : BaseActivity() {
    private val shelves = ArrayObjectAdapter(ListRowPresenter())
    private var shown: Shelves? = null
    private var loadJob: Job? = null
    private lateinit var rows: RowsSupportFragment
    private lateinit var status: View
    private lateinit var message: TextView
    private lateinit var retry: View
    private lateinit var feature: View
    private lateinit var featureTitle: TextView
    private lateinit var featureInfo: TextView
    private lateinit var featureProgress: ProgressBar
    private var featuredId: String? = null

    private data class Shelves(val profile: Prefs.Profile, val continuing: List<MetaItem>, val saved: List<MetaItem>)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tv_library)
        status = findViewById(R.id.tv_library_status)
        message = findViewById(R.id.tv_library_message)
        retry = findViewById(R.id.tv_library_retry)
        feature = findViewById(R.id.tv_library_feature)
        featureTitle = findViewById(R.id.tv_library_feature_title)
        featureInfo = findViewById(R.id.tv_library_feature_info)
        featureProgress = findViewById(R.id.tv_library_feature_progress)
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
        rows.onItemViewSelectedListener = OnItemViewSelectedListener { _, item, _, _ ->
            if (item is MetaItem) showFeature(item)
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
            showFeature(null)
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
                        Addons.filterVodRows(listOf("library" to Stremio.libraryItems())).flatMap { it.second }.filterNot { it.id in alreadyWatching }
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
            if (shelves.size() > 0) {
                val rowIndex = selected.coerceIn(0, shelves.size() - 1)
                rows.setSelectedPosition(rowIndex, false)
                val row = shelves.get(rowIndex) as ListRow
                showFeature(row.adapter.get(0) as MetaItem)
            } else {
                showFeature(null)
            }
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

    private fun showFeature(item: MetaItem?) {
        val changed = featuredId != item?.id
        featuredId = item?.id
        feature.isVisible = item != null
        if (item == null) return
        featureTitle.text = item.name
        featureInfo.text = item.info
        featureInfo.isVisible = item.info.isNotBlank()
        featureProgress.isVisible = item.progress > 0f
        featureProgress.progress = (item.progress.coerceIn(0f, 1f) * 100).toInt()
        if (changed) {
            featureTitle.animate().cancel()
            val animate = allowsEditorialMotion()
            featureTitle.alpha = if (animate) 0.65f else 1f
            if (animate) featureTitle.animate().alpha(1f).setDuration(180).start()
        }
    }

    private companion object {
        const val CONTINUE_ROW = 1L
    }
}
