package com.hortencioflix.tv.data

import org.json.JSONObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object Iptv {
    data class Source(val name: String, val url: String)
    data class Playlist(val groups: List<ChannelGroup>, val epgUrl: String) {
        /** The synthetic Todos group may repeat channels. Deduplicate by original URL. */
        fun vodItems(): List<Channel> = groups.asSequence().flatMap { it.channels.asSequence() }
            .filter { vodType(it) != null }.distinctBy { it.url }.toList()

        fun liveGroups(): List<ChannelGroup> = groups.mapNotNull { group ->
            val live = group.channels.filter { vodType(it) == null }
            if (live.isEmpty()) null else group.copy(channels = live)
        }
    }

    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "m4v", "wmv", "webm")
    private val episodeMarker = Regex("(?i)(?:\\bS\\d{1,3}[ ._-]*E\\d{1,4}\\b|\\bT\\d{1,3}[ ._-]*E\\d{1,4}\\b|\\b\\d{1,3}x\\d{1,4}\\b)")

    /** Conservative VOD classification: never infer a film from a live channel's group name. */
    fun vodType(channel: Channel): String? {
        val url = channel.url.toHttpUrlOrNull() ?: return null
        val path = url.pathSegments
        val kind = path.getOrNull(path.size - 4)
        if (kind.equals("live", true)) return null
        if (kind.equals("series", true)) return "series"
        if (kind.equals("movie", true)) return "movie"
        if (path.lastOrNull()?.substringAfterLast('.', "")?.lowercase(java.util.Locale.ROOT) !in videoExtensions)
            return null
        return if (episodeMarker.containsMatchIn(channel.name)) "series" else "movie"
    }

    /** Listas públicas e legais (canais em sinal aberto). */
    val PUBLIC = listOf(
        Source("Portugal (iptv-org)", "https://iptv-org.github.io/iptv/countries/pt.m3u"),
        Source("Angola (iptv-org)", "https://iptv-org.github.io/iptv/countries/ao.m3u"),
        Source("Brasil (iptv-org)", "https://iptv-org.github.io/iptv/countries/br.m3u"),
        Source("Moçambique (iptv-org)", "https://iptv-org.github.io/iptv/countries/mz.m3u"),
        Source("Língua portuguesa (iptv-org)", "https://iptv-org.github.io/iptv/languages/por.m3u"),
        Source("Notícias (iptv-org)", "https://iptv-org.github.io/iptv/categories/news.m3u"),
        Source("Desporto (iptv-org)", "https://iptv-org.github.io/iptv/categories/sports.m3u"),
        Source("Filmes (iptv-org)", "https://iptv-org.github.io/iptv/categories/movies.m3u"),
        Source("Infantil (iptv-org)", "https://iptv-org.github.io/iptv/categories/kids.m3u"),
        Source("Música (iptv-org)", "https://iptv-org.github.io/iptv/categories/music.m3u"),
        Source("Free-TV (mundo)", "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8")
    )

    fun xtreamUrl(server: String, user: String, pass: String): String {
        var s = server.trim().trimEnd('/')
        if (!s.startsWith("http")) s = "http://$s"
        return "$s/get.php?username=${Addons.enc(user)}&password=${Addons.enc(pass)}&type=m3u_plus&output=ts"
    }

    private val attr = Regex("([a-zA-Z0-9-]+)=\"([^\"]*)\"")

    /** Link XMLTV para uma lista Xtream (get.php → xmltv.php). */
    fun xtreamEpg(listUrl: String): String = Xtream.fromListUrl(listUrl)?.xmltvUrl().orEmpty()

    fun parse(text: String, maxChannels: Int = 6000): Playlist {
        val groups = LinkedHashMap<String, ArrayList<Channel>>()
        var name = ""
        var logo = ""
        var group = ""
        var tvgId = ""
        var archive: ProgrammeArchive? = null
        var total = 0
        var epgUrl = ""
        if (maxChannels <= 0) return Playlist(emptyList(), epgUrl)
        for (raw in text.lineSequence()) {
            val line = raw.trim().removePrefix("\uFEFF")
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTM3U", true)) {
                for (m in attr.findAll(line)) {
                    val k = m.groupValues[1].lowercase()
                    if ((k == "url-tvg" || k == "x-tvg-url") && m.groupValues[2].isNotEmpty()) epgUrl = m.groupValues[2].substringBefore(',').trim()
                }
            } else if (line.startsWith("#EXTINF", true)) {
                // A title or quoted attribute can contain commas; only the first unquoted comma separates metadata.
                var quoted = false
                val comma = line.indexOfFirst { c ->
                    if (c == '"') quoted = !quoted
                    c == ',' && !quoted
                }
                name = if (comma >= 0) line.substring(comma + 1).trim() else ""
                logo = ""; group = ""; tvgId = ""
                var mode = ""
                var days = ""
                var template = ""
                for (m in attr.findAll(line)) {
                    when (m.groupValues[1].lowercase()) {
                        "tvg-logo" -> logo = m.groupValues[2]
                        "group-title" -> group = m.groupValues[2]
                        "tvg-name" -> if (name.isEmpty()) name = m.groupValues[2]
                        "tvg-id" -> tvgId = m.groupValues[2]
                        "catchup" -> mode = m.groupValues[2]
                        "catchup-days" -> days = m.groupValues[2]
                        "catchup-source" -> template = m.groupValues[2]
                    }
                }
                archive = ProgrammeArchive.fromPlaylist(mode, days, template)
            } else if (line.startsWith("#EXTGRP:", true)) {
                group = line.substring(8).trim()
            } else if (!line.startsWith("#")) {
                val validUrl = line.toHttpUrlOrNull() != null || line.startsWith("rtmp://", true) || line.startsWith("rtmps://", true)
                if (name.isNotEmpty() && validUrl) {
                    val g = group.ifEmpty { "Outros" }.split(';').first().trim().ifEmpty { "Outros" }
                    groups.getOrPut(g) { ArrayList() }.add(Channel(name, logo, line, g, tvgId, archive))
                    total++
                    if (total >= maxChannels) break
                }
                name = ""
            }
        }
        val out = groups.entries.sortedBy { it.key.lowercase() }.map { ChannelGroup(it.key, it.value) }
        val all = out.flatMap { it.channels }
        return Playlist(if (out.size > 1) listOf(ChannelGroup("Todos", all)) + out else out, epgUrl)
    }

    /** Listas guardadas: [{"n":nome,"u":url}] */
    fun lists(): List<Source> {
        val a = Prefs.iptvLists()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { Source(it.optString("n"), it.optString("u")) }
    }

    fun addList(name: String, url: String) {
        val a = Prefs.iptvLists()
        for (i in 0 until a.length()) if (a.optJSONObject(i)?.optString("u") == url) return
        a.put(JSONObject().put("n", name).put("u", url))
        Prefs.setIptvLists(a)
    }

    fun removeList(url: String) {
        val a = Prefs.iptvLists()
        val out = org.json.JSONArray()
        for (i in 0 until a.length()) { val o = a.optJSONObject(i) ?: continue; if (o.optString("u") != url) out.put(o) }
        Prefs.setIptvLists(out)
    }
}
