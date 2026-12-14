package com.hortencioflix.tv.data

import java.io.IOException

/** Also used by merged search so an empty aggregate has the same meaning as in a single account. */
internal object XtreamCatalogueFallback {
    internal const val MAX_CATEGORIES = 4
    internal const val MAX_FALLBACK_ITEMS = 20_000

    data class Result<T>(val items: List<T>, val incomplete: Boolean = false)

    fun <T> resolve(
        categoryId: String?,
        categories: () -> List<String>,
        load: (String?, Int?) -> List<T>,
        key: (T) -> String,
        checkpoint: () -> Unit = {}
    ): Result<T> {
        checkpoint()
        val primary = load(categoryId, null)
        if (categoryId != null || primary.isNotEmpty()) return Result(primary)
        checkpoint()
        val ids = try {
            categories().filter { it.isNotBlank() }.distinct()
        } catch (_: IOException) {
            return Result(emptyList(), incomplete = true)
        }
        var incomplete = ids.size > MAX_CATEGORIES
        val items = LinkedHashMap<String, T>()
        for (id in ids.take(MAX_CATEGORIES)) {
            checkpoint()
            if (items.size == MAX_FALLBACK_ITEMS) return Result(items.values.toList(), incomplete = true)
            val page = try {
                load(id, MAX_FALLBACK_ITEMS + 1)
            } catch (_: IOException) {
                incomplete = true
                continue
            }
            for (item in page) {
                val itemKey = key(item)
                if (itemKey in items) continue
                if (items.size == MAX_FALLBACK_ITEMS) return Result(items.values.toList(), incomplete = true)
                items[itemKey] = item
            }
            if (page.size > MAX_FALLBACK_ITEMS) incomplete = true
        }
        return Result(items.values.toList(), incomplete)
    }
}
