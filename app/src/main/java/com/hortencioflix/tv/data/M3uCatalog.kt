package com.hortencioflix.tv.data

import java.security.MessageDigest
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlinx.coroutines.CancellationException
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** M3U VOD metadata and provider routes. Media URLs remain in memory, not in Home JSON. */
internal object M3uCatalog {
    private const val TTL = 10 * 60 * 1000L
    private const val PARTIAL_TTL = 60 * 1000L
    private const val MAX_SOURCES = 8
    private const val MAX_ITEMS = 60000
    private data class Entry(val source: String, val channel: Channel, val meta: MetaItem)
    private data class Snapshot(val at: Long, val sources: Set<String>, val entries: Map<String, Entry>, val incomplete: Boolean)
    @Volatile private var snapshot: Snapshot? = null
    private val mutex = Mutex()

    private fun digest(value: String) = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 255) }

    private fun sources(): List<Iptv.Source> = if (Prefs.isKids) emptyList() else
        Iptv.lists().filter { Xtream.fromListUrl(it.url) == null }.distinctBy { it.url }

    private fun sourceId(url: String) = digest(url)
    private val routePattern = Regex("m3u:[0-9a-f]{64}:[0-9a-f]{64}")
    fun currentSourceIds(): Set<String> = sources().map { sourceId(it.url) }.toSet()
    internal fun isCurrent(id: String, keys: Set<String>): Boolean =
        routePattern.matches(id) && id.substring(4, 68) in keys
    fun isCurrent(id: String): Boolean = isCurrent(id, currentSourceIds())

    internal fun safePoster(value: String): String {
        if (value.length > 8192) return ""
        val url = value.toHttpUrlOrNull() ?: return ""
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) return ""
        // Do not persist common authentication parameters in Home metadata.
        val sensitive = setOf("username", "password", "user", "pass", "token", "auth", "key", "apikey", "api_key", "access_token")
        if (url.queryParameterNames.any { it.lowercase(java.util.Locale.ROOT) in sensitive }) return ""
        return url.toString()
    }

    suspend fun load(force: Boolean = false): Addons.SearchLookup = withContext(Dispatchers.IO) {
        mutex.withLock {
            val configured = sources()
            val keys = configured.map { sourceId(it.url) }.toSet()
            if (keys.isEmpty()) {
                snapshot = null
                return@withLock Addons.SearchLookup(emptyList(), false)
            }
            val old = snapshot
            if (!force && old != null && old.sources == keys &&
                SystemClock.elapsedRealtime() - old.at < (if (old.incomplete) PARTIAL_TTL else TTL)) {
                return@withLock Addons.SearchLookup(old.entries.values.map { it.meta }, old.incomplete)
            }
            val entries = LinkedHashMap<String, Entry>()
            var incomplete = configured.size > MAX_SOURCES
            for (source in configured.take(MAX_SOURCES)) {
                coroutineContext.ensureActive()
                if (entries.size >= MAX_ITEMS) { incomplete = true; break }
                val result = try { IptvLoader.loadVod(source.url) }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { incomplete = true; continue }
                if (result.error != null) incomplete = true
                val key = sourceId(source.url)
                val channels = Iptv.Playlist(result.groups, result.epgUrl).vodItems()
                for (channel in channels) {
                    coroutineContext.ensureActive()
                    if (entries.size >= MAX_ITEMS) { incomplete = true; break }
                    val type = Iptv.vodType(channel) ?: continue
                    val id = "m3u:$key:${digest(channel.url)}"
                    if (id !in entries) {
                        val meta = MetaItem(id, type, channel.name.take(512), safePoster(channel.logo))
                        entries[id] = Entry(key, channel, meta)
                    }
                }
            }
            if (sources().map { sourceId(it.url) }.toSet() != keys) {
                snapshot = null
                return@withLock Addons.SearchLookup(emptyList(), true)
            }
            snapshot = Snapshot(SystemClock.elapsedRealtime(), keys, entries, incomplete)
            Addons.SearchLookup(entries.values.map { it.meta }, incomplete)
        }
    }

    suspend fun resolve(id: String): Channel? {
        if (!isCurrent(id)) return null
        val old = snapshot
        val cached = old?.entries?.get(id)
        if (cached != null && old != null && SystemClock.elapsedRealtime() - old.at < (if (old.incomplete) PARTIAL_TTL else TTL) && isCurrent(id)) return cached.channel
        load()
        return snapshot?.entries?.get(id)?.channel?.takeIf { isCurrent(id) }
    }
}
