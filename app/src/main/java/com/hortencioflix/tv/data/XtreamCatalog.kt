package com.hortencioflix.tv.data

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import okhttp3.Request
import org.json.JSONObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** Compact VOD metadata only. No complete HTTP body or JSON tree is retained. */
internal object XtreamCatalog {
    private const val TTL = 20 * 60 * 1000L
    private const val OFFLINE_TTL = 7 * 24 * 60 * 60 * 1000L
    private const val MAX_BODY = 96L * 1024 * 1024
    private const val MAX_CACHE = 64L * 1024 * 1024
    private const val MAX_FILE = 24L * 1024 * 1024
    private const val MAX_FILES = 24
    private const val MAX_ITEMS = 150_000
    private val locks = Array(16) { Any() }
    private val diskLock = Any()
    private val numericId = Regex("[0-9]{1,32}")
    private val extensionPattern = Regex("[A-Za-z0-9]{1,16}")

    internal fun validItemId(id: String, movie: Boolean): Boolean {
        val parts = id.split(':', limit = 4)
        return if (movie) parts.size == 3 && parts[0] == "xtv" &&
            numericId.matches(parts[1]) && extensionPattern.matches(parts[2])
        else parts.size == 2 && parts[0] == "xts" && numericId.matches(parts[1])
    }

