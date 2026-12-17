package com.hortencioflix.tv.data

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

/**
 * LAN-only Xtream history extension v1. Account scope is a password-independent digest of a
 * conservative, unambiguous ASCII endpoint and username. No URLs or credentials in the records.
 * Unsupported URL encodings keep their existing local history; never guess their identity.
 */
internal object XtreamHistory {
    const val KEY = "xtreamHistory"
    const val VERSION = 1
    const val LIMIT = 12
    private val endpoint = Regex("""^(https?)://([A-Za-z0-9.-]+)(?::([0-9]{1,5}))?((?:/[A-Za-z0-9_~-]+)*)/get[.]php[?]([^#]+)$""", RegexOption.IGNORE_CASE)
    private val account = Regex("[0-9a-f]{64}")
    private val media = Regex("[0-9]{1,32}")
    private val extension = Regex("[a-z0-9]{1,16}")
    private val credential = Regex("[A-Za-z0-9._~-]{1,256}")

    /** The restricted URL grammar is mirrored in Roku Config.brs. */
    fun identity(url: String): String? {
        if (url.length > 4096 || url.any { it.code !in 33..126 }) return null
        val m = endpoint.matchEntire(url) ?: return null
        val (schemeRaw, hostRaw, portRaw, path, query) = m.destructured
        val scheme = schemeRaw.lowercase(Locale.ROOT)
        val host = hostRaw.lowercase(Locale.ROOT)
        if (host.length > 253 || host.startsWith('.') || host.endsWith('.') || ".." in host) return null
        // Require canonical DNS labels or canonical decimal IPv4. Reject ambiguous numeric hosts.
        val labels = host.split('.')
        if (labels.any { it.isEmpty() || it.length > 63 || it.startsWith('-') || it.endsWith('-') }) return null
        if (labels.last().all { it.isDigit() }) {
            if (labels.size != 4 || labels.any { it.toIntOrNull() !in 0..255 || (it.length > 1 && it.startsWith('0')) }) return null
        }
        val port = if (portRaw.isEmpty()) null else portRaw.toIntOrNull()?.takeIf { it in 1..65535 && it.toString() == portRaw } ?: return null
        val values = HashMap<String, String>()
        for (part in query.split('&')) {
            val key = part.substringBefore('=')
            val value = part.substringAfter('=', "")
            // Both parsers must see exactly one literal username and password.
            if (!key.matches(Regex("[A-Za-z0-9_]+"))) return null
            if (key.equals("username", true) || key.equals("password", true)) {
                if (key != key.lowercase(Locale.ROOT) || !credential.matches(value) || values.put(key, value) != null) return null
            }
        }
        val user = values["username"] ?: return null
        if (values["password"] == null) return null
        val authority = host + if (port == null || (scheme == "http" && port == 80) || (scheme == "https" && port == 443)) "" else ":$port"
        return "hf-xtream-history-v1:$scheme://$authority$path\n$user"
    }

    fun key(url: String): String? = identity(url)?.let {
        MessageDigest.getInstance("SHA-256").digest(it.toByteArray(Charsets.US_ASCII))
            .joinToString("") { b -> "%02x".format(b.toInt() and 255) }
    }

