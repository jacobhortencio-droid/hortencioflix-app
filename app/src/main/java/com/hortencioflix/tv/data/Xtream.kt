package com.hortencioflix.tv.data

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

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

    private fun categories(action: String): List<Category> {
        val arr = Http.getJsonArray(api(action), emptyMap()) ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = item.optString("category_id").trim()
            val name = item.optString("category_name").trim()
            if (!mediaId.matches(id) || name.isBlank()) null else Category(id, name)
        }.distinctBy { it.id }
    }

    fun vodCategories() = categories("get_vod_categories")
    fun seriesCategories() = categories("get_series_categories")

    fun vod(categoryId: String?, force: Boolean = false): List<MetaItem> =
        XtreamCatalog.load(api("get_vod_streams", "category_id", categoryId), movie = true, force = force)
            .map { it.copy(id = scoped(it.id)) }

    fun series(categoryId: String?, force: Boolean = false): List<MetaItem> =
        XtreamCatalog.load(api("get_series", "category_id", categoryId), movie = false, force = force)
            .map { it.copy(id = scoped(it.id)) }

    /** Episódios de uma série (ids «xte:<id>:<ext>»). */
    fun episodes(seriesId: String): List<Episode> {
        val parts = seriesId.removePrefix("xts:").split(':')
        val rawId = when {
            parts.size == 2 && parts[0] == accountId -> parts[1]
            parts.size == 1 -> parts[0]
            else -> return emptyList()
        }
        if (!mediaId.matches(rawId)) return emptyList()
        val d = Http.getJsonAuth(api("get_series_info", "series_id", rawId), emptyMap()) ?: return emptyList()
        val eps = d.optJSONObject("episodes") ?: return emptyList()
        val out = ArrayList<Episode>()
        for (k in eps.keys()) {
            val arr: JSONArray = eps.optJSONArray(k) ?: continue
            for (i in 0 until arr.length()) {
                val e: JSONObject = arr.optJSONObject(i) ?: continue
                val info = e.optJSONObject("info")
                val ext = e.optString("container_extension").ifBlank { "mp4" }
                val id = e.optString("id")
                if (!mediaId.matches(id) || !mediaExtension.matches(ext)) continue
                out.add(Episode(scoped("xte:$id:$ext"), e.optInt("season", k.toIntOrNull() ?: 1), e.optInt("episode_num"),
                    e.optString("title"), info?.optString("movie_image") ?: "", info?.optString("plot") ?: "", info?.optString("releasedate") ?: ""))
            }
        }
        return out.distinctBy { it.id }.sortedWith(compareBy({ it.season }, { it.episode }))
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
