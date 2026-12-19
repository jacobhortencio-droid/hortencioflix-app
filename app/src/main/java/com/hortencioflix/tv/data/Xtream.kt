package com.hortencioflix.tv.data

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/** Conta Xtream Codes: filmes (VOD) e séries além dos canais. Funções bloqueantes. */
class Xtream private constructor(private val server: HttpUrl, private val user: String, private val pass: String) {
    /** Identificador opaco da conta (sem palavra-passe) para isolar IDs entre fornecedores. */
    val accountKey: String by lazy {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("${server.scheme}://${server.host}:${server.port}${server.encodedPath}|$user".toByteArray(Charsets.UTF_8))
        digest.take(6).joinToString("") { "%02x".format(it) }
    }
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
    data class FetchResult<T>(val items: List<T>, val failed: Boolean)

    private fun categoriesResult(action: String): FetchResult<Category> {
        val arr = Http.getJsonArray(api(action), emptyMap()) ?: return FetchResult(emptyList(), failed = true)
        val list = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
            .map { Category(it.optString("category_id"), it.optString("category_name")) }
        return FetchResult(list, failed = false)
    }

    fun vodCategoriesResult() = categoriesResult("get_vod_categories")
    fun seriesCategoriesResult() = categoriesResult("get_series_categories")
    fun vodCategories() = vodCategoriesResult().items
    fun seriesCategories() = seriesCategoriesResult().items

    fun vodResult(categoryId: String?): FetchResult<MetaItem> {
        val arr = Http.getJsonArray(api("get_vod_streams", "category_id", categoryId), emptyMap())
            ?: return FetchResult(emptyList(), failed = true)
        val list = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map { o ->
            val ext = o.optString("container_extension").ifEmpty { "mp4" }
            val rating = o.optString("rating").takeIf { it.isNotEmpty() && it != "0" }
            MetaItem("xtv:$accountKey:${o.optString("stream_id")}:$ext", "movie", o.optString("name"), o.optString("stream_icon"),
                info = if (rating != null) "IMDb $rating" else "")
        }
        return FetchResult(list, failed = false)
    }

    fun vod(categoryId: String?): List<MetaItem> = vodResult(categoryId).items

    fun seriesResult(categoryId: String?): FetchResult<MetaItem> {
        val arr = Http.getJsonArray(api("get_series", "category_id", categoryId), emptyMap())
            ?: return FetchResult(emptyList(), failed = true)
        val list = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map { o ->
            val rating = o.optString("rating").takeIf { it.isNotEmpty() && it != "0" }
            MetaItem("xts:$accountKey:${o.optString("series_id")}", "series", o.optString("name"), o.optString("cover"),
                background = o.optJSONArray("backdrop_path")?.optString(0) ?: "", description = o.optString("plot"),
                info = if (rating != null) "IMDb $rating" else "")
        }
        return FetchResult(list, failed = false)
    }

    fun series(categoryId: String?): List<MetaItem> = seriesResult(categoryId).items

    /** Extrai o series_id real de «xts:<accountKey>:<id>» (ou legado quando allowLegacy=true). */
    fun rawSeriesId(metaId: String, allowLegacy: Boolean = true): String? {
        val parts = metaId.split(":")
        return when {
            parts.size == 3 && parts[0] == "xts" && parts[1] == accountKey && parts[2].isNotEmpty() -> parts[2]
            allowLegacy && parts.size == 2 && parts[0] == "xts" && parts[1].isNotEmpty() -> parts[1]
            else -> null
        }
    }

    fun strictRawSeriesId(metaId: String): String? = rawSeriesId(metaId, allowLegacy = false)

    /** Episódios de uma série (ids «xte:<accountKey>:<id>:<ext>»). */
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
                out.add(Episode("xte:$accountKey:${e.optString("id")}:$ext", e.optInt("season", k.toIntOrNull() ?: 1), e.optInt("episode_num"),
                    e.optString("title"), info?.optString("movie_image") ?: "", info?.optString("plot") ?: "", info?.optString("releasedate") ?: ""))
            }
        }
        return out.sortedWith(compareBy({ it.season }, { it.episode }))
    }

    fun streamFor(id: String, allowLegacy: Boolean = true): StreamItem? {
        val parts = id.split(":")
        val kind: String
        val rawId: String
        val ext: String
        when {
            parts.size == 4 && parts[1] == accountKey && parts[2].isNotEmpty() && parts[3].isNotEmpty() -> {
                kind = when (parts[0]) { "xtv" -> "movie"; "xte" -> "series"; else -> return null }
                rawId = parts[2]
                ext = parts[3]
            }
            allowLegacy && parts.size == 3 && parts[1].isNotEmpty() && parts[2].isNotEmpty() -> {
                kind = when (parts[0]) { "xtv" -> "movie"; "xte" -> "series"; else -> return null }
                rawId = parts[1]
                ext = parts[2]
            }
            else -> return null
        }
        val url = streamUrl(kind, rawId, ext)
        return StreamItem("Xtream", "", "", url, "", emptyMap(), 0, true, false)
    }

    fun strictStreamFor(id: String): StreamItem? = streamFor(id, allowLegacy = false)

    internal fun liveUrl(id: String, extension: String): String = streamUrl("live", id, extension)

    private fun streamUrl(kind: String, id: String, extension: String): String = server.newBuilder()
        .addPathSegment(kind).addPathSegment(user).addPathSegment(pass)
        .addPathSegment("$id.$extension").build().toString()
}