    private fun artwork(value: String): String {
        if (value.length > 8192) return ""
        val url = value.toHttpUrlOrNull() ?: return ""
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) return ""
        return url.toString()
    }

    private fun key(url: String): String =
        MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }

    fun load(url: String, movie: Boolean, force: Boolean = false, readLimit: Int? = null): List<MetaItem> {
        val digest = key(url)
        val dir = File(Prefs.app.cacheDir, "xtream-catalog-v1")
        val file = File(dir, "$digest.json")
        return synchronized(locks[(digest.hashCode() and Int.MAX_VALUE) % locks.size]) {
            if (!force) readCache(file, movie, TTL, readLimit)?.takeIf { it.isNotEmpty() }?.let { return@synchronized it }
            val request = Request.Builder().url(url).header("User-Agent", Http.UA).build()
            // Only connection/transfer failures and temporary server errors may use stale data.
            // Authentication and other permanent HTTP errors must remain visible.
            val items = try {
                val call = Http.client.newCall(request)
                if (readLimit != null) call.timeout().timeout(6, TimeUnit.SECONDS)
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        if (response.code == 408 || response.code == 429 || response.code in 500..599)
                            throw IOException("Xtream temporarily unavailable")
                        throw PermanentHttpFailure(response.code)
                    }
                    val body = response.body ?: throw IOException("Empty Xtream response")
                    body.byteStream().use { parse(it, movie, cached = false, readLimit = readLimit) }
                }
            } catch (failure: IOException) {
                if (Thread.currentThread().isInterrupted || force || failure is CatalogLimitExceeded) throw failure
                return@synchronized readCache(file, movie, OFFLINE_TTL, readLimit)?.takeIf { it.isNotEmpty() } ?: throw failure
            }
            synchronized(diskLock) saveCache@{
                // A truncated sample is never written as a complete category; an empty aggregate must not be cached.
                if (items.isEmpty()) {
                    file.delete()
                    return@saveCache
                }
                if (readLimit != null && items.size >= readLimit) return@saveCache
                try {
                    if (dir.isDirectory || dir.mkdirs()) {
                        val tmp = File.createTempFile("catalog-", ".tmp", dir)
                        try {
                            tmp.outputStream().bufferedWriter(Charsets.UTF_8).use { output ->
                                JsonWriter(output).use { writer ->
                                    writer.beginArray()
                                    for (item in items) {
                                        writer.beginObject()
                                        writer.name("id").value(item.id)
                                        writer.name("name").value(item.name)
                                        writer.name("poster").value(item.poster)
                                        writer.name("background").value(item.background)
                                        writer.name("description").value(item.description)
                                        writer.name("info").value(item.info)
                                        writer.endObject()
                                    }
                                    writer.endArray()
                                }
                            }
                            if (tmp.length() <= MAX_FILE) tmp.renameTo(file)
                        } finally {
                            tmp.delete()
                        }
                        prune(dir)
                    }
                } catch (_: Exception) {
                    // A cache failure must never discard a successful network response.
                }
            }
            items
        }
    }

    private const val MAX_CATEGORY_BODY = 2L * 1024 * 1024
    private const val MAX_CATEGORIES_TO_DISPLAY = 1_000

    fun categories(url: String): List<Xtream.Category> {
        val req = Request.Builder().url(url).header("User-Agent", Http.UA).build()
        val call = Http.client.newCall(req)
        call.timeout().timeout(8, TimeUnit.SECONDS)
        return call.execute().use { response ->
            if (!response.isSuccessful) {
                if (response.code == 401 || response.code == 403) throw PermanentHttpFailure(response.code)
                throw IOException("Xtream categories unavailable")
            }
            val body = response.body ?: throw IOException("Empty Xtream categories")
            body.byteStream().use { parseCategories(it) }
        }
    }

    internal fun parseCategories(input: InputStream): List<Xtream.Category> {
        val result = ArrayList<Xtream.Category>()
        val seen = HashSet<String>()
        JsonReader(InputStreamReader(Bounded(input, MAX_CATEGORY_BODY), Charsets.UTF_8)).use { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                if (reader.peek() != JsonToken.BEGIN_OBJECT) { reader.skipValue(); continue }
                var id = ""
                var name = ""
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "category_id" -> id = string(reader).trim()
                        "category_name" -> name = string(reader).trim()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (numericId.matches(id) && name.isNotBlank() && seen.add(id)) {
                    if (result.size >= MAX_CATEGORIES_TO_DISPLAY) throw IOException("Xtream category limit exceeded")
                    result.add(Xtream.Category(id, name.take(160)))
                }
            }
            reader.endArray()
            if (reader.peek() != JsonToken.END_DOCUMENT) throw IOException("Unexpected Xtream categories")
        }
        return result
    }

    fun episodePayload(url: String): JSONObject {
        val request = Request.Builder().url(url).header("User-Agent", Http.UA).build()
        val call = Http.client.newCall(request)
        call.timeout().timeout(12, TimeUnit.SECONDS)
        return call.execute().use { response ->
            if (!response.isSuccessful) throw IOException("Xtream episodes unavailable")
            val body = response.body ?: throw IOException("Missing Xtream episode body")
            body.byteStream().use { input ->
                val raw = Bounded(input, 8L * 1024 * 1024).readBytes().toString(Charsets.UTF_8)
                JSONObject(raw)
            }
        }
    }

    private class CatalogLimitExceeded(message: String) : IOException(message)

    private class PermanentHttpFailure(code: Int) : IllegalStateException("Xtream HTTP $code")

    private fun readCache(file: File, movie: Boolean, maxAge: Long, readLimit: Int?): List<MetaItem>? = synchronized(diskLock) {
        val age = System.currentTimeMillis() - file.lastModified()
        if (!file.isFile || file.length() !in 1..MAX_FILE || age !in 0..maxAge) return@synchronized null
        try {
            file.inputStream().use { parse(it, movie, cached = true, readLimit = readLimit) }
        } catch (_: Exception) {
            file.delete()
            null
        }
    }

    private fun prune(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile && it.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }.orEmpty()
        var bytes = 0L
        for ((index, file) in files.withIndex()) {
            bytes += file.length()
            if (index >= MAX_FILES || bytes > MAX_CACHE) file.delete()
        }
    }

    private class Bounded(input: InputStream, private val maxBytes: Long = MAX_BODY) : FilterInputStream(input) {
        private var bytes = 0L
        private fun account(n: Int): Int {
            if (n > 0) bytes += n
            if (bytes > maxBytes) throw CatalogLimitExceeded("Xtream catalog exceeds transfer limit")
            return n
        }
        override fun read(): Int {
            val value = `in`.read()
            if (value >= 0) account(1)
            return value
        }
        override fun read(b: ByteArray, off: Int, len: Int): Int =
            account(`in`.read(b, off, len))
    }

    private fun string(reader: JsonReader): String = when (reader.peek()) {
        JsonToken.STRING, JsonToken.NUMBER -> reader.nextString()
        else -> { reader.skipValue(); "" }
    }

    /** Search pages do not populate the general catalogue cache and never retry a refused request. */
    fun search(url: String, movie: Boolean, query: String, checkpoint: () -> Unit): XtreamSearchSession.Page {
        val request = Request.Builder().url(url).header("User-Agent", Http.UA).build()
        val call = Http.client.newCall(request)
        call.timeout().timeout(8, TimeUnit.SECONDS)
        return call.execute().use { response ->
            if (response.code in setOf(401, 403, 429)) throw XtreamSearchSession.Refused()
            if (!response.isSuccessful) throw IOException("Xtream search unavailable")
            val body = response.body ?: throw IOException("Empty Xtream search")
            var limited = false
            val items = body.byteStream().use {
                parse(it, movie, readLimit = XtreamSearchSession.CATEGORY_HITS + 1,
                    matches = { name -> XtreamSearchSession.matches(name, query) },
                    scanLimit = 20_000, checkpoint = checkpoint, onScanLimit = { limited = true })
            }
            XtreamSearchSession.Page(items.take(XtreamSearchSession.CATEGORY_HITS),
                limited || items.size > XtreamSearchSession.CATEGORY_HITS)
        }
    }

    internal fun parse(input: InputStream, movie: Boolean, cached: Boolean = false, readLimit: Int? = null,
                       matches: ((String) -> Boolean)? = null, scanLimit: Int? = null,
                       checkpoint: () -> Unit = {}, onScanLimit: () -> Unit = {}): List<MetaItem> {
        val result = ArrayList<MetaItem>()
        val seen = HashSet<String>()
        var scanned = 0
        JsonReader(InputStreamReader(Bounded(input, if (readLimit == null) MAX_BODY else 12L * 1024 * 1024), Charsets.UTF_8)).use { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                if (scanLimit != null && scanned >= scanLimit) { onScanLimit(); return result }
                if (matches != null) { checkpoint(); scanned++ }
                if (reader.peek() != JsonToken.BEGIN_OBJECT) { reader.skipValue(); continue }
                var id = ""
                var name = ""
                var poster = ""
                var background = ""
                var description = ""
                var rating = ""
                var info = ""
                var extension = "mp4"
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        if (cached) "id" else if (movie) "stream_id" else "series_id" -> id = string(reader)
                        "name" -> name = string(reader)
                        if (cached) "poster" else if (movie) "stream_icon" else "cover" -> poster = string(reader)
                        "container_extension" -> extension = string(reader).ifBlank { "mp4" }
                        "rating" -> rating = string(reader)
                        "info" -> if (cached) info = string(reader) else reader.skipValue()
                        "plot", "description" -> description = string(reader).take(4096)
                        "background" -> if (cached) background = string(reader) else reader.skipValue()
                        "backdrop_path" -> {
                            if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                                reader.beginArray()
                                if (reader.hasNext()) background = string(reader)
                                while (reader.hasNext()) reader.skipValue()
                                reader.endArray()
                            } else reader.skipValue()
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                val itemId = if (cached) id else if (movie) "xtv:$id:$extension" else "xts:$id"
                if (!validItemId(itemId, movie) || name.isBlank() || (matches != null && !matches(name)) || !seen.add(itemId)) continue
                if (result.size >= MAX_ITEMS) throw CatalogLimitExceeded("Xtream catalog exceeds item safety limit")
                if (!cached) {
                    val score = rating.toDoubleOrNull()
                    if (score != null && score > 0 && score <= 10) info = "Avaliação $rating"
                }
                result.add(MetaItem(itemId, if (movie) "movie" else "series", name.trim().take(512),
                    artwork(poster), artwork(background), description.take(4096), info.take(128)))
                if (readLimit != null && result.size >= readLimit) return result
            }
            reader.endArray()
            if (reader.peek() != JsonToken.END_DOCUMENT) throw IOException("Unexpected Xtream response")
        }
        return result
    }
}
