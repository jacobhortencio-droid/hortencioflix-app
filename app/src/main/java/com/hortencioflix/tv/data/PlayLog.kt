package com.hortencioflix.tv.data

import org.json.JSONArray
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registo das últimas tentativas de reprodução (fonte, resultado, erro) — visível no Diagnóstico. */
object PlayLog {
    private const val KEY = "playLog"

    fun add(msg: String) {
        try {
            val t = SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(Date())
            val old = Prefs.array(KEY)
            val out = JSONArray().put("$t  ${redactPlaybackAddresses(msg).take(240)}")
            for (i in 0 until minOf(old.length(), 39)) out.put(old.optString(i))
            Prefs.putArray(KEY, out)
        } catch (e: Exception) {
        }
    }

    fun lines(): List<String> {
        val a = Prefs.array(KEY)
        return (0 until a.length()).map { redactPlaybackAddresses(a.optString(it)) }
    }

    /** Nome curto da fonte para o registo. */
    fun label(s: StreamItem?): String =
        if (s == null) "?" else "${redactPlaybackAddresses(s.name.lineSequence().firstOrNull().orEmpty()).take(40)} · ${SourcePicker.qualityLabel(s.quality)} · ${playbackDiagnosticHost(s.url)}"
}

private val playbackAddresses = Regex("""\b(?:(?:https?|rtsps?|rtmps?|ftp|smb|file)://|magnet:\?)[^\s<>"']+""", RegexOption.IGNORE_CASE)

internal fun redactPlaybackAddresses(message: String): String = playbackAddresses.replace(message) { address ->
    playbackDiagnosticHost(address.value)
}

internal fun playbackDiagnosticHost(address: String): String =
    runCatching { URI(address).host }.getOrNull().orEmpty().ifEmpty { "origem protegida" }
