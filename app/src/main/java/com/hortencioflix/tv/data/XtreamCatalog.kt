package com.hortencioflix.tv.data

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.security.MessageDigest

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

    fun load(url: String, movie: Boolean, force: Boolean = false): List<MetaItem> {
        val digest = key(url)
        val dir = File(Prefs.app.cacheDir, "xtream-catalog-v1")
        val file = File(dir, "$digest.json")
        return synchronized(locks[(digest.hashCode() and Int.MAX_VALUE) % locks.size]) {
            if (!force) readCache(file, movie, TTL)?.let { return@synchronized it }
            val request = Request.Builder().url(url).header("User-Agent", Http.UA).build()
            // Only connection/transfer failures and temporary server errors may use stale data.
            // Authentication and other permanent HTTP errors must remain visible.
            val items = try {
                Http.client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        if (response.code == 408 || response.code == 429 || response.code in 500..599)
                            throw IOException("Xtream temporarily unavailable")
                        throw PermanentHttpFailure(response.code)
                    }
                    val body = response.body ?: throw IOException("Empty Xtream response")
                    body.byteStream().use { parse(it, movie, cached = false) }
                }
            } catch (failure: IOException) {
                if (Thread.currentThread().isInterrupted || force || failure is CatalogLimitExceeded) throw failure
                return@synchronized readCache(file, movie, OFFLINE_TTL) ?: throw failure
            }
            synchronized(diskLock) {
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

    private class CatalogLimitExceeded(message: String) : IOException(message)

    private class PermanentHttpFailure(code: Int) : IllegalStateException("Xtream HTTP $code")

    private fun readCache(file: File, movie: Boolean, maxAge: Long): List<MetaItem>? = synchronized(diskLock) {
        val age = System.currentTimeMillis() - file.lastModified()
        if (!file.isFile || file.length() !in 1..MAX_FILE || age !in 0..maxAge) return@synchronized null
        try {
            file.inputStream().use { parse(it, movie, cached = true) }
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

    private class Bounded(input: InputStream) : FilterInputStream(input) {
        private var bytes = 0L
        private fun account(n: Int): Int {
            if (n > 0) bytes += n
            if (bytes > MAX_BODY) throw CatalogLimitExceeded("Xtream catalog exceeds transfer limit")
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

    internal fun parse(input: InputStream, movie: Boolean, cached: Boolean = false): List<MetaItem> {
        val result = ArrayList<MetaItem>()
        val seen = HashSet<String>()
        JsonReader(InputStreamReader(Bounded(input), Charsets.UTF_8)).use { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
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
                if (!validItemId(itemId, movie) || name.isBlank() || !seen.add(itemId)) continue
                if (result.size >= MAX_ITEMS) throw CatalogLimitExceeded("Xtream catalog exceeds item safety limit")
                if (!cached) {
                    val score = rating.toDoubleOrNull()
                    if (score != null && score > 0 && score <= 10) info = "Avaliação $rating"
                }
                result.add(MetaItem(itemId, if (movie) "movie" else "series", name.trim().take(512),
                    artwork(poster), artwork(background), description.take(4096), info.take(128)))
            }
            reader.endArray()
            if (reader.peek() != JsonToken.END_DOCUMENT) throw IOException("Unexpected Xtream response")
        }
        return result
    }
}
