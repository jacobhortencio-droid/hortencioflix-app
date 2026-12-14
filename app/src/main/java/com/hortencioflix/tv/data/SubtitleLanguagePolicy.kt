package com.hortencioflix.tv.data

import java.util.Locale

/** Preferred variants trigger recovery; neutral/secondary languages remain playable alternatives. */
internal object SubtitleLanguagePolicy {
    fun normalize(code: String) = code.trim().lowercase(Locale.ROOT).replace('_', '-')

    fun preferred(pref: String): List<String> = when (normalize(pref)) {
        "por", "pt" -> listOf("por", "pt", "pt-pt", "pob", "pt-br")
        "pt-pt" -> listOf("pt-pt")
        "pt-br", "pob" -> listOf("pt-br", "pob")
        "eng", "en" -> listOf("eng", "en")
        "spa", "es" -> listOf("spa", "es", "spn")
        "fre", "fr" -> listOf("fre", "fra", "fr")
        else -> emptyList()
    }

    fun ranking(pref: String): List<String> {
        val target = preferred(pref)
        val neutral = if (normalize(pref) in setOf("pt-pt", "pt-br", "pob")) listOf("por", "pt") else emptyList()
        return (target + neutral + listOf("eng", "en")).distinct()
    }

    fun needsFallback(pref: String, available: List<String>, triedFallback: Boolean): Boolean {
        if (triedFallback) return false
        val target = preferred(pref).ifEmpty { ranking(pref) }
        return available.none { normalize(it) in target }
    }
}
