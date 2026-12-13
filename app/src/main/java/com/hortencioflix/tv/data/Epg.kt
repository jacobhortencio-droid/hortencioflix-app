package com.hortencioflix.tv.data

import android.util.Xml
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.time.DateTimeException
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import java.util.zip.GZIPInputStream

/** Guia de programação (XMLTV): «Agora» e «A seguir» por canal. */
object Epg {
    data class Prog(val start: Long, val end: Long, val title: String, val desc: String = "")

    internal class GuideRequest(val url: String)
    private data class Guide(val programmes: Map<String, List<Prog>>, val names: Map<String, String>, val loadedAt: Long)
    private data class Selection(val request: GuideRequest, val guide: Guide?)
    @Volatile private var active = Selection(GuideRequest(""), null)

    private val timestamp = Regex("([0-9]{12}(?:[0-9]{2})?)(?:\\s*([+-][0-9]{2}:?[0-9]{2}|UTC|GMT|BST|Z))?")
    private val dateFormat = DateTimeFormatter.ofPattern("uuuuMMddHHmmss", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT)

    val isLoaded: Boolean get() = active.guide?.programmes?.isNotEmpty() == true

    /** Uma resposta anterior não pode substituir a seleção atual, mesmo ao reabrir o mesmo URL. */
    @Synchronized
    internal fun select(url: String): GuideRequest {
        val selection = active
        return GuideRequest(url).also { request ->
            active = Selection(request, selection.guide.takeIf { selection.request.url == url })
        }
    }

