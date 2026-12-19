package com.hortencioflix.tv.data

import org.json.JSONArray
import org.json.JSONObject

/** Junta os dados do Android e da Roku (funções puras, testadas em SyncMergeTest e SyncMergeV2Test). */
object SyncMerge {
    const val CAP_WATCHED_V2 = "watchedV2"

    data class WatchedMergeResult(
        val allIds: LinkedHashSet<String>,
        val legacyToSend: JSONArray,
        val v2ToSend: JSONArray?
    )

    /** Verifica se o cliente Roku anuncia suporte a watchedV2 (por syncCaps ou versão >= 2). */
    fun supportsWatchedV2(remote: JSONObject): Boolean {
        val caps = remote.optJSONArray("syncCaps")
        if (caps != null) {
            for (i in 0 until caps.length()) {
                if (caps.optString(i) == CAP_WATCHED_V2) return true
            }
        }
        return remote.optInt("v", 1) >= 2
    }

    /** True para filmes concluídos (IMDb/Stremio ou Xtream). */
    fun isFinishedId(rawId: String): Boolean = MediaId.parse(rawId).isFinishedMovieId

    /** «Continuar a ver»: um por título, fica o mais recente; tira o que já foi acabado de ver. */
    fun progress(a: JSONArray, b: JSONArray, finished: Set<String>, limit: Int = 20): JSONArray {
        val best = LinkedHashMap<String, JSONObject>()
        for (arr in listOf(a, b)) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val m = o.optString("m")
            if (m.isEmpty() || m in finished) continue
            val cur = best[m]
            if (cur == null || o.optLong("a") > cur.optLong("a")) best[m] = o
        }
        val out = JSONArray()
        best.values.sortedByDescending { it.optLong("a") }.take(limit).forEach { out.put(it) }
        return out
    }

    /** Lista por «u» (listas IPTV, favoritos): primeiro as do Android, depois as que só a Roku tem. */
    fun byUrl(a: JSONArray, b: JSONArray, limit: Int): JSONArray {
        val seen = HashSet<String>()
        val out = JSONArray()
        for (arr in listOf(a, b)) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val u = o.optString("u")
            if (u.isEmpty() || !seen.add(u) || out.length() >= limit) continue
            out.put(o)
        }
        return out
    }

    /** Roku guarda os episódios vistos legados como [{m:"tt1", e:"1:1-8,2:3"}]; o Android como "tt1:1:1". */
    fun rokuToIds(arr: JSONArray): Set<String> {
        val out = HashSet<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val m = o.optString("m")
            if (m.isEmpty() || m.startsWith("xtv:") || m.startsWith("xts:") || m.startsWith("xte:") || m.startsWith("m3u:")) continue
            for (part in o.optString("e").split(',')) {
                val c = part.indexOf(':')
                if (c <= 0) continue
                val season = part.substring(0, c).toIntOrNull() ?: continue
                val range = part.substring(c + 1)
                val ab = range.split('-').mapNotNull { it.trim().toIntOrNull() }
                if (ab.isEmpty()) continue
                val from = ab[0]
                val to = ab.getOrElse(1) { from }
                if (to - from > 500) continue
                for (e in from..to) out.add("$m:$season:$e")
            }
        }
        return out
    }

    /** Formato legado estrito: apenas episódios Stremio/IMDb; nunca inclui Xtream nem M3U. */
    fun idsToRoku(ids: Collection<String>, limit: Int = 25): JSONArray {
        val bySeries = LinkedHashMap<String, MutableMap<Int, MutableSet<Int>>>()
        for (id in ids) {
            val parsed = MediaId.parse(id)
            if (parsed !is MediaId.StremioEpisode) continue
            bySeries.getOrPut(parsed.seriesId) { sortedMapOf() }.getOrPut(parsed.season) { sortedSetOf() }.add(parsed.episode)
        }
        val out = JSONArray()
        for ((m, seasons) in bySeries.entries.toList().takeLast(limit)) {
            val parts = ArrayList<String>()
            for ((s, eps) in seasons) {
                val list = eps.sorted()
                var i = 0
                while (i < list.size) {
                    val a = list[i]
                    var b = a
                    while (i + 1 < list.size && list[i + 1] == b + 1) { i++; b = list[i] }
                    parts.add(if (a == b) "$s:$a" else "$s:$a-$b")
                    i++
                }
            }
            out.put(JSONObject().put("m", m).put("e", parts.joinToString(",")))
        }
        return out
    }

    /** Converte entradas `watchedV2` vindas da Roku para IDs canónicos. */
    fun watchedV2ToIds(arr: JSONArray?): Set<String> {
        if (arr == null) return emptySet()
        val out = LinkedHashSet<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val parsed = MediaId.fromWatchedV2Json(o) ?: continue
            out.add(parsed.canonical())
        }
        return out
    }

    /** Serializa IDs canónicos suportados para `watchedV2` (mantém últimos `limit` sem duplicados). */
    fun idsToWatchedV2(ids: Collection<String>, limit: Int = 500): JSONArray {
        val unique = LinkedHashMap<String, JSONObject>()
        for (raw in ids) {
            val parsed = MediaId.parse(raw)
            val json = parsed.toWatchedV2Json() ?: continue
            unique[parsed.canonical()] = json
        }
        val out = JSONArray()
        unique.values.toList().takeLast(limit).forEach { out.put(it) }
        return out
    }

    /**
     * Funde o histórico visto entre Android e Roku respeitando negociação de capacidades:
     * - Se `remoteSupportsV2 == false` (Roku antiga), preserva todos os IDs locais v2/Xtream
     *   e devolve `v2ToSend = null` para não assumir limpeza de histórico nem poluir o payload legado.
     * - Se `remoteSupportsV2 == true`, funde ambos os formatos e devolve `legacyToSend` + `v2ToSend`.
     */
    fun mergeWatched(
        localIds: Collection<String>,
        remoteLegacy: JSONArray,
        remoteV2: JSONArray?,
        remoteSupportsV2: Boolean,
        legacyLimit: Int = 25,
        v2Limit: Int = 500
    ): WatchedMergeResult {
        val all = LinkedHashSet<String>()
        for (raw in localIds) if (raw.isNotEmpty()) all.add(raw)
        all.addAll(rokuToIds(remoteLegacy))
        if (remoteSupportsV2 && remoteV2 != null) {
            all.addAll(watchedV2ToIds(remoteV2))
        }
        val legacyOut = idsToRoku(all.toList().takeLast(2000), legacyLimit)
        val v2Out = if (remoteSupportsV2) idsToWatchedV2(all, v2Limit) else null
        return WatchedMergeResult(all, legacyOut, v2Out)
    }

    /** JSON só com caracteres ASCII (o servidor da Roku conta caracteres, não bytes). */
    fun asciiJson(o: JSONObject): String {
        val s = o.toString()
        val sb = StringBuilder(s.length + 32)
        for (ch in s) if (ch.code < 128) sb.append(ch) else sb.append(String.format("\\u%04x", ch.code))
        return sb.toString()
    }
}
