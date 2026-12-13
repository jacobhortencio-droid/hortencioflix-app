package com.hortencioflix.tv.data

import okio.ByteString.Companion.decodeBase64
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** Normalization for the short Xtream guide; never guesses timestamps or provider time zones. */
internal object XtreamGuide {
    const val MAX_BODY_BYTES = 256 * 1024
    private const val MAX_LISTINGS = 256
    private const val MAX_PROGRAMMES = 8
    private const val MAX_EPOCH_SECONDS = 4102444800L // 2100-01-01
    private val base64 = Regex("[A-Za-z0-9+/]+={0,2}")
    private val digits = Regex("[0-9]{1,10}")

    internal fun epoch(value: Any?): Long? {
        val text = when (value) {
            is String -> value.trim()
            is Number -> value.toString()
            else -> return null
        }
        if (!digits.matches(text)) return null
        return text.toLongOrNull()?.takeIf { it in 1..MAX_EPOCH_SECONDS }?.times(1000L)
    }

    /** Some servers return plain text instead of base64. Reject malformed UTF-8/control bytes. */
    internal fun text(value: Any?, limit: Int): String {
        val raw = (value as? String)?.trim()?.takeIf { it.length <= 8192 } ?: return ""
        val decoded = if (base64.matches(raw)) {
            try {
                raw.decodeBase64()?.takeIf { it.base64().trimEnd('=') == raw.trimEnd('=') }?.let {
                    Charsets.UTF_8.newDecoder()
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .decode(ByteBuffer.wrap(it.toByteArray())).toString()
                }
            } catch (_: Exception) { null }
        } else null
        fun clean(s: String): String? = s.trim().takeIf { t ->
            t.isNotEmpty() && t.none { c -> c.isISOControl() && c !in listOf('\n', '\r', '\t') }
        }
        return (decoded?.let(::clean) ?: clean(raw)).orEmpty().take(limit)
    }

    /** null = malformed response; an empty list = a valid response with no usable programme. */
    internal fun parse(root: JSONObject, now: Long): List<Epg.Prog>? {
        val rows = root.optJSONArray("epg_listings") ?: return null
        if (rows.length() > MAX_LISTINGS) return null
        val items = ArrayList<Epg.Prog>()
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val start = epoch(row.opt("start_timestamp")) ?: continue
            val end = epoch(row.opt("stop_timestamp")) ?: continue
            if (end <= start || end <= now) continue
            val title = text(row.opt("title"), 512)
            if (title.isEmpty()) continue
            items.add(Epg.Prog(start, end, title, text(row.opt("description"), 400)))
        }
        return items.distinctBy { Triple(it.start, it.end, it.title) }
            .sortedWith(compareBy<Epg.Prog> { it.start }.thenBy { it.end }.thenBy { it.title })
            .take(MAX_PROGRAMMES)
    }
}
