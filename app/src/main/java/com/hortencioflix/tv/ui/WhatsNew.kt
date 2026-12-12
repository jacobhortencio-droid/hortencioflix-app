package com.hortencioflix.tv.ui

import android.app.Activity
import com.hortencioflix.tv.BuildConfig
import com.hortencioflix.tv.data.Prefs
import org.json.JSONArray

/** «O que há de novo» — aparece uma vez depois de cada atualização. */
object WhatsNew {
    private data class Entry(val code: Int, val version: String, val changes: List<String>) {
        fun text() = version + "\n" + changes.joinToString("\n") { "•  $it" }
    }

    private fun notes(a: Activity, name: String) =
        a.assets.open(name).bufferedReader().use { JSONArray(it.readText()) }

    private fun JSONArray.strings() = (0 until length()).map(::getString)

    private fun entries(a: Activity): List<Entry> {
        val data = notes(a, "history.json")
        return (0 until data.length()).mapNotNull { index ->
            val item = data.getJSONObject(index)
            val code = item.getInt("versionCode")
            val channel = item.getString("channel")
            val visible = BuildConfig.DEBUG ||
                (code <= BuildConfig.VERSION_CODE && (channel == "stable" || channel == BuildConfig.UPDATE_CHANNEL))
            if (!visible) return@mapNotNull null
            Entry(code, item.getString("version"), item.getJSONArray("changes").strings())
        }.sortedByDescending { it.code }
    }

    fun show(a: Activity) {
        val history = entries(a)
        val labels = history.map { entry ->
            if (entry.code == BuildConfig.VERSION_CODE) "${entry.version} · instalada" else entry.version
        } + "Arquivo anterior"
        a.dialog().setTitle("Histórico de versões")
            .setPositiveButton("Fechar", null)
            .setItems(labels.toTypedArray()) { _, index ->
                val entry = history.getOrNull(index)
                val changes = entry?.changes ?: notes(a, "history-archive.json").strings()
                a.dialog().setTitle(labels[index])
                    .setMessage(if (changes.isEmpty()) "Sem notas individuais preservadas para esta versão."
                        else changes.joinToString("\n\n") { "•  $it" })
                    .setNeutralButton("Versões") { _, _ -> show(a) }
                    .setPositiveButton("Fechar", null)
                    .show()
            }
            .show()
    }

    fun maybeShow(a: Activity) {
        if (BuildConfig.DEBUG) return
        val last = Prefs.str("seenVersion", "0").toIntOrNull() ?: 0
        val cur = BuildConfig.VERSION_CODE
        if (last >= cur) return
        Prefs.put("seenVersion", cur.toString())
        if (last == 0) return
        val changes = entries(a).filter { it.code > last && it.changes.isNotEmpty() }
        if (changes.isEmpty()) return
        a.window.decorView.postDelayed({
            if (a.isFinishing) return@postDelayed
            a.dialog().setTitle("Novidades da versão ${BuildConfig.VERSION_NAME}")
                .setMessage(changes.joinToString("\n\n", transform = Entry::text))
                .setPositiveButton("Fixe!", null)
                .show()
        }, 1600)
    }
}