    fun norm(s: String): String = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("\\b(hd|fhd|uhd|4k|sd|h265|hevc|\\(backup\\))\\b"), "")
        .replace(Regex("[^a-z0-9]"), "")

    internal fun parseTime(value: String): Long? {
        val match = timestamp.matchEntire(value.trim()) ?: return null
        val (digits, suffix) = match.destructured
        return try {
            val offset = when (suffix) {
                "", "UTC", "GMT", "Z" -> ZoneOffset.UTC
                "BST" -> ZoneOffset.ofHours(1)
                else -> ZoneOffset.of(suffix)
            }
            LocalDateTime.parse(digits.padEnd(14, '0'), dateFormat).toInstant(offset).toEpochMilli()
        } catch (_: DateTimeException) {
            null
        }
    }

    /** Descarrega e lê o XMLTV. Bloqueante (chamar em Dispatchers.IO). */
    internal fun load(request: GuideRequest, headers: Map<String, String> = emptyMap()): Boolean {
        val selection = active
        if (request.url.isEmpty() || selection.request !== request) return false
        val now = System.currentTimeMillis()
        if (selection.guide?.let { now - it.loadedAt in 0L until 60 * 60_000L } == true) return true
        return try {
            val rb = Request.Builder().url(request.url).header("User-Agent", "Hortencioflix-Android/1.0")
            for ((k, v) in headers) rb.header(k, v)
            val guide = Http.client.newCall(rb.build()).execute().use { r ->
                if (!r.isSuccessful) return false
                val body = r.body ?: return false
                var input: InputStream = BufferedInputStream(body.byteStream())
                input.mark(2)
                val b1 = input.read(); val b2 = input.read()
                input.reset()
                if (b1 == 0x1f && b2 == 0x8b) input = GZIPInputStream(input)
                input.use { parse(it, now) }
            }
            synchronized(this) {
                if (active.request !== request || guide.programmes.isEmpty()) return false
                active = Selection(request, guide)
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun parse(input: InputStream, now: Long): Guide {
        val from = now - 3 * 3600_000L
        val to = now + 14 * 3600_000L
        val tmp = HashMap<String, ArrayList<Prog>>()
        val names = HashMap<String, String>()
        val p = Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(input, null)
        var curChannel = ""
        var progChannel = ""
        var start = 0L
        var stop = 0L
        var title = ""
        var description = ""
        var validProgramme = false
        while (p.next() != XmlPullParser.END_DOCUMENT) {
            if (p.eventType == XmlPullParser.START_TAG) {
                if (p.depth == 1 && p.name != "tv") throw IllegalArgumentException("Guia XMLTV inválido")
                when (p.name) {
                    "channel" -> if (p.depth == 2) curChannel = p.getAttributeValue(null, "id").orEmpty()
                    "display-name" -> if (p.depth == 3 && curChannel.isNotEmpty()) {
                        val n = norm(p.nextText() ?: "")
                        if (n.isNotEmpty()) names.putIfAbsent(n, curChannel.lowercase())
                    }
                    "programme" -> if (p.depth == 2) {
                        progChannel = (p.getAttributeValue(null, "channel") ?: "").lowercase()
                        title = ""
                        description = ""
                        val parsedStart = parseTime(p.getAttributeValue(null, "start").orEmpty())
                        val parsedStop = parseTime(p.getAttributeValue(null, "stop").orEmpty())
                        validProgramme = progChannel.isNotEmpty() && parsedStart != null && parsedStop != null &&
                            parsedStop > parsedStart && parsedStop > from && parsedStart < to
                        start = parsedStart ?: 0L
                        stop = parsedStop ?: 0L
                    }
                    "title" -> if (p.depth == 3 && validProgramme && title.isEmpty()) {
                        title = p.nextText().orEmpty().trim()
                    }
                    "desc" -> if (p.depth == 3 && validProgramme && description.isEmpty()) {
                        description = p.nextText().orEmpty().trim().take(400)
                    }
                }
            } else if (p.eventType == XmlPullParser.END_TAG && p.depth == 2) {
                when (p.name) {
                    "channel" -> curChannel = ""
                    "programme" -> {
                        if (validProgramme && title.isNotEmpty()) {
                            tmp.getOrPut(progChannel) { ArrayList() }.add(Prog(start, stop, title, description))
                        }
                        validProgramme = false
                    }
                }
            }
        }
        return Guide(tmp.mapValues { (_, entries) -> entries.sortedBy { it.start } }, names, now)
    }

    private fun progs(ch: Channel): List<Prog>? {
        val guide = active.guide ?: return null
        if (ch.tvgId.isNotEmpty()) guide.programmes[ch.tvgId.lowercase()]?.let { return it }
        val id = guide.names[norm(ch.name)] ?: return null
        return guide.programmes[id]
    }

    /** Programas de um canal que tocam entre «from» e «to» (para a grelha). */
    fun between(ch: Channel, from: Long, to: Long): List<Prog> = progs(ch)?.filter { it.end > from && it.start < to } ?: emptyList()

    fun hasGuide(ch: Channel): Boolean = progs(ch)?.isNotEmpty() == true

    /** (agora, a seguir) para um canal. */
    fun nowNext(ch: Channel): Pair<Prog?, Prog?> {
        return nowNext(progs(ch).orEmpty(), System.currentTimeMillis())
    }

    internal fun nowNext(programmes: List<Prog>, time: Long): Pair<Prog?, Prog?> =
        programmes.firstOrNull { it.start <= time && it.end > time } to programmes.firstOrNull { it.start > time }

    fun hhmm(ms: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(ms))

    /** Prefer XMLTV, filling missing current/next entries from a valid short account guide. */
    fun liveNowNext(ch: Channel): Pair<Prog?, Prog?> {
        val xml = nowNext(ch)
        if (xml.first != null && xml.second != null) return xml
        val short = XtreamNow.cachedNowNext(ch.url)
        return (xml.first ?: short.first) to (xml.second ?: short.second)
    }

    fun describe(ch: Channel): String {
        val (now, next) = liveNowNext(ch)
        val parts = ArrayList<String>()
        if (now != null) parts.add("▶ ${now.title} · até ${hhmm(now.end)}")
        if (next != null) parts.add("A seguir: ${next.title} · ${hhmm(next.start)}")
        return parts.joinToString("\n")
    }
}
