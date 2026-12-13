package com.hortencioflix.tv.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.Serializable

/** Contract supplied explicitly per channel by an M3U provider. */
class ProgrammeArchive private constructor(private val days: Int, private val template: String) : Serializable {
    companion object {
        fun fromPlaylist(mode: String, days: String, template: String): ProgrammeArchive? {
            if (!mode.equals("default", ignoreCase = true)) return null
            val retention = days.toIntOrNull()?.takeIf { it > 0 } ?: return null
            if (!template.startsWith("https://", ignoreCase = true) &&
                !template.startsWith("http://", ignoreCase = true)) return null
            if ("{utc}" !in template || ("{duration}" !in template && "{utcend}" !in template)) return null
            val archive = ProgrammeArchive(retention, template)
            return archive.takeIf { it.resolve(1_800_000, 3_600_000) != null }
        }
    }

    fun urlFor(startMs: Long, endMs: Long, nowMs: Long): String? {
        if (startMs <= 0 || endMs <= startMs || endMs > nowMs) return null
        if (nowMs - startMs > days * 86_400_000L) return null
        return resolve(startMs, endMs)
    }

    private fun resolve(startMs: Long, endMs: Long): String? {
        val start = startMs / 1000
        val end = endMs / 1000
        if (end <= start) return null
        val resolved = template.replace("{utc}", start.toString())
            .replace("{utcend}", end.toString())
            .replace("{duration}", (end - start).toString())
        if (resolved.any { it == '{' || it == '}' || it.isISOControl() }) return null
        return resolved.toHttpUrlOrNull()?.toString()
    }
}
