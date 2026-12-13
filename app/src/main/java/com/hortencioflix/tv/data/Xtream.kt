package com.hortencioflix.tv.data

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject

/** Conta Xtream Codes: filmes (VOD) e séries além dos canais. Funções bloqueantes. */
class Xtream private constructor(private val server: HttpUrl, private val user: String, private val pass: String) {
    companion object {
        private val liveFile = Regex("(\\d+)\\.[A-Za-z0-9]+")

        /** Extrai servidor/utilizador/palavra-passe de um link get.php. */
        fun fromListUrl(url: String): Xtream? {
            val u = url.toHttpUrlOrNull() ?: return null
            if (!u.pathSegments.last().equals("get.php", ignoreCase = true)) return null
            val user = u.queryParameter("username") ?: return null
            val pass = u.queryParameter("password") ?: return null
            val server = u.newBuilder().removePathSegment(u.pathSize - 1).query(null).fragment(null).build()
            return Xtream(server, user, pass)
        }

        internal fun fromLiveUrl(url: String): Pair<Xtream, String>? {
            val u = url.toHttpUrlOrNull() ?: return null
            val first = u.pathSize - 4
            if (first < 0 || u.pathSegments[first] != "live") return null
            val id = liveFile.matchEntire(u.pathSegments.last())?.groupValues?.get(1) ?: return null
            val base = u.newBuilder().query(null).fragment(null)
            for (index in u.pathSize - 1 downTo first) base.removePathSegment(index)
            return Xtream(base.build(), u.pathSegments[first + 1], u.pathSegments[first + 2]) to id
        }
    }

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

    private fun categories(action: String): List<Category> {
        val arr = Http.getJsonArray(api(action), emptyMap()) ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map { Category(it.optString("category_id"), it.optString("category_name")) }
    }

    fun vodCategories() = categories("get_vod_categories")
    fun seriesCategories() = categories("get_series_categories")

    fun vod(categoryId: String?): List<MetaItem> {
        val arr = Http.getJsonArray(api("get_vod_streams", "category_id", categoryId), emptyMap()) ?: return emptyList()
        return (0 until arr.length()).asSequence().mapNotNull { arr.optJSONObject(it) }
            .filter { it.optString("stream_id").isNotBlank() && it.optString("name").isNotBlank() }
            .distinctBy { it.optString("stream_id") }.map { o ->
            val ext = o.optString("container_extension").ifEmpty { "mp4" }
            val rating = o.optString("rating").takeIf { it.isNotEmpty() && it != "0" }
            MetaItem("xtv:${o.optString("stream_id")}:$ext", "movie", o.optString("name"), o.optString("stream_icon"),
                info = if (rating != null) "IMDb $rating" else "")
        }.toList()
    }

    fun series(categoryId: String?): List<MetaItem> {
        val arr = Http.getJsonArray(api("get_series", "category_id", categoryId), emptyMap()) ?: return emptyList()
        return (0 until arr.length()).asSequence().mapNotNull { arr.optJSONObject(it) }
            .filter { it.optString("series_id").isNotBlank() && it.optString("name").isNotBlank() }
            .distinctBy { it.optString("series_id") }.map { o ->
            val rating = o.optString("rating").takeIf { it.isNotEmpty() && it != "0" }
            MetaItem("xts:${o.optString("series_id")}", "series", o.optString("name"), o.optString("cover"),
                background = o.optJSONArray("backdrop_path")?.optString(0) ?: "", description = o.optString("plot"),
                info = if (rating != null) "IMDb $rating" else "")
        }.toList()
    }

    /** Episódios de uma série (ids «xte:<id>:<ext>»). */
    fun episodes(seriesId: String): List<Episode> {
        val d = Http.getJsonAuth(api("get_series_info", "series_id", seriesId), emptyMap()) ?: return emptyList()
        val eps = d.optJSONObject("episodes") ?: return emptyList()
        val out = ArrayList<Episode>()
        for (k in eps.keys()) {
            val arr: JSONArray = eps.optJSONArray(k) ?: continue
            for (i in 0 until arr.length()) {
                val e: JSONObject = arr.optJSONObject(i) ?: continue
                val info = e.optJSONObject("info")
                val ext = e.optString("container_extension").ifEmpty { "mp4" }
                out.add(Episode("xte:${e.optString("id")}:$ext", e.optInt("season", k.toIntOrNull() ?: 1), e.optInt("episode_num"),
                    e.optString("title"), info?.optString("movie_image") ?: "", info?.optString("plot") ?: "", info?.optString("releasedate") ?: ""))
            }
        }
        return out.sortedWith(compareBy({ it.season }, { it.episode }))
    }

    fun streamFor(id: String): StreamItem? {
        val parts = id.split(":")
        if (parts.size != 3 || parts[1].isEmpty() || parts[2].isEmpty()) return null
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
