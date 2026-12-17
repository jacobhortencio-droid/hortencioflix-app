package com.hortencioflix.tv.data

import java.io.IOException
import java.text.Normalizer
import java.util.Locale

/** Immutable per-query/account search state. One explicit action issues at most three requests. */
internal object XtreamSearchSession {
    const val BATCH = 3
    const val MAX_HITS = 300
    const val CATEGORY_HITS = 80
    private val marks = Regex("\\p{M}+")
    private val whitespace = Regex("\\s+")
    private val numeric = Regex("[0-9]{1,32}")
    class Refused : IOException("Xtream refused search")
    data class Page(val items: List<MetaItem>, val partial: Boolean)
    data class State(val query: String, val categories: List<String>, val cursor: Int = 0,
                     val covered: Int = 0, val hits: List<MetaItem> = emptyList(),
                     val partial: Boolean = false, val refused: Boolean = false) {
        val canContinue: Boolean get() = !refused && cursor < categories.size && hits.size < MAX_HITS
        val complete: Boolean get() = !refused && !partial && covered == categories.size && categories.isNotEmpty()
    }
    fun normalize(text: String): String = Normalizer.normalize(text.take(512), Normalizer.Form.NFD)
        .replace(marks, "").lowercase(Locale.ROOT).trim()

    fun matches(name: String, normalizedQuery: String): Boolean {
        val value = normalize(name)
        return normalizedQuery.split(whitespace).filter { it.isNotEmpty() }.all(value::contains)
    }

    private fun key(item: MetaItem): String = if (item.type == "movie") item.id.substringBeforeLast(':') else item.id
    fun start(query: String, categories: List<String>, seed: List<MetaItem>): State {
        val q = normalize(query).take(120)
        require(q.length >= 2)
        val plan = categories.filter(numeric::matches).distinct().take(1000)
        val hits = seed.asSequence().filter { matches(it.name, q) }.distinctBy(::key).take(MAX_HITS + 1).toList()
        return State(q, plan, hits = hits.take(MAX_HITS), partial = hits.size > MAX_HITS)
    }

    fun advance(initial: State, checkpoint: () -> Unit, load: (String) -> Page): State {
        var state = initial
        repeat(BATCH) {
            checkpoint()
            if (!state.canContinue) return state
            val page = try {
                load(state.categories[state.cursor])
            } catch (_: Refused) {
                return state.copy(refused = true, partial = true)
            } catch (_: IOException) {
                return state.copy(cursor = state.cursor + 1, partial = true)
            }
            checkpoint()
            val hits = (state.hits + page.items.filter { matches(it.name, state.query) }).distinctBy(::key)
            state = state.copy(cursor = state.cursor + 1, covered = state.covered + if (page.partial) 0 else 1,
                hits = hits.take(MAX_HITS), partial = state.partial || page.partial || hits.size > MAX_HITS)
        }
        return state
    }
}