    /** Map platform-local scoped IDs to the common account key, only from configured lists. */
    fun accounts(lists: JSONArray): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (i in 0 until minOf(lists.length(), 15)) {
            val url = lists.optJSONObject(i)?.optString("u") ?: continue
            val shared = key(url) ?: continue
            val local = Xtream.fromListUrl(url)?.accountId ?: continue
            out[local] = shared
        }
        return out
    }

    private fun integer(o: JSONObject, name: String, lo: Long, hi: Long): Long? {
        val value = o.opt(name) as? Number ?: return null
        val n = value.toLong()
        return n.takeIf { value.toDouble() == n.toDouble() && n in lo..hi }
    }

    private fun safeName(value: String): String =
        value.trim().take(100).takeIf { n -> n != "null" && n.none { it.code < 32 || it == '@' || it == '?' || it == '=' } && "://" !in n }.orEmpty()

    fun clean(raw: JSONObject?): JSONObject? {
        val o = raw ?: return null
        fun str(k: String) = o.opt(k) as? String ?: ""
        val c = str("c"); val k = str("k"); val g = str("g"); val v = str("v"); val x = str("x"); val s = str("s")
        if (!account.matches(c) || k !in setOf("m", "s") || !media.matches(g) || !media.matches(v) ||
            !extension.matches(x) || (k == "m" && g != v) || s !in setOf("r", "d", "h")) return null
        val d = integer(o, "d", 1, 172800) ?: return null
        val t = integer(o, "t", 0, d) ?: return null
        val a = integer(o, "a", 1, 2147483647) ?: return null
        if (s == "r" && (t < 15 || t >= d)) return null
        return JSONObject().put("c", c).put("k", k).put("g", g).put("v", v).put("x", x)
            .put("t", if (s == "r") t else 0).put("d", d).put("a", a).put("s", s).put("n", safeName(str("n")))
    }

    private fun group(o: JSONObject) = "${o.getString("c")}:${o.getString("k")}:${o.getString("g")}"
    private fun rank(o: JSONObject) = when (o.getString("s")) { "h" -> 3; "d" -> 2; else -> 1 }
    private val order = compareBy<JSONObject>({ it.getLong("a") }, { rank(it) },
        { it.getString("v") }, { it.getString("x") }, { it.getLong("t") }, { it.getLong("d") }, { it.getString("n") })

    fun rows(arr: JSONArray, allowed: Set<String>? = null): List<JSONObject> =
        (0 until minOf(arr.length(), 2 * LIMIT)).mapNotNull { clean(arr.optJSONObject(it)) }
            .filter { allowed == null || it.getString("c") in allowed }

    /** Last timestamp wins; deterministic tie-break; bounded journal by title (one episode per series). */
    fun merge(a: JSONArray, b: JSONArray, allowed: Set<String>? = null): JSONArray {
        val best = LinkedHashMap<String, JSONObject>()
        for (o in rows(a, allowed) + rows(b, allowed)) {
            val key = group(o)
            val previous = best[key]
            if (previous == null || order.compare(o, previous) > 0) best[key] = o
        }
        return JSONArray(best.values.sortedWith(compareByDescending<JSONObject> { it.getLong("a") }.thenBy { group(it) }).take(LIMIT))
    }

    fun make(metaId: String, videoId: String, accounts: Map<String, String>, pos: Long, dur: Long,
             at: Long, state: String, name: String): JSONObject? {
        val m = metaId.split(':'); val v = videoId.split(':')
        if (v.size != 4 || m.size !in 3..4 || m[1] != v[1]) return null
        val c = accounts[m[1]] ?: return null
        val kind = when {
            m[0] == "xtv" && m.size == 4 && metaId == videoId -> "m"
            m[0] == "xts" && m.size == 3 && v[0] == "xte" -> "s"
            else -> return null
        }
        return clean(JSONObject().put("c", c).put("k", kind).put("g", m[2]).put("v", v[2]).put("x", v[3])
            .put("t", pos).put("d", dur).put("a", at).put("s", state).put("n", name))
    }

    fun nativeIds(row: JSONObject, accounts: Map<String, String>): Pair<String, String>? {
        val local = accounts.entries.singleOrNull { it.value == row.getString("c") }?.key ?: return null
        val g = row.getString("g"); val v = row.getString("v"); val x = row.getString("x")
        return if (row.getString("k") == "m") "xtv:$local:$g:$x".let { it to it }
        else "xts:$local:$g" to "xte:$local:$v:$x"
    }

    fun record(current: JSONArray, entry: JSONObject): JSONArray {
        val old = rows(current).firstOrNull { group(it) == group(entry) }
        // A paused or completed player must not repeatedly advance the timestamp.
        if (old != null && listOf("v", "x", "s", "t", "d", "n").all { old.opt(it).toString() == entry.opt(it).toString() }) return current
        val next = if (old != null && entry.getLong("a") <= old.getLong("a"))
            JSONObject(entry.toString()).put("a", (old.getLong("a") + 1).coerceAtMost(2147483647L)) else entry
        return merge(current, JSONArray().put(next))
    }

    fun hide(current: JSONArray, metaId: String?, accounts: Map<String, String>, at: Long): JSONArray {
        val changes = JSONArray()
        for (r in rows(current)) {
            val ids = nativeIds(r, accounts)
            if (metaId == null || ids?.first == metaId) {
                if (r.getString("s") != "h") changes.put(JSONObject(r.toString()).put("s", "h").put("t", 0)
                    .put("a", maxOf(at, r.getLong("a") + 1).coerceAtMost(2147483647L)))
            }
        }
        return merge(current, changes)
    }

    /** Materialise only locally configured IDs, and keep existing local artwork. No network lookup. */
    fun overlay(local: JSONArray, journal: JSONArray, accounts: Map<String, String>): JSONArray {
        val byTitle = LinkedHashMap<String, JSONObject>()
        for (i in 0 until local.length()) local.optJSONObject(i)?.let { byTitle[it.optString("m")] = it }
        for (row in rows(journal)) {
            val ids = nativeIds(row, accounts) ?: continue
            val old = byTitle[ids.first]
            if (old != null && old.optLong("a") > row.getLong("a") + 1) continue
            if (row.getString("s") != "r") { byTitle.remove(ids.first); continue }
            val kind = if (row.getString("k") == "m") "movie" else "series"
            val name = row.getString("n").ifBlank { old?.optString("n").orEmpty() }
                .ifBlank { if (kind == "movie") "Filme Xtream" else "Série Xtream" }
            byTitle[ids.first] = JSONObject().put("m", ids.first).put("v", ids.second)
                .put("t", row.getLong("t")).put("d", row.getLong("d")).put("a", row.getLong("a"))
                .put("n", name).put("p", old?.optString("p").orEmpty()).put("y", kind)
        }
        return JSONArray(byTitle.values.sortedByDescending { it.optLong("a") }.take(20))
    }

    fun resume(journal: JSONArray, accounts: Map<String, String>, videoId: String, metaId: String,
               local: JSONArray = JSONArray()): Long? {
        for (r in rows(journal)) {
            val ids = nativeIds(r, accounts) ?: continue
            if (ids.first != metaId && ids.second != videoId) continue
            for (i in 0 until local.length()) {
                val old = local.optJSONObject(i) ?: continue
                if (old.optString("m") == ids.first && old.optLong("a") > r.getLong("a") + 1)
                    return if (old.optString("v") == videoId) old.optLong("t") else 0
            }
            return if (ids.second == videoId && r.getString("s") == "r") r.getLong("t") else 0
        }
        return null
    }

    fun reconcileHidden(hidden: JSONArray, previous: JSONArray, incoming: JSONArray,
                        accounts: Map<String, String>): JSONArray {
        val old = rows(previous).associateBy(::group)
        val revived = rows(incoming).filter { row ->
            row.getString("s") == "r" && (old[group(row)]?.let { it.getString("s") == "h" && order.compare(row, it) > 0 } == true)
        }.mapNotNull { nativeIds(it, accounts)?.first }.toSet()
        val out = JSONArray()
        for (i in 0 until hidden.length()) hidden.optString(i).takeIf { it !in revived && it.isNotBlank() }?.let(out::put)
        return out
    }

    fun completed(journal: JSONArray, accounts: Map<String, String>): Set<String> =
        rows(journal).filter { it.getString("s") == "d" }.mapNotNull { nativeIds(it, accounts)?.second }.toSet()

    /** Remove superseded terminal entries from the legacy list, even after the bounded journal rotates. */
    fun pruneTerminal(local: JSONArray, journal: JSONArray, accounts: Map<String, String>): JSONArray {
        val terminal = rows(journal).filter { it.getString("s") != "r" }
            .mapNotNull { r -> nativeIds(r, accounts)?.first?.let { it to r.getLong("a") } }.toMap()
        val out = JSONArray()
        for (i in 0 until local.length()) {
            val row = local.optJSONObject(i) ?: continue
            val at = terminal[row.optString("m")]
            if (at == null || row.optLong("a") > at + 1) out.put(row)
        }
        return out
    }

    fun validSnapshot(arr: JSONArray, now: Long): Boolean {
        if (arr.length() > LIMIT) return false
        val rows = rows(arr)
        return rows.size == arr.length() && rows.map(::group).toSet().size == rows.size &&
            rows.all { it.getLong("a") <= now + 300 }
    }
}
