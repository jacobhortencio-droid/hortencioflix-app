package com.hortencioflix.tv.ui

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.Channel
import com.hortencioflix.tv.data.FileName
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.Session
import com.hortencioflix.tv.data.StreamItem
import com.hortencioflix.tv.data.SubFinder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.security.MessageDigest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/** Filmes e séries que vêm de uma lista IPTV: abrem como filme (com retoma, barra de tempo) e procuram legendas por conta própria. */
object IptvVod {
    private val videoExt = Regex("\\.(mp4|mkv|avi|mov|m4v|wmv|webm)(\\?.*)?$", RegexOption.IGNORE_CASE)

    fun isVod(ch: Channel): Boolean {
        val u = ch.url.toHttpUrlOrNull() ?: return false
        return u.pathSegments.any { it.equals("movie", true) || it.equals("series", true) } ||
            videoExt.containsMatchIn(u.encodedPath)
    }

    private fun idFor(url: String) = "iptv:" + MessageDigest.getInstance("SHA-256")
        .digest(url.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 255) }

    /** Procura legendas (máx. 7 s) e abre o leitor. [busy] mostra/esconde um indicador no ecrã de origem. */
    fun open(a: FragmentActivity, ch: Channel, busy: (Boolean) -> Unit = {}) {
        openInternal(a, ch, idFor(ch.url), busy)
    }

    private fun openInternal(a: FragmentActivity, ch: Channel, id: String, busy: (Boolean) -> Unit) {
        if (Prefs.isKids || !isVod(ch)) {
            a.toast("Conteúdo IPTV indisponível neste perfil ou ligação inválida.")
            return
        }
        val profile = Prefs.profileId
        busy(true)
        a.lifecycleScope.launch {
            try {
            val p = FileName.parse(ch.name)
            val segments = ch.url.toHttpUrlOrNull()?.pathSegments.orEmpty()
            val hint = when {
                segments.any { it.equals("series", true) } -> "series"
                segments.any { it.equals("movie", true) } -> "movie"
                else -> null
            }
            val found = withContext(Dispatchers.IO) {
                try { withTimeoutOrNull(7000) { SubFinder.find(ch.name, hint) } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { null }
            }
            if (a.isFinishing || a.isDestroyed || Prefs.isKids || Prefs.profileId != profile) return@launch
            val type = found?.type ?: hint ?: if (p?.season != null) "series" else "movie"
            val epLabel = if (type == "series" && p?.season != null) "  ·  T${p.season} E${p.episode}" else ""
            val meta = MetaItem(id, type, (found?.title ?: p?.title ?: ch.name) + epLabel, found?.poster?.ifEmpty { ch.logo } ?: ch.logo)
            Prefs.put("iptvVod:$id", JSONObject().put("url", ch.url).put("name", ch.name).put("logo", ch.logo).put("group", ch.group).toString())
            val stream = StreamItem("IPTV", "", ch.name, ch.url, ch.name, emptyMap(), Addons.quality(ch.name), true, false)
            val subs = found?.subs ?: emptyList()
            Session.vod(meta, id, listOf(stream), 0, subs, emptyList(), Prefs.resumeFor(id, id))
            if (found != null && subs.isEmpty()) a.toast("Não encontrei legendas para «${found.title}».")
            PlayerActivity.start(a)
            } finally {
                busy(false)
            }
        }
    }

    /** «Continuar a ver» de um filme IPTV: volta a abrir a mesma ligação. Devolve false se já não existe. */
    fun resume(a: FragmentActivity, m: MetaItem): Boolean {
        if (Prefs.isKids || !m.id.startsWith("iptv:")) return false
        val raw = Prefs.str("iptvVod:${m.id}")
        if (raw.isEmpty()) return false
        val o = try { JSONObject(raw) } catch (e: Exception) { return false }
        val ch = Channel(o.optString("name"), o.optString("logo"), o.optString("url"), o.optString("group"))
        if (!isVod(ch)) return false
        val legacy = "iptv:" + Integer.toHexString(ch.url.hashCode())
        if (m.id != idFor(ch.url) && m.id != legacy) return false
        openInternal(a, ch, m.id) {}
        return true
    }
}
