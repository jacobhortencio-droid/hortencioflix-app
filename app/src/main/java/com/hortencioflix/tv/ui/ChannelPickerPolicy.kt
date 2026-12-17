package com.hortencioflix.tv.ui

import java.text.Normalizer
import java.util.Locale

internal object ChannelPickerPolicy {
    private val marks = Regex("\\p{M}+")
    private val spaces = Regex("\\s+")
    fun normalize(value: String): String =
        marks.replace(Normalizer.normalize(value.trim(), Normalizer.Form.NFD), "").lowercase(Locale.ROOT)

    fun tokens(query: String): List<String> = normalize(query.take(100)).split(spaces).filter { it.isNotEmpty() }

    fun matches(name: String, group: String, index: Int, terms: List<String>): Boolean {
        if (terms.isEmpty()) return true
        if (terms.size == 1 && terms[0].all { it in '0'..'9' } &&
            (index + 1).toString().startsWith(terms[0])) return true
        val text = normalize(name + " " + group)
        return terms.all { it in text }
    }
}
