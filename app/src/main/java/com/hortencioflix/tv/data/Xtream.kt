package com.hortencioflix.tv.data

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.io.IOException

/** Conta Xtream Codes: filmes (VOD) e séries além dos canais. Funções bloqueantes. */
class Xtream private constructor(private val server: HttpUrl, private val user: String, private val pass: String) {
    companion object {
        private val liveFile = Regex("(\\d+)\\.[A-Za-z0-9]+")
        private val mediaId = Regex("[0-9]{1,32}")
        private val mediaExtension = Regex("[A-Za-z0-9]{1,16}")

        /** Extrai servidor/utilizador/palavra-passe de um link get.php. */
        fun fromListUrl(url: String): Xtream? {
            val u = url.toHttpUrlOrNull() ?: return null
            if (!u.pathSegments.last().equals("get.php", ignoreCase = true)) return null
            val user = u.queryParameter("username") ?: return null
            val pass = u.queryParameter("password") ?: return null
            if (user.isBlank() || pass.isBlank()) return null
            val server = u.newBuilder().removePathSegment(u.pathSize - 1).query(null).fragment(null).build()
            return Xtream(server, user, pass)
        }

        internal fun fromLiveUrl(url: String): Pair<Xtream, String>? {
            val u = url.toHttpUrlOrNull() ?: return null
            val first = u.pathSize - 4
            if (first < 0 || u.pathSegments[first] != "live") return null
            val id = liveFile.matchEntire(u.pathSegments.last())?.groupValues?.get(1) ?: return null
            if (!mediaId.matches(id) || u.pathSegments[first + 1].isBlank() || u.pathSegments[first + 2].isBlank()) return null
            val base = u.newBuilder().query(null).fragment(null)
            for (index in u.pathSize - 1 downTo first) base.removePathSegment(index)
            return Xtream(base.build(), u.pathSegments[first + 1], u.pathSegments[first + 2]) to id
        }
    }

    /** Stable account namespace: password rotation does not invalidate history. */
    val accountId: String by lazy {
        val identity = server.toString() + "\u0000" + user
        MessageDigest.getInstance("SHA-256").digest(identity.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }
    }

    private fun scoped(id: String): String =
        id.substringBefore(':') + ":" + accountId + ":" + id.substringAfter(':')

    private fun accountEndpoint(path: String) = server.newBuilder().addPathSegment(path)
        .addQueryParameter("username", user).addQueryParameter("password", pass)

    internal fun xmltvUrl(): String = accountEndpoint("xmltv.php").build().toString()

    internal fun api(action: String? = null, parameter: String? = null, value: String? = null): String {
        val url = accountEndpoint("player_api.php")
        if (action != null) url.addQueryParameter("action", action)
        if (parameter != null && value != null) url.addQueryParameter(parameter, value)
        return url.build().toString()
    }

    data class Category(val id: String, val name: String)

    internal fun categories(movie: Boolean): List<Category> =
        XtreamCatalog.categories(api(if (movie) "get_vod_categories" else "get_series_categories"))

    internal fun catalogue(
        movie: Boolean,
        categoryId: String? = null,
        force: Boolean = false,
        knownCategories: List<Category>? = null,
        checkpoint: () -> Unit = {}
    ): XtreamCatalogueFallback.Result<MetaItem> {
        val action = if (movie) "get_vod_streams" else "get_series"
        val result = XtreamCatalogueFallback.resolve(
            categoryId = categoryId,
            categories = { (knownCategories ?: categories(movie)).map { it.id } },
            load = { category, limit ->
                XtreamCatalog.load(api(action, "category_id", category), movie, force, limit)
            },
            key = { if (movie) it.id.substringBeforeLast(':') else it.id },
            checkpoint = checkpoint
        )
        return result.copy(items = result.items.map { it.copy(id = scoped(it.id)) })
    }

    internal fun searchCategory(movie: Boolean, categoryId: String, query: String,
                                checkpoint: () -> Unit): XtreamSearchSession.Page {
        require(mediaId.matches(categoryId))
        val result = XtreamCatalog.search(api(if (movie) "get_vod_streams" else "get_series", "category_id", categoryId),
            movie, query, checkpoint)
        return result.copy(items = result.items.map { it.copy(id = scoped(it.id)) })
    }

    /** Episódios de uma série (ids «xte:<id>:<ext>»). */
    fun episodes(seriesId: String): List<Episode> {
        val parts = seriesId.removePrefix("xts:").split(':')
        val rawId = when {
            parts.size == 2 && parts[0] == accountId -> parts[1]
            parts.size == 1 -> parts[0]
            else -> return emptyList()
        }
        if (!mediaId.matches(rawId)) return emptyList()
        return parseEpisodes(XtreamCatalog.episodePayload(api("get_series_info", "series_id", rawId)))
    }

    internal fun parseEpisodes(payload: JSONObject): List<Episode> {
        val groups = payload.opt("episodes")
        val out = ArrayList<Episode>()
        val seen = HashSet<String>()
        fun append(entries: JSONArray, defaultSeason: Int) {
            for (i in 0 until entries.length()) {
                val e = entries.optJSONObject(i) ?: continue
                val id = e.optString("id")
                val ext = e.optString("container_extension").ifBlank { "mp4" }
                val season = e.optInt("season", defaultSeason)
                val number = e.optInt("episode_num", e.optInt("episode", 0))
                if (!mediaId.matches(id) || !mediaExtension.matches(ext) || season !in 0..9999 || number !in 1..99999) continue
                val scopedId = scoped("xte:$id:$ext")
                if (!seen.add(scopedId)) continue
                if (out.size >= 5_000) throw IOException("Xtream episode limit exceeded")
                val info = e.optJSONObject("info")
                out.add(Episode(scopedId, season, number,
                    e.optString("title").take(512), info?.optString("movie_image").orEmpty().take(4096),
                    info?.optString("plot").orEmpty().take(4096), info?.optString("releasedate").orEmpty().take(32)))
            }
        }
        when (groups) {
            is JSONArray -> append(groups, 1)
            is JSONObject -> for (season in groups.keys()) {
                val entries = groups.optJSONArray(season) ?: continue
                append(entries, season.toIntOrNull() ?: 1)
            }
            else -> throw IOException("Resposta de episódios não reconhecida")
        }
        return out.sortedWith(compareBy({ it.season }, { it.episode }))
    }

    fun streamFor(id: String): StreamItem? {
        val encoded = id.split(":")
        val parts = when {
            encoded.size == 4 && encoded[1] == accountId -> listOf(encoded[0], encoded[2], encoded[3])
            encoded.size == 3 -> encoded // legacy ID only within an already selected account
            else -> return null
        }
        if (!mediaId.matches(parts[1]) || !mediaExtension.matches(parts[2])) return null
        val kind = when (parts[0]) {
            "xtv" -> "movie"
            "xte" -> "series"
            else -> return null
        }
        val url = streamUrl(kind, parts[1], parts[2])
        return StreamItem("Xtream", "", "", url, "", emptyMap(), 0, true, false)
    }

    internal fun liveUrl(id: String, extension: String): String = streamUrl("live", id, extension)

    private fun streamUrl(kind: String, id: String, extension: String): String = server.newBuilder()
        .addPathSegment(kind).addPathSegment(user).addPathSegment(pass)
        .addPathSegment("$id.$extension").build().toString()
}
