package com.hortencioflix.tv.ui

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.dispose
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.SourcePicker
import com.hortencioflix.tv.data.Episode
import com.hortencioflix.tv.data.Http
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.Session
import com.hortencioflix.tv.data.Stremio
import com.hortencioflix.tv.data.StreamItem
import com.hortencioflix.tv.data.SubtitleItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

/** Informação extraída do texto de uma fonte (tamanho, codec, áudio, idioma…). */
data class SourceInfo(val quality: String, val size: String, val seeds: Int, val badges: List<String>, val portuguese: Boolean)

object SourceParser {
    private val sizeRe = Regex("(\\d+(?:[.,]\\d+)?)\\s?(GB|MB|GiB|MiB)", RegexOption.IGNORE_CASE)
    private val seedsRe = Regex("👤\\s?(\\d+)")
    private val flagRe = Regex("[\\x{1F1E6}-\\x{1F1FF}]{2}")

    fun qualityLabel(q: Int) = when (q) { 2160 -> "4K"; 1440 -> "1440p"; 1080 -> "1080p"; 720 -> "720p"; 480 -> "SD"; else -> "?" }

    fun parse(s: StreamItem): SourceInfo {
        val text = "${s.name} ${s.title} ${s.filename}"
        val t = text.lowercase()
        val badges = ArrayList<String>()
        val size = sizeRe.find(text)?.let { "${it.groupValues[1]} ${it.groupValues[2].uppercase().replace("IB", "B")}" } ?: ""
        if (size.isNotEmpty()) badges.add("💾 $size")
        when {
            "hevc" in t || "x265" in t || "h265" in t || "h.265" in t -> badges.add("HEVC")
            "av1" in t -> badges.add("AV1")
            "x264" in t || "h264" in t || "h.264" in t || "avc" in t -> badges.add("H.264")
        }
        com.hortencioflix.tv.data.VideoRange.label(text)?.let { badges.add(it) }
        when (com.hortencioflix.tv.data.SourceFilters.source(text)) {
            "remux" -> badges.add("Remux")
            "cam" -> badges.add("📹 CAM/TS")
        }
        when {
            "atmos" in t -> badges.add("Atmos")
            "7.1" in t -> badges.add("7.1")
            "5.1" in t || "6ch" in t || "ddp5" in t -> badges.add("5.1")
        }
        when (com.hortencioflix.tv.data.AudioLang.of(text)) {
            "br" -> badges.add("🔊 PT-BR")
            "pt" -> badges.add("🔊 PT-PT")
            "por" -> badges.add("🔊 Português")
        }
        val flags = flagRe.findAll(text).map { it.value }.distinct().take(4).toList()
        if (flags.isNotEmpty()) badges.add(flags.joinToString(""))
        val seeds = seedsRe.find(text)?.groupValues?.get(1)?.toIntOrNull() ?: -1
        if (seeds >= 0) badges.add("👤 $seeds")
        val pt = "🇵🇹" in text || "🇧🇷" in text || "portugu" in t || "dublado" in t || "pt-br" in t || Regex("\\b(por|pt)\\b").containsMatchIn(t)
        return SourceInfo(qualityLabel(s.quality), size, seeds, badges, pt)
    }
}

class DetailsActivity : BaseActivity() {
    companion object {
        fun open(ctx: Context, meta: MetaItem, play: Boolean = false) {
            if (!Debounce.ok("details")) return
            if (XtreamActivity.openTitle(ctx, meta, play)) return
            if (meta.id.startsWith("m3u:") || meta.id.startsWith("iptv:")) {
                if (ctx is androidx.fragment.app.FragmentActivity && IptvVod.resume(ctx, meta)) return
                if (meta.id.startsWith("m3u:")) return
            }
            ctx.startActivity(Intent(ctx, DetailsActivity::class.java).putExtra("meta", meta).putExtra("play", play))
        }
    }

    private lateinit var meta: MetaItem
    private var full: JSONObject? = null
    private var episodes: List<Episode> = emptyList()
    private var seasons: List<Int> = emptyList()
    private var currentSeason = -1
    private var episodeFilter = EpisodePresentation.Filter.ALL
    private var episodePage = 0
    private var restoredSeason: Int? = null
    private var returnEpisodeId: String? = null
    private var visibleEpisodeIds: Set<String> = emptySet()
    private var profileAtOpen = ""
    private var videoId = ""
    private var streamLookup = Addons.StreamLookup(emptyList())
    private val streams: List<StreamItem> get() = streamLookup.streams
    private var infos: List<SourceInfo> = emptyList()
    private var subs: List<SubtitleItem> = emptyList()
    private var streamsFor = ""
    private var checkingSourcesFor: String? = null
    private var loadJob: Job? = null
    private var autoPlayed = false
    /** Filtros ativos: grupo → valores (ex.: "img" → {"dv","hdr10p"}, "q" → {"4K"}). OU no grupo, E entre grupos. */
    private val filters = LinkedHashMap<String, MutableSet<String>>()
    /** Ordem da lista: "" (a melhor primeiro), "big" (maior ficheiro) ou "small" (mais leve). */
    private var sortMode = ""
    /** Aviso por cima da lista (ex.: «Sem fontes Dolby Vision neste título»). */
    private var notice = ""
    private var trailerId = ""

