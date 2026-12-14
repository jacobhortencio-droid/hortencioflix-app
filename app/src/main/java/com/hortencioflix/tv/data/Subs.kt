package com.hortencioflix.tv.data

/** Procura legendas para conteúdos que não vêm de um add-on (listas IPTV, Xtream, TorBox): descobre o título no Cinemeta e pede as legendas. */
object SubFinder {
    data class Found(val imdb: String, val type: String, val title: String, val poster: String, val subs: List<SubtitleItem>)

    private const val CACHE_LIMIT = 128
    private const val CACHE_TTL = 10 * 60 * 1000L
    private data class Cached(val at: Long, val found: Found)
    private val cache = object : LinkedHashMap<String, Cached>(CACHE_LIMIT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Cached>?): Boolean = size > CACHE_LIMIT
    }

    /**
     * [raw] é o nome como aparece na lista (ex.: «Grimcutty (2022)» ou «Serie.S01E02.1080p»).
     * [forceType]/[season]/[episode] sobrepõem o que se deduz do nome.
     */
    suspend fun find(raw: String, forceType: String? = null, season: Int? = null, episode: Int? = null): Found? {
        val p = FileName.parse(raw)
        val title = (p?.title ?: raw).trim()
        if (title.length < 2) return null
        val s = season ?: p?.season
        val e = episode ?: p?.episode
        val type = forceType ?: if (s != null) "series" else "movie"
        if (type !in setOf("movie", "series")) return null
        val key = "$type|${Epg.norm(title)}|${p?.year ?: 0}|${s ?: 0}|${e ?: 0}|${Prefs.profileId}|${Prefs.subLang}|${Addons.streamConfigurationFingerprint(Addons.list(), null)}"
        val now = android.os.SystemClock.elapsedRealtime()
        synchronized(cache) { cache[key]?.takeIf { now - it.at < CACHE_TTL } }?.let { return it.found }
        if (type == "series" && (s == null || e == null || s < 0 || e < 1)) return null
        val found = Addons.metas(Http.getSmallMetadata("${Addons.CINEMETA}/catalog/$type/top/search=${Addons.enc(title)}.json"), 10)
        val norm = Epg.norm(title)
        // A title or year alone must not silently select an unrelated film.
        val matching = found.filter { f ->
            f.id.matches(Regex("tt[0-9]+")) && Epg.norm(f.name) == norm
        }
        val best = if (p?.year != null) {
            matching.singleOrNull { f -> f.info.startsWith(p.year.toString()) }
        } else {
            matching.singleOrNull()
        }
        best ?: return null
        val vid = if (type == "series" && s != null && e != null) "${best.id}:$s:$e" else best.id
        val subs = try {
            Addons.subtitles(type, vid)
        } catch (x: kotlinx.coroutines.CancellationException) {
            throw x
        } catch (_: Exception) {
            emptyList()
        }
        val out = Found(best.id, type, best.name, best.poster, subs)
        if (subs.isNotEmpty()) synchronized(cache) { cache[key] = Cached(now, out) }
        return out
    }
}
