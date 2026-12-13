package com.hortencioflix.tv.data

import java.util.Locale

private const val TIMESTAMP = "(?:[0-9]{1,6}:)?[0-5][0-9]:[0-5][0-9][,.][0-9]{3}"
private val cueTiming = Regex("^([ \\t]*)($TIMESTAMP)([ \\t]+-->[ \\t]+)($TIMESTAMP)(?=[ \\t\\r]|$)", RegexOption.MULTILINE)
private val timestampSeparators = Regex("[:,.]")

internal fun subtitleUrlIsVtt(url: String): Boolean {
    val path = url.substringBefore('?').substringBefore('#')
    return when {
        path.endsWith(".vtt", ignoreCase = true) -> true
        path.endsWith(".srt", ignoreCase = true) -> false
        else -> url.contains(".vtt", ignoreCase = true)
    }
}

/** Shift SRT and WebVTT cue timing lines, leaving the body and cue settings intact. */
internal fun shiftSubtitleCues(text: String, delayMs: Long): String = cueTiming.replace(text) { cue ->
    val (indent, start, arrow, end) = cue.destructured
    indent + shiftTimestamp(start, delayMs) + arrow + shiftTimestamp(end, delayMs)
}

private fun shiftTimestamp(timestamp: String, delayMs: Long): String {
    val parts = timestamp.split(timestampSeparators).map(String::toLong)
    val hours = if (parts.size == 4) parts[0] else 0L
    val minutes = parts[parts.size - 3]
    val seconds = parts[parts.size - 2]
    val ms = (((hours * 60 + minutes) * 60 + seconds) * 1000 + parts.last() + delayMs).coerceAtLeast(0)
    val separator = if (',' in timestamp) ',' else '.'
    return String.format(Locale.ROOT, "%02d:%02d:%02d%c%03d", ms / 3600000, ms / 60000 % 60, ms / 1000 % 60, separator, ms % 1000)
}