    private lateinit var titleView: TextView
    private lateinit var info: TextView
    private lateinit var desc: TextView
    private lateinit var btnPlay: TextView
    private lateinit var btnLib: TextView
    private lateinit var seasonsView: RecyclerView
    private lateinit var episodesView: RecyclerView
    private lateinit var streamsView: RecyclerView
    private lateinit var streamsTitle: TextView
    private lateinit var streamsLoading: View
    private lateinit var sourcesRecovery: View
    private lateinit var sourcesRecoveryMessage: TextView
    private lateinit var sourcesRetry: TextView
    private lateinit var sourcesPanel: View
    private lateinit var filtersView: RecyclerView
    private lateinit var seasonAdapter: RowAdapter
    private lateinit var episodeAdapter: EpisodeAdapter
    private lateinit var sourceAdapter: SourceAdapter
    private lateinit var filterAdapter: RowAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_details)
        @Suppress("DEPRECATION")
        val m = intent.getSerializableExtra("meta") as? MetaItem
        if (m == null) { finish(); return }
        meta = m
        profileAtOpen = Prefs.profileId
        if (savedInstanceState != null) {
            autoPlayed = true
            restoredSeason = savedInstanceState.getInt("episode.season", -1).takeIf { it >= 0 }
            episodePage = savedInstanceState.getInt("episode.page", 0).coerceAtLeast(0)
            episodeFilter = EpisodePresentation.Filter.entries.firstOrNull {
                it.name == savedInstanceState.getString("episode.filter")
            } ?: EpisodePresentation.Filter.ALL
        }

        titleView = findViewById(R.id.title)
        info = findViewById(R.id.info)
        desc = findViewById(R.id.description)
        btnPlay = findViewById(R.id.btn_play)
        btnLib = findViewById(R.id.btn_library)
        seasonsView = findViewById(R.id.seasons)
        episodesView = findViewById(R.id.episodes)
        streamsView = findViewById(R.id.streams)
        streamsTitle = findViewById(R.id.streams_title)
        streamsLoading = findViewById(R.id.streams_loading)
        sourcesRecovery = findViewById(R.id.sources_recovery)
        sourcesRecoveryMessage = findViewById(R.id.sources_recovery_message)
        sourcesRetry = findViewById(R.id.sources_retry)
        sourcesPanel = findViewById(R.id.sources_panel)
        filtersView = findViewById(R.id.source_filters)

        layoutForOrientation()
        setupSectionLinks()

        titleView.text = meta.name
        info.text = meta.info
        showSynopsis(meta.description)
        showBackground(meta.background)

        seasonAdapter = RowAdapter(emptyList(), chip = true, onClick = { _, r -> showSeason(r.tag as Int) })
        seasonsView.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        seasonsView.adapter = seasonAdapter

        episodeAdapter = EpisodeAdapter({ ep -> loadStreams(ep.id, fromEpisode = true) }, { ep -> episodeMenu(ep) })
        findViewById<View>(R.id.episode_filter).setOnClickListener {
            val filters = EpisodePresentation.Filter.entries
            choiceDialog(getString(R.string.details_episode_filter), filters.map(::episodeFilterLabel)) { index ->
                filters.getOrNull(index)?.let {
                    episodeFilter = it
                    episodePage = 0
                    showSeason(currentSeason)
                }
            }
        }
        findViewById<View>(R.id.episode_previous_page).setOnClickListener {
            if (episodePage > 0) { episodePage--; showSeason(currentSeason) }
        }
        findViewById<View>(R.id.episode_next_page).setOnClickListener {
            episodePage++
            showSeason(currentSeason)
        }
        episodesView.layoutManager = LinearLayoutManager(this)
        episodesView.adapter = episodeAdapter

        sourceAdapter = SourceAdapter { i ->
            val s = streams.getOrNull(i)
            if (s != null && com.hortencioflix.tv.data.TorboxApi.canQueue(s)) TorboxQueue.ask(this, s, meta.copy(name = titleView.text.toString()), streamsFor) { play(i) }
            else play(i)
        }
        streamsView.layoutManager = LinearLayoutManager(this)
        streamsView.adapter = sourceAdapter

        filterAdapter = RowAdapter(emptyList(), chip = true, onClick = { _, r -> onFilterChip(r.tag as String) })
        filtersView.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        filtersView.adapter = filterAdapter

        btnPlay.setOnClickListener {
            val video = currentVideo()
            when (availabilityFor(video)) {
                TitleAvailability.READY -> quickPlay()
                TitleAvailability.CHECKING -> Unit
                else -> loadStreams(video)
            }
        }
        findViewById<View>(R.id.btn_sources).setOnClickListener { loadStreams(currentVideo()) }
        findViewById<View>(R.id.sources_close).setOnClickListener { hideSources() }
        findViewById<View>(R.id.details_back).apply {
            visibility = if (isTv) View.GONE else View.VISIBLE
            setOnClickListener { finishAfterTransition() }
        }
        btnLib.setOnClickListener { toggleLibrary() }
        btnLib.visibility = if (Stremio.loggedIn) View.VISIBLE else View.GONE
        findViewById<View>(R.id.btn_trailer).setOnClickListener { openTrailer() }
        findViewById<View>(R.id.btn_share).setOnClickListener { share() }
        // «Ver na TV»: só no telemóvel e com a Roku configurada (Definições › Roku)
        findViewById<View>(R.id.btn_tv).apply {
            visibility = if (com.hortencioflix.tv.data.RokuRemote.available && !packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)) View.VISIBLE else View.GONE
            setOnClickListener { sendToTv() }
        }
        desc.setOnClickListener {
            desc.maxLines = if (desc.maxLines == 3) Int.MAX_VALUE else 3
            updateSynopsisState()
        }
        updatePlayButton()
        updateLibButton()
        btnPlay.requestFocus()
        if (savedInstanceState == null && allowsEditorialMotion()) animateEntry()

        loadMeta()
    }

    private fun showPanel() {
        sourcesPanel.animate().cancel()
        if (sourcesPanel.visibility == View.VISIBLE && sourcesPanel.alpha == 1f) return
        val motion = allowsEditorialMotion()
        sourcesPanel.visibility = View.VISIBLE
        findViewById<View>(R.id.scroll).importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        findViewById<View>(R.id.details_back).importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        if (isTv) findViewById<View>(R.id.sources_close).requestFocus()
        sourcesPanel.alpha = if (motion) 0f else 1f
        sourcesPanel.translationY = if (motion) dp(24).toFloat() else 0f
        if (motion) sourcesPanel.animate().alpha(1f).translationY(0f).setDuration(200).start()
    }

    private val isTv by lazy { MobileNav.isTv(this) }

    private fun isLandscape() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun layoutForOrientation() {
        val dm = resources.displayMetrics
        val bg = findViewById<ImageView>(R.id.bg_image)
        val scrim = findViewById<View>(R.id.bg_scrim)
        val content = findViewById<LinearLayout>(R.id.content)
        // O trailer tem a sua própria janela: no ecrã deitado/TV fica à direita, ao lado do texto;
        // no telemóvel ao alto fica em cima, e o título começa por baixo dele. Nunca por trás do texto.
        val box = findViewById<FrameLayout>(R.id.trailer_box)
        val withTrailer = Trailer.autoEnabled() && allowsEditorialMotion()
        val stage = findViewById<View>(R.id.details_stage)
        if (isLandscape()) {
            if (isTv && Prefs.themeMode != "light") {
                scrim.setBackgroundResource(R.drawable.cinema_details_scrim)
                info.setTextColor(ContextCompat.getColor(this, R.color.cinema_amber))
            }
            findViewById<View>(R.id.details_mark).layoutParams = FrameLayout.LayoutParams(dp(144), dp(144)).apply {
                gravity = android.view.Gravity.CENTER_VERTICAL or android.view.Gravity.END
                marginEnd = (dm.widthPixels * 0.19f).toInt()
            }
        }
        if (!isTv) {
            findViewById<View>(R.id.details_editorial_header).apply {
                setBackgroundResource(R.drawable.hero_editorial_surface)
                setPadding(dp(16), dp(12), dp(16), dp(16))
            }
            info.setTextColor(ContextCompat.getColor(this, R.color.hf_brand_amber))
            btnPlay.setBackgroundResource(R.drawable.hero_primary)
            btnPlay.setTextColor(0xFF201016.toInt())
        }
        if (isLandscape()) {
            val tw = (dm.widthPixels * 0.56f).toInt()
            box.layoutParams = (box.layoutParams as FrameLayout.LayoutParams).apply {
                width = tw; height = tw * 9 / 16; gravity = android.view.Gravity.TOP or android.view.Gravity.END
            }
            findViewById<View>(R.id.trailer_fade).setBackgroundResource(R.drawable.trailer_fade)
            val endPad = if (withTrailer) (dm.widthPixels * 0.58f).toInt() else (dm.widthPixels * 0.40f).toInt()
            content.setPadding(dp(48), dp(if (isTv) 40 else 64), endPad, dp(32))
            btnPlay.layoutParams = (btnPlay.layoutParams as LinearLayout.LayoutParams).apply { width = ViewGroup.LayoutParams.WRAP_CONTENT }
        } else {
            val vh = dm.widthPixels * 9 / 16
            // com trailer, a imagem de fundo ocupa exatamente a janela do trailer (16:9): nada espreita por baixo dele
            val h = if (withTrailer) vh else (dm.widthPixels * 0.66f).toInt()
            bg.layoutParams = (bg.layoutParams as FrameLayout.LayoutParams).apply { height = h }
            stage.layoutParams = (stage.layoutParams as FrameLayout.LayoutParams).apply { height = h }
            scrim.layoutParams = (scrim.layoutParams as FrameLayout.LayoutParams).apply { height = h }
            scrim.setBackgroundResource(R.drawable.scrim_bottom)
            box.layoutParams = (box.layoutParams as FrameLayout.LayoutParams).apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT; height = vh; gravity = android.view.Gravity.TOP
            }
            findViewById<View>(R.id.trailer_fade).setBackgroundResource(R.drawable.trailer_fade_bottom)
            content.setPadding(dp(20), if (withTrailer) vh + dp(10) else h - dp(66), dp(20), dp(32))
        }
    }

    /** Entrada suave: o fundo surge e o texto sobe em cascata. */
    private fun animateEntry() {
        for ((i, id) in listOf(R.id.logo, R.id.title, R.id.info, R.id.btn_play, R.id.description).withIndex()) {
            val v = findViewById<View>(id) ?: continue
            v.alpha = 0f
            v.translationY = dp(8).toFloat()
            v.animate().alpha(1f).translationY(0f).setStartDelay(30L * i).setDuration(220).start()
        }
    }

    private var activeArtwork: String? = null

    private fun showBackground(url: String) {
        val bg = findViewById<ImageView>(R.id.bg_image)
        val poster = meta.poster.ifBlank { full?.optString("poster").orEmpty() }.takeIf { it.isNotBlank() }
        val art = url.takeIf { it.isNotBlank() } ?: poster
            ?: if (meta.id.startsWith("tt")) "https://images.metahub.space/background/medium/${meta.id}/img" else null
        if (activeArtwork == art && art != null) return
        activeArtwork = art
        if (isLandscape()) {
            // Keep a portrait cover complete and clear of the synopsis.
            val cover = art != null && art == poster
            bg.layoutParams = (bg.layoutParams as FrameLayout.LayoutParams).apply {
                width = if (cover) (resources.displayMetrics.widthPixels * 0.40f).toInt()
                        else ViewGroup.LayoutParams.MATCH_PARENT
                gravity = android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL
            }
            bg.scaleType = if (cover) ImageView.ScaleType.FIT_CENTER else ImageView.ScaleType.CENTER_CROP
        }
        val duration = if (allowsEditorialMotion()) 220 else 0
        val previous = bg.drawable
        bg.load(art) {
            placeholder(previous)
            error(previous)
            crossfade(duration)
            listener(onSuccess = { _, _ ->
                findViewById<View>(R.id.details_mark).visibility = View.INVISIBLE
            }, onError = { _, _ ->
                if (poster != null && poster != art && activeArtwork == art) {
                    bg.post { if (!isDestroyed && activeArtwork == art) showBackground(poster) }
                }
            })
        }
    }

    /** Jump links, not simulated tabs: only expose sections with loaded content. */
    private fun setupSectionLinks() {
        val links = listOf(
            R.id.details_jump_overview to R.id.details_editorial_header,
            R.id.details_jump_synopsis to R.id.synopsis_heading,
            R.id.details_jump_episodes to R.id.episodes_label,
            R.id.details_jump_related to R.id.similar_label
        )
        for ((linkId, targetId) in links) {
            val target = findViewById<View>(targetId)
            val link = findViewById<View>(linkId)
            if (targetId != R.id.details_editorial_header) androidx.core.view.ViewCompat.setAccessibilityHeading(target, true)
            if (!allowsEditorialMotion()) link.stateListAnimator = null
            link.setOnClickListener {
                val scroll = findViewById<androidx.core.widget.NestedScrollView>(R.id.scroll)
                if (target.visibility != View.VISIBLE) return@setOnClickListener
                val bounds = android.graphics.Rect(0, 0, target.width, target.height)
                scroll.offsetDescendantRectToMyCoords(target, bounds)
                val y = (bounds.top - dp(12)).coerceAtLeast(0)
                if (allowsEditorialMotion()) scroll.smoothScrollTo(0, y) else scroll.scrollTo(0, y)
            }
        }
        refreshSectionLinks()
    }

    private fun refreshSectionLinks() {
        val nav = findViewById<View>(R.id.details_sections)
        if (isTv) {
            nav.visibility = View.GONE
            return
        }
        val optional = listOf(
            R.id.details_jump_synopsis to R.id.synopsis_heading,
            R.id.details_jump_episodes to R.id.episodes_label,
            R.id.details_jump_related to R.id.similar_label
        )
        var anyVisible = false
        for ((link, section) in optional) {
            val visible = findViewById<View>(section).visibility == View.VISIBLE
            findViewById<View>(link).visibility = if (visible) View.VISIBLE else View.GONE
            anyVisible = anyVisible || visible
        }
        nav.visibility = if (anyVisible) View.VISIBLE else View.GONE
    }

    private fun showSynopsis(text: String) {
        desc.text = text
        val visibility = if (text.isBlank()) View.GONE else View.VISIBLE
        desc.visibility = visibility
        findViewById<View>(R.id.synopsis_heading).visibility = visibility
        refreshSectionLinks()
        updateSynopsisState()
    }

    private fun updateSynopsisState() {
        androidx.core.view.ViewCompat.setStateDescription(
            desc, getString(if (desc.maxLines == 3) R.string.details_synopsis_collapsed else R.string.details_synopsis_expanded),
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("episode.season", if (currentSeason >= 0) currentSeason else restoredSeason ?: -1)
        outState.putInt("episode.page", episodePage)
        outState.putString("episode.filter", episodeFilter.name)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        if (::meta.isInitialized && profileAtOpen != Prefs.profileId) {
            finish()
            return
        }
        if (::btnPlay.isInitialized) {
            updatePlayButton()
            if (currentSeason >= 0) showSeason(currentSeason)
            schedulePreview()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (sourcesPanel.visibility == View.VISIBLE) { hideSources(); return }
        @Suppress("DEPRECATION")
        super.onBackPressed()
    }

    private fun loadMeta() {
        lifecycleScope.launch {
            val f = try { Addons.meta(meta.type, meta.id) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { null }
            ensureActive()
            if (isFinishing || profileAtOpen != Prefs.profileId) return@launch
            full = f
            if (f != null) {
                titleView.text = f.optString("name").ifEmpty { meta.name }
                val parts = ArrayList<String>()
                f.optString("releaseInfo").takeIf { it.isNotEmpty() }?.let { parts.add(it) }
                f.optString("runtime").takeIf { it.isNotEmpty() }?.let { parts.add(it) }
                f.optString("imdbRating").takeIf { it.isNotEmpty() }?.let { parts.add("★ $it") }
                val g = f.optJSONArray("genres")
                val genres = if (g != null) (0 until g.length()).map { g.optString(it) } else emptyList()
                if (genres.isNotEmpty()) parts.add(genres.take(3).joinToString(", "))
                if (parts.isNotEmpty()) info.text = parts.joinToString("   ·   ")
                f.optString("description").takeIf { it.isNotEmpty() }?.let(::showSynopsis)
                // sinopse (e título) em português, quando existir
                if (Prefs.str("ptMeta", "1") == "1" && com.hortencioflix.tv.data.Translate.available()) {
                    val pt = withContext(Dispatchers.IO) { com.hortencioflix.tv.data.Translate.pt(meta.type, meta.id) }
                    if (pt != null && !isFinishing) {
                        if (pt.desc.isNotEmpty()) showSynopsis(pt.desc)
                        if (pt.name.isNotEmpty()) titleView.text = pt.name
                    }
                }
                showBackground(f.optString("background").ifEmpty { meta.background })
                showLogo(f.optString("logo"))
                showCast(f)
                trailerId = findTrailer(f)
                findViewById<View>(R.id.btn_trailer).visibility = if (trailerId.isNotEmpty()) View.VISIBLE else View.GONE
                schedulePreview()
                episodes = EpisodePresentation.ordered(Addons.episodes(f))
                loadSimilar(genres)
            } else {
                showLogo("")
            }
            if (episodes.isNotEmpty()) {
                seasons = episodes.map { it.season }.distinct()
                findViewById<View>(R.id.episodes_label).visibility = View.VISIBLE
                seasonsView.visibility = if (seasons.size > 1) View.VISIBLE else View.GONE
                episodesView.visibility = View.VISIBLE
                refreshSectionLinks()
                val cur = episodes.firstOrNull { it.id == currentVideo() }
                val restored = restoredSeason?.takeIf { it in seasons }
                restoredSeason = null
                val initial = restored ?: cur?.season ?: seasons.first()
                currentSeason = initial
                showSeason(initial, revealCurrent = restored == null)
            }
            updatePlayButton()
            // Começa já a procurar as fontes do que vais ver, para o «Ver» arrancar sem espera.
            Addons.prefetch(meta.type, currentVideo())
            if (intent.getBooleanExtra("play", false) && !autoPlayed) {
                autoPlayed = true
                quickPlay()
            }
        }
    }

    private fun showLogo(url: String) {
        val logo = findViewById<ImageView>(R.id.logo)
        val u = url.ifEmpty { if (meta.id.startsWith("tt")) "https://images.metahub.space/logo/medium/${meta.id}/img" else "" }
        if (u.isEmpty()) return
        logo.load(u) {
            listener(
                onSuccess = { _, _ ->
                    logo.contentDescription = titleView.text
                    logo.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                    logo.visibility = View.VISIBLE
                    titleView.visibility = View.GONE
                },
                onError = { _, _ -> logo.visibility = View.GONE; titleView.visibility = View.VISIBLE }
            )
        }
    }

    private fun showCast(f: JSONObject) {
        val lines = ArrayList<String>()
        fun names(key: String): List<String> {
            val a = f.optJSONArray(key) ?: return emptyList()
            return (0 until a.length()).map { a.optString(it) }.filter { it.isNotEmpty() }
        }
        val cast = names("cast")
        val dir = names("director")
        if (cast.isNotEmpty()) lines.add("Elenco: " + cast.take(6).joinToString(", "))
        if (dir.isNotEmpty()) lines.add("Realização: " + dir.take(3).joinToString(", "))
        val tv = findViewById<TextView>(R.id.cast)
        tv.text = lines.joinToString("\n")
        tv.visibility = if (lines.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun findTrailer(f: JSONObject): String {
        f.optJSONArray("trailerStreams")?.let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.optString("ytId")?.takeIf { it.isNotEmpty() }?.let { return it } }
        f.optJSONArray("trailers")?.let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.optString("source")?.takeIf { it.isNotEmpty() }?.let { return it } }
        return ""
    }

    private fun openTrailer() {
        if (trailerId.isEmpty()) return
        stopPreview()
        try {
            Trailer.open(this, trailerId)
        } catch (e: Exception) {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$trailerId"))) }
            catch (e2: Exception) { toast("Não há nenhuma app para abrir o trailer.") }
        }
    }

    // ---------- Pré-visualização do trailer (fundo vivo, sem som) ----------

    private var previewOn = false
    private val previewStart = Runnable { startPreview() }

    private fun schedulePreview() {
        if (!allowsEditorialMotion() || trailerId.isEmpty() || !Trailer.autoEnabled()) return
        val v = findViewById<View>(R.id.trailer_box)
        v.removeCallbacks(previewStart)
        // espera um pouco: só quem fica na página vê o trailer (e não gasta dados a quem passa rápido)
        v.postDelayed(previewStart, 2500)
    }

    private fun startPreview() {
        if (!allowsEditorialMotion() || isFinishing || previewOn || trailerId.isEmpty()) return
        try {
            val w = findViewById<android.webkit.WebView>(R.id.trailer_view)
                ?: findViewById<android.view.ViewStub>(R.id.trailer_stub)?.inflate() as? android.webkit.WebView
                ?: return
            previewOn = true
            Trailer.setup(w)
            w.webViewClient = object : android.webkit.WebViewClient() {
                override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                    // o YouTube demora a mostrar imagem: aparece suavemente só depois, sem ecrã preto
                    if (previewOn) w.postDelayed({
                        if (previewOn) findViewById<View>(R.id.trailer_box).animate().alpha(1f).setDuration(1200).start()
                    }, 2200)
                }
            }
            val box = findViewById<View>(R.id.trailer_box)
            box.alpha = 0f
            box.visibility = View.VISIBLE
            Trailer.load(w, trailerId, preview = true)
        } catch (e: Throwable) {
            previewOn = false   // sem WebView no aparelho: fica a imagem de fundo
        }
    }

    private fun stopPreview() {
        val box = findViewById<View>(R.id.trailer_box) ?: return
        box.removeCallbacks(previewStart)
        val w = findViewById<android.webkit.WebView>(R.id.trailer_view) ?: return
        if (!previewOn) return
        previewOn = false
        box.animate().cancel()
        box.alpha = 0f
        box.visibility = View.GONE
        try { w.loadUrl("about:blank") } catch (e: Throwable) {}
    }

    override fun onPause() {
        stopPreview()
        super.onPause()
    }

    override fun onDestroy() {
        findViewById<android.webkit.WebView>(R.id.trailer_view)?.let { preview ->
            (preview.parent as? android.view.ViewGroup)?.removeView(preview)
            preview.destroy()
        }
        super.onDestroy()
    }

    private fun sendToTv() {
        val v = currentVideo()
        toast("A enviar para a TV…")
        lifecycleScope.launch {
            val ok = com.hortencioflix.tv.data.RokuRemote.sendTitle(meta.id.substringBefore(':').ifEmpty { meta.id }, meta.type, v)
            toast(if (ok) "📺 A abrir na TV — a Roku escolhe a melhor fonte." else "A Roku não respondeu. Confirma que está ligada e na mesma rede (Definições › Roku › endereço).")
        }
    }

    private fun share() {
        val link = if (meta.id.startsWith("tt")) "https://www.imdb.com/title/${meta.id.substringBefore(':')}/" else ""
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${titleView.text}  $link".trim())
        try { startActivity(Intent.createChooser(i, "Partilhar")) } catch (e: Exception) {}
    }

    private fun loadSimilar(genres: List<String>) {
        lifecycleScope.launch {
            val list = try { Addons.similar(meta.type, meta.id, genres) } catch (e: Exception) { emptyList() }
            if (list.isEmpty()) return@launch
            val rv = findViewById<RecyclerView>(R.id.similar)
            rv.layoutManager = LinearLayoutManager(this@DetailsActivity, LinearLayoutManager.HORIZONTAL, false)
            rv.adapter = PosterAdapter(list) { open(this@DetailsActivity, it) }
            rv.visibility = View.VISIBLE
            findViewById<View>(R.id.similar_label).visibility = View.VISIBLE
            refreshSectionLinks()
        }
    }

    private fun episodeMenu(ep: Episode) {
        val watched = Prefs.isWatched(ep.id)
        val season = episodes.filter { it.season == ep.season }
        val before = episodes.filter { it.season == ep.season && it.episode <= ep.episode }
        val opts = listOf(
            if (watched) "Marcar como não visto" else "✓  Marcar como visto",
            "✓  Marcar até este episódio como visto",
            "✓  Marcar temporada ${ep.season} como vista",
            "Marcar temporada ${ep.season} como não vista"
        )
        choiceDialog("${ep.label} · ${ep.name}", opts) { w ->
            when (w) {
                0 -> Prefs.setWatched(listOf(ep.id), !watched)
                1 -> Prefs.setWatched(before.map { it.id }, true)
                2 -> Prefs.setWatched(season.map { it.id }, true)
                3 -> Prefs.setWatched(season.map { it.id }, false)
            }
            videoId = ""
            showSeason(ep.season)
            updatePlayButton()
        }
    }

    private fun episodeFilterLabel(filter: EpisodePresentation.Filter): String = getString(when (filter) {
        EpisodePresentation.Filter.ALL -> R.string.details_episode_all
        EpisodePresentation.Filter.UNWATCHED -> R.string.details_episode_unwatched
        EpisodePresentation.Filter.IN_PROGRESS -> R.string.details_episode_in_progress
        EpisodePresentation.Filter.WATCHED -> R.string.details_episode_watched
    })

    private fun showSeason(s: Int, revealCurrent: Boolean = false) {
        if (s !in seasons || profileAtOpen != Prefs.profileId) return
        val changed = currentSeason != s
        if (changed) episodePage = 0
        currentSeason = s
        val current = currentVideo()
        val progress = HashMap<String, Pair<Long, Long>>()
        val saved = Prefs.progressList()
        for (i in 0 until saved.length()) {
            val row = saved.optJSONObject(i) ?: continue
            if (row.optString("m") != meta.id) continue
            progress.putIfAbsent(row.optString("v"), row.optLong("t") to row.optLong("d"))
        }
        val account = Stremio.libraryItem(meta.id)?.optJSONObject("state")
        val accountVideo = account?.optString("video_id").orEmpty()
        val accountPosition = (account?.optLong("timeOffset") ?: 0L) / 1000
        val rows = episodes.asSequence().filter { it.season == s }.map { ep ->
            val local = progress[ep.id]
            EpisodePresentation.Row(ep, ep.id == current, Prefs.isWatched(ep.id),
                (local?.first ?: if (ep.id == accountVideo) accountPosition else 0L).coerceAtLeast(0),
                local?.second ?: 0L)
        }.toList()
        if (revealCurrent) episodePage = EpisodePresentation.pageFor(rows, episodeFilter, current)
        val page = EpisodePresentation.page(rows, episodeFilter, episodePage)
        episodePage = page.index
        visibleEpisodeIds = page.rows.mapTo(HashSet()) { it.episode.id }
        episodeAdapter.submitList(page.rows)
        findViewById<View>(R.id.episode_tools).visibility = View.VISIBLE
        findViewById<TextView>(R.id.episode_summary).text = getString(R.string.details_episode_summary,
            rows.count { it.watched }, rows.size)
        findViewById<TextView>(R.id.episode_filter).text = episodeFilterLabel(episodeFilter)
        findViewById<TextView>(R.id.episode_page_label).text = getString(R.string.details_episode_page,
            page.index + 1, page.pages, page.count)
        findViewById<View>(R.id.episode_previous_page).apply {
            isEnabled = page.index > 0
            alpha = if (isEnabled) 1f else .45f
        }
        findViewById<View>(R.id.episode_next_page).apply {
            isEnabled = page.index + 1 < page.pages
            alpha = if (isEnabled) 1f else .45f
        }
        findViewById<View>(R.id.episode_pagination).visibility = if (page.pages > 1) View.VISIBLE else View.GONE
        findViewById<View>(R.id.episode_empty).visibility = if (page.rows.isEmpty()) View.VISIBLE else View.GONE
        if (changed || seasonAdapter.itemCount == 0) {
            val counts = episodes.groupingBy { it.season }.eachCount()
            seasonAdapter.update(seasons.map {
                val title = if (it == 0) "Extras" else "Temporada $it"
                Row((if (it == s) "● " else "") + title + " · " + (counts[it] ?: 0), tag = it)
            })
        }
    }

    /** Vídeo a reproduzir: o episódio em curso (progresso) ou o primeiro. */
    private fun currentVideo(): String {
        if (videoId.isNotEmpty()) return videoId
        if (meta.type != "series" || episodes.isEmpty()) {
            if (meta.videoId.isNotEmpty()) return meta.videoId
            return meta.id
        }
        if (meta.videoId.isNotEmpty() && episodes.any { it.id == meta.videoId }) return meta.videoId
        val arr = Prefs.progressList()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("m") == meta.id) {
                val v = o.optString("v")
                if (episodes.any { it.id == v }) return v
            }
        }
        val st = Stremio.libraryItem(meta.id)?.optJSONObject("state")
        val v = st?.optString("video_id") ?: ""
        val ordered = episodes.filter { it.season > 0 }.ifEmpty { episodes }
        // Depois do último episódio visto, o seguinte por ver.
        val lastWatched = ordered.indexOfLast { Prefs.isWatched(it.id) }
        if (lastWatched >= 0) ordered.drop(lastWatched + 1).firstOrNull { !Prefs.isWatched(it.id) }?.let { return it.id }
        if (v.isNotEmpty() && episodes.any { it.id == v }) return v
        return ordered.first().id
    }

    private fun availabilityFor(video: String): TitleAvailability =
        TitleAvailability.forVideo(video, streamsFor, checkingSourcesFor, streamLookup)

    private fun updatePlayButton() {
        if (!::meta.isInitialized) return
        val video = currentVideo()
        val availability = availabilityFor(video)
        val resume = if (availability == TitleAvailability.READY) Prefs.resumeFor(video, meta.id) else 0L
        val ep = episodes.firstOrNull { it.id == video }
        val label = StringBuilder(getString(when (availability) {
            TitleAvailability.UNVERIFIED -> R.string.availability_search_sources
            TitleAvailability.CHECKING -> R.string.availability_searching_sources
            TitleAvailability.READY -> if (resume > 0) R.string.availability_resume else R.string.availability_play
            TitleAvailability.OPTIONS -> R.string.availability_view_sources
            TitleAvailability.NO_SOURCES -> R.string.availability_retry_sources
            TitleAvailability.LOOKUP_FAILED -> R.string.availability_retry_lookup
        }))
        if (ep != null) label.append("  ").append(ep.label)
        if (resume > 0) label.append("  ·  ").append(formatTime(resume))
        btnPlay.text = label.toString()
    }

    private fun updateLibButton() {
        btnLib.text = if (Stremio.inLibrary(meta.id)) "✓  Na biblioteca" else "+  Biblioteca"
    }

    private fun toggleLibrary() {
        val add = !Stremio.inLibrary(meta.id)
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) { Stremio.setInLibrary(meta, add) }
            updateLibButton()
            toast(if (!ok) "Não foi possível atualizar a conta Stremio." else if (add) "Adicionado à biblioteca" else "Removido da biblioteca")
        }
    }

    /** Também recebe a intenção explícita de autoplay de «Continuar a ver». */
    private fun quickPlay() {
        if (isFinishing || profileAtOpen != Prefs.profileId) return
        val v = currentVideo()
        if (streamsFor == v && streams.isNotEmpty() && SourcePicker.hasReady(streams)) {
            // com filtros escolhidos no painel, o «Ver» começa pela primeira fonte pronta que os cumpre
            val first = if (filters.isEmpty()) null else streams.indices.firstOrNull { streams[it].cached && passes(it) }
            play(first ?: 0, auto = true); return
        }
        val m = meta.copy(
            name = titleView.text.toString(),
            poster = meta.poster.ifEmpty { full?.optString("poster") ?: "" },
            background = full?.optString("background") ?: meta.background
        )
        Session.prepare(m, v, if (streamsFor == v) subs else emptyList(), episodes, Prefs.resumeFor(v, meta.id))
        Session.autoPick = true
        PlayerActivity.start(this)
    }

    private fun hideSources() {
        sourcesPanel.animate().cancel()
        sourcesPanel.visibility = View.GONE
        sourcesRecovery.visibility = View.GONE
        sourcesPanel.alpha = 1f
        sourcesPanel.translationY = 0f
        findViewById<View>(R.id.scroll).importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        findViewById<View>(R.id.details_back).importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        loadJob?.cancel()
        checkingSourcesFor = null
        updatePlayButton()
        val origin = returnEpisodeId
        returnEpisodeId = null
        if (origin != null) {
            val position = episodeAdapter.currentList.indexOfFirst { it.episode.id == origin }
            val row = episodesView.findViewHolderForAdapterPosition(position)?.itemView
            if (row?.requestFocus() == true) return
        }
        btnPlay.requestFocus()
    }

    private fun loadStreams(vid: String, fromEpisode: Boolean = false) {
        if (profileAtOpen != Prefs.profileId || isFinishing) return
        if (sourcesPanel.visibility != View.VISIBLE) returnEpisodeId = vid.takeIf { fromEpisode }
        val availability = availabilityFor(vid)
        if (availability == TitleAvailability.CHECKING) return
        loadJob?.cancel()
        videoId = vid
        checkingSourcesFor = vid
        updatePlayButton()
        val ep = episodes.firstOrNull { it.id == vid }
        val label = titleView.text.toString() + (if (ep != null) "  ·  ${ep.label}" else "")
        streamsTitle.text = label
        showPanel()
        streamsLoading.visibility = View.VISIBLE
        sourcesRecovery.visibility = View.GONE
        sourceAdapter.update(emptyList())
        filterAdapter.update(emptyList())
        filters.clear()
        notice = ""
        val type = meta.type
        val fresh = availability == TitleAvailability.NO_SOURCES || (streamsFor == vid && streamLookup.incomplete)
        loadJob = lifecycleScope.launch {
            val subsJob = async {
                try {
                    Addons.subtitles(type, vid)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emptyList()
                }
            }
            val lookup = try {
                Addons.streamLookup(type, vid, fresh = fresh)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Addons.StreamLookup(emptyList(), incomplete = true)
            }
            subs = subsJob.await()
            ensureActive()
            if (profileAtOpen != Prefs.profileId || isFinishing) return@launch
            val list = lookup.streams
            streamLookup = lookup
            infos = list.map { SourceParser.parse(it) }
            streamsFor = vid
            checkingSourcesFor = null
            updatePlayButton()
            applyPinned()
            streamsLoading.visibility = View.GONE
            val status = when {
                lookup.incomplete -> R.string.availability_incomplete_sources
                list.isEmpty() -> R.string.availability_no_sources
                !SourcePicker.hasReady(list) -> R.string.availability_pending_sources
                else -> null
            }
            if (status != null) streamsTitle.text = "${getString(status)}\n$label"
            if (list.isEmpty()) {
                sourcesRecoveryMessage.setText(
                    if (lookup.incomplete) R.string.availability_recovery_incomplete else R.string.availability_recovery_empty
                )
                sourcesRetry.setText(if (lookup.incomplete) R.string.availability_retry_lookup else R.string.availability_retry_sources)
                sourcesRetry.setOnClickListener { loadStreams(vid) }
                sourcesRecovery.visibility = View.VISIBLE
                if (MobileNav.isTv(this@DetailsActivity)) sourcesRetry.requestFocus()
                if (!lookup.incomplete && Addons.list().isEmpty())
                    toast("Sem fontes: liga a conta Stremio ou instala um add-on de fontes nas Definições.")
                return@launch
            }
            renderSources()
            if (allowsEditorialMotion()) streamsView.animateIn()
            streamsView.post { streamsView.getChildAt(0)?.requestFocus() }
        }
    }

    // ---------------- Filtros das fontes ----------------
    // Lógica (igual no «Ver» e no leitor, ver SourceFilters): OU dentro do grupo, E entre grupos.

    private val FG = com.hortencioflix.tv.data.SourceFilters

    private fun passes(i: Int, except: String? = null): Boolean = FG.passes(streams[i], filters, except)

    /** Começa com os filtros fixados; se este título não tiver nenhuma fonte assim, mostra todas e avisa. */
    private fun applyPinned() {
        filters.clear()
        val pin = FG.pinned()
        if (pin.isEmpty()) return
        pin.forEach { (g, vs) -> filters[g] = vs.toMutableSet() }
        if (streams.indices.none { passes(it) }) {
            notice = "Sem fontes «${FG.describe(pin)}» neste título — a mostrar todas."
            filters.clear()
        }
    }

    private fun onFilterChip(tag: String) {
        notice = ""
        when {
            tag == "all" -> { filters.clear(); sortMode = "" }
            tag == "pin" -> {
                val cur = FG.encode(filters)
                if (cur.isEmpty() || cur == Prefs.str("pinFilters")) {
                    FG.setPinned(emptyMap()); toast("Filtros soltos — cada título volta a mostrar todas as fontes.")
                } else {
                    FG.setPinned(filters); toast("Filtros fixados para todos os títulos: ${FG.describe(filters)}. O «Ver» também os segue.")
                }
            }
            tag.startsWith("sort:") -> { val v = tag.substringAfter(':'); sortMode = if (sortMode == v) "" else v }
            else -> {
                val g = tag.substringBefore(':'); val v = tag.substringAfter(':')
                val set = filters.getOrPut(g) { LinkedHashSet() }
                if (!set.add(v)) set.remove(v)        // tocar de novo tira esse valor
                // «Qualquer HDR» e os tipos de HDR não fazem sentido juntos: o último escolhido ganha
                if (g == "img" && v == "anyhdr" && "anyhdr" in set) set.retainAll(setOf("anyhdr", "dv"))
                if (g == "img" && v != "anyhdr" && v != "dv") set.remove("anyhdr")
                if (set.isEmpty()) filters.remove(g)
            }
        }
        renderSources()
    }

    private fun renderSources() {
        val order = listOf("4K", "1440p", "1080p", "720p", "SD", "?")
        val VR = com.hortencioflix.tv.data.VideoRange
        val caps = com.hortencioflix.tv.data.DeviceCaps
        val chips = ArrayList<Row>()
        /**
         * Um chip só aparece se mudar alguma coisa: tem de haver fontes com esse valor (contando já com os
         * outros filtros) e não podem ser todas — um «4K (12)» quando as 12 são 4K só ocupava espaço.
         */
        fun chip(group: String, v: String, label: String, warn: Boolean = false) {
            val active = filters[group]?.contains(v) == true
            val base = streams.indices.count { passes(it, group) }
            val n = streams.indices.count { passes(it, group) && FG.facet(streams[it], group, v) }
            if (!active && (n == 0 || (n == base && filters[group].isNullOrEmpty()))) return
            chips.add(Row((if (active) "● " else "") + label + (if (warn) " ⚠" else "") + " ($n)", tag = "$group:$v"))
        }
        chips.add(Row((if (filters.isEmpty()) "● " else "") + "Todas (${streams.size})", tag = "all"))
        for (q in order) chip("q", q, FG.valueLabel("q", q))
        // Imagem: avisa (⚠) quando o ecrã não mostra bem esse tipo
        val noHdr = caps.known && !caps.hdr && !caps.dv
        chip("img", "anyhdr", "Qualquer HDR", warn = noHdr)
        chip("img", "dv", "Dolby Vision", warn = caps.known && !caps.dv)
        chip("img", "hdr10p", "HDR10+", warn = noHdr)
        chip("img", "hdr10", "HDR10", warn = noHdr)
        chip("img", "hlg", "HLG", warn = noHdr)
        chip("img", "sdr", "SDR")
        chip("src", "remux", "Remux")
        chip("src", "bluray", "Blu-ray")
        chip("src", "web", "WEB")
        chip("nocam", "1", "🚫 Sem CAM/TS")
        chip("lang", "br", FG.valueLabel("lang", "br"))
        chip("lang", "pt", FG.valueLabel("lang", "pt"))
        chip("aud", "atmos", "Atmos")
        chip("aud", "lossless", "Som sem perdas")
        chip("aud", "51", "Som 5.1+")
        chip("cached", "1", "⚡ Em cache")
        chip("compat", "1", "✅ Compatíveis")
        if (streams.count { FG.sizeGb(it) > 0 } > 1) {
            chips.add(Row((if (sortMode == "big") "● " else "") + "↓ Maior primeiro", tag = "sort:big"))
            chips.add(Row((if (sortMode == "small") "● " else "") + "↑ Mais leve primeiro", tag = "sort:small"))
        }
        if (filters.isNotEmpty() || Prefs.str("pinFilters").isNotEmpty()) {
            val pinnedNow = FG.encode(filters).let { it.isNotEmpty() && it == Prefs.str("pinFilters") }
            chips.add(Row(if (pinnedNow) "📌 Fixados (tocar para soltar)" else if (filters.isEmpty()) "📌 Soltar filtros fixos" else "📌 Fixar para todos os títulos", tag = "pin"))
        }
        filterAdapter.update(chips)

        val entries = ArrayList<Any>()
        if (notice.isNotEmpty()) entries.add(notice)
        var lastQ = ""
        val sizeOf = { i: Int -> FG.sizeGb(streams[i]) }
        val idx = streams.indices.filter { passes(it) }.let { l ->
            when (sortMode) {
                "big" -> l.sortedWith(compareBy<Int>({ order.indexOf(infos[it].quality) }, { -sizeOf(it) }))
                "small" -> l.sortedWith(compareBy<Int>({ order.indexOf(infos[it].quality) }, { sizeOf(it).let { s -> if (s <= 0) Double.MAX_VALUE else s } }))
                else -> l.sortedBy { order.indexOf(infos[it].quality) }
            }
        }
        if (idx.isEmpty() && filters.isNotEmpty()) entries.add(emptyHint())
        for (i in idx) {
            val q = infos[i].quality
            if (q != lastQ) { entries.add(if (q == "?") "Outras" else q); lastQ = q }
            entries.add(i)
        }
        sourceAdapter.update(entries)
    }

    /** Lista vazia: diz qual filtro tirar para voltar a haver fontes (o que deixa mais). */
    private fun emptyHint(): String {
        val best = filters.keys.map { g -> g to streams.indices.count { passes(it, g) } }.maxByOrNull { it.second }
        return if (best != null && best.second > 0)
            "Nenhuma fonte com estes filtros. Sem «${filters[best.first]!!.joinToString(" ou ") { FG.valueLabel(best.first, it) }}» ficam ${best.second}."
        else "Nenhuma fonte com estes filtros — toca em «Todas»."
    }

    private fun play(index: Int, auto: Boolean = false) {
        if (index !in streams.indices || isFinishing || profileAtOpen != Prefs.profileId) return
        val v = streamsFor
        val start = Prefs.resumeFor(v, meta.id)
        val m = meta.copy(
            name = titleView.text.toString(),
            poster = meta.poster.ifEmpty { full?.optString("poster") ?: "" },
            background = full?.optString("background") ?: meta.background
        )
        // A fonte escolhida primeiro; depois as que cumprem os filtros ativos (se falhar, troca por outra
        // do mesmo tipo — ex.: outra Dolby Vision) e só no fim as restantes.
        val others = streams.indices.filter { it != index }
        val (same, rest) = if (filters.isEmpty()) others to emptyList() else others.partition { passes(it) }
        val ordered = listOf(streams[index]) + (same + rest).map { streams[it] }
        Session.vod(m, v, ordered, 0, subs, episodes, start)
        Session.autoPick = auto
        PlayerActivity.start(this)
    }

    // ---------------- Adaptadores ----------------

    private fun prettyDate(iso: String): String = try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso.take(10))
        if (d == null) "" else SimpleDateFormat("d MMM yyyy", Locale("pt", "PT")).format(d)
    } catch (e: Exception) { "" }

    private inner class EpisodeAdapter(private val onClick: (Episode) -> Unit, private val onLong: (Episode) -> Unit) :
        ListAdapter<EpisodePresentation.Row, EpisodeAdapter.VH>(object : DiffUtil.ItemCallback<EpisodePresentation.Row>() {
            override fun areItemsTheSame(old: EpisodePresentation.Row, new: EpisodePresentation.Row) =
                old.episode.id == new.episode.id
            override fun areContentsTheSame(old: EpisodePresentation.Row, new: EpisodePresentation.Row) = old == new
        }) {

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val num: TextView = v.findViewById(R.id.ep_num)
            val thumb: ImageView = v.findViewById(R.id.ep_thumb)
            val prog: ProgressBar = v.findViewById(R.id.ep_progress)
            val title: TextView = v.findViewById(R.id.ep_title)
            val metaLine: TextView = v.findViewById(R.id.ep_meta)
            val overview: TextView = v.findViewById(R.id.ep_overview)
            var pendingPrefetch: Runnable? = null
            fun cancelPrefetch() {
                pendingPrefetch?.let { itemView.removeCallbacks(it) }
                pendingPrefetch = null
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_episode, parent, false))

        override fun onBindViewHolder(h: VH, position: Int) {
            val row = getItem(position)
            val ep = row.episode
            h.cancelPrefetch()
            val motion = h.itemView.context.allowsEditorialMotion()
            if (!motion) h.itemView.stateListAnimator = null
            h.num.text = "${ep.episode}"
            h.thumb.dispose()
            h.thumb.setImageDrawable(null)
            if (ep.thumbnail.isNotEmpty()) h.thumb.load(ep.thumbnail) { crossfade(if (motion) 180 else 0) }
            val name = ep.name.ifEmpty { "Episódio ${ep.episode}" }
            h.title.text = (if (row.current) "▶ " else "") + "${ep.episode}. $name"
            h.prog.visibility = if (row.progress > 0 && !row.watched) View.VISIBLE else View.GONE
            h.prog.progress = row.progress
            val res = row.position
            val parts = ArrayList<String>()
            if (row.watched) parts.add("✓ Visto")
            else if (row.inProgress) parts.add(getString(R.string.details_episode_in_progress))
            h.itemView.alpha = 1f
            h.itemView.isSelected = row.current
            prettyDate(ep.released).takeIf { it.isNotEmpty() }?.let { parts.add(it) }
            if (res > 0) parts.add("parou em ${formatTime(res)}")
            h.metaLine.text = parts.joinToString("  ·  ")
            h.metaLine.visibility = if (parts.isEmpty()) View.GONE else View.VISIBLE
            h.overview.text = ep.overview
            h.overview.visibility = if (ep.overview.isEmpty()) View.GONE else View.VISIBLE
            h.itemView.setOnClickListener {
                if (currentList.getOrNull(h.bindingAdapterPosition)?.episode?.id == ep.id &&
                    ep.id in visibleEpisodeIds && profileAtOpen == Prefs.profileId) onClick(ep)
            }
            h.itemView.setOnLongClickListener {
                if (currentList.getOrNull(h.bindingAdapterPosition)?.episode?.id == ep.id &&
                    ep.id in visibleEpisodeIds && profileAtOpen == Prefs.profileId) onLong(ep)
                true
            }
            h.itemView.setOnFocusChangeListener { v, has ->
                h.cancelPrefetch()
                if (has) {
                    val task = Runnable {
                        val bound = currentList.getOrNull(h.bindingAdapterPosition)?.episode
                        if (v.hasFocus() && v.isAttachedToWindow && bound?.id == ep.id &&
                            ep.id in visibleEpisodeIds && profileAtOpen == Prefs.profileId) Addons.prefetch(meta.type, ep.id)
                    }
                    h.pendingPrefetch = task
                    v.postDelayed(task, 700)
                }
            }
        }

        override fun onViewDetachedFromWindow(holder: VH) {
            holder.cancelPrefetch()
            super.onViewDetachedFromWindow(holder)
        }

        override fun onViewRecycled(holder: VH) {
            holder.cancelPrefetch()
            holder.thumb.dispose()
            holder.thumb.setImageDrawable(null)
            holder.itemView.setOnClickListener(null)
            holder.itemView.setOnLongClickListener(null)
            holder.itemView.setOnFocusChangeListener(null)
            super.onViewRecycled(holder)
        }
    }

    inner class SourceAdapter(private val onClick: (Int) -> Unit) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private var entries: List<Any> = emptyList()
        fun update(list: List<Any>) { entries = list; notifyDataSetChanged() }

        override fun getItemViewType(position: Int) = if (entries[position] is String) 0 else 1
        override fun getItemCount() = entries.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inf = LayoutInflater.from(parent.context)
            return if (viewType == 0) object : RecyclerView.ViewHolder(inf.inflate(R.layout.item_header, parent, false)) {}
            else object : RecyclerView.ViewHolder(inf.inflate(R.layout.item_source, parent, false)) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val e = entries[position]
            val v = holder.itemView
            if (e is String) { (v as TextView).text = e; return }
            val i = e as Int
            val s = streams[i]
            val inf = infos[i]
            val q = v.findViewById<TextView>(R.id.src_quality)
            q.text = inf.quality
            q.setTextColor(if (inf.quality == "4K") v.context.themeColor(R.attr.hfAccent) else v.context.themeColor(R.attr.hfText))
            val name = s.filename.ifEmpty { s.title.lineSequence().firstOrNull() ?: s.name }
            v.findViewById<TextView>(R.id.src_title).text = name
            val flags = ArrayList<String>()
            flags.add(if (s.cached) "⚡" else "⬇ download")
            if (s.risky) flags.add("⚠ pode falhar")
            com.hortencioflix.tv.data.VideoRange.screenWarning(com.hortencioflix.tv.data.VideoRange.text(s))?.let { flags.add("⚠ $it") }
            com.hortencioflix.tv.data.NetSpeed.warning(s, meta.type)?.let { flags.add("🐢 $it") }
            if (com.hortencioflix.tv.data.SourceStats.addonBad(s.addon)) flags.add("⚠ este add-on tem falhado")
            v.findViewById<TextView>(R.id.src_badges).text = (flags + inf.badges).joinToString("   ")
            v.findViewById<TextView>(R.id.src_addon).text = s.addon + "  ·  " + s.name.replace("\n", " ")
            v.setOnClickListener { onClick(i) }
        }
    }
}
