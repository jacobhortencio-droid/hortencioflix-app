package com.hortencioflix.tv.ui

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.hortencioflix.tv.data.Addons
import com.hortencioflix.tv.data.Channel
import com.hortencioflix.tv.data.FileName
import com.hortencioflix.tv.data.Iptv
import com.hortencioflix.tv.data.M3uCatalog
import com.hortencioflix.tv.data.MetaItem
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.Session
import com.hortencioflix.tv.data.StreamItem
import com.hortencioflix.tv.data.SubFinder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import java.security.MessageDigest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/** Filmes e séries que vêm de uma lista IPTV: abrem como filme (com retoma, barra de tempo) e procuram legendas por conta própria. */
object IptvVod {
    fun isVod(ch: Channel): Boolean = Iptv.vodType(ch) != null

    private fun idFor(url: String) = "iptv:" + MessageDigest.getInstance("SHA-256")
        .digest(url.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 255) }

    /** Procura legendas (máx. 7 s) e abre o leitor. [busy] mostra/esconde um indicador no ecrã de origem. */
    fun open(a: FragmentActivity, ch: Channel, busy: (Boolean) -> Unit = {}) {
        openInternal(a, ch, idFor(ch.url), busy)
    }

    private fun openInternal(a: FragmentActivity, ch: Channel, id: String, busy: (Boolean) -> Unit) {
        val hint = Iptv.vodType(ch)
        if (Prefs.isKids || hint == null || !Addons.allowsVod(hint, "m3u")) {
            a.toast("Conteúdo IPTV indisponível neste perfil ou nas fontes selecionadas.")
            return
        }
        val profile = Prefs.profileId
        busy(true)
        a.lifecycleScope.launch {
            try {
            val p = FileName.parse(ch.name)
            val found = withContext(Dispatchers.IO) {
                try { if (Prefs.subLang == "off") null else withTimeoutOrNull(7000) { SubFinder.find(ch.name, hint) } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { null }
            }
            if (a.isFinishing || a.isDestroyed || Prefs.isKids || Prefs.profileId != profile ||
                !Addons.allowsVod(hint, "m3u") || (id.startsWith("m3u:") && !M3uCatalog.isCurrent(id))) return@launch
            val type = hint
            val epLabel = if (type == "series" && p?.season != null && p.episode != null) "  ·  T${p.season} E${p.episode}" else ""
            val matched = found?.takeIf { it.type == type }
            val meta = MetaItem(id, type, (matched?.title ?: p?.title ?: ch.name) + epLabel, M3uCatalog.safePoster(matched?.poster?.ifEmpty { ch.logo } ?: ch.logo))
            if (!id.startsWith("m3u:")) Prefs.put("iptvVod:$id", JSONObject().put("url", ch.url).put("name", ch.name).put("logo", ch.logo).put("group", ch.group).toString())
            val stream = StreamItem("IPTV", "", ch.name, ch.url, ch.name, emptyMap(), Addons.quality(ch.name), true, false)
            val subs = matched?.subs ?: emptyList()
            Session.vod(meta, id, listOf(stream), 0, subs, emptyList(), Prefs.resumeFor(id, id))
            if (matched != null && subs.isEmpty()) a.toast("Não encontrei legendas para «${matched.title}».")
            PlayerActivity.start(a)
            } finally {
                busy(false)
            }
        }
    }

    /** «Continuar a ver» de um filme IPTV: volta a abrir a mesma ligação. Devolve false se já não existe. */
    fun resume(a: FragmentActivity, m: MetaItem): Boolean {
        if (m.id.startsWith("m3u:")) {
            if (Prefs.isKids || !Addons.allowsVod(m.type, "m3u")) return true
            val profile = Prefs.profileId
            a.lifecycleScope.launch {
                val channel = try { M3uCatalog.resolve(m.id) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { null }
                if (a.isFinishing || a.isDestroyed || Prefs.profileId != profile) return@launch
                if (channel == null) a.toast("Conteúdo indisponível na lista M3U original.")
                else openInternal(a, channel, m.id) {}
            }
            return true
        }
        if (Prefs.isKids || !m.id.startsWith("iptv:")) return false
        val raw = Prefs.str("iptvVod:${m.id}")
        if (raw.isEmpty()) return false
        val o = try { JSONObject(raw) } catch (e: Exception) { return false }
        val ch = Channel(o.optString("name"), o.optString("logo"), o.optString("url"), o.optString("group"))
        val type = Iptv.vodType(ch) ?: return false
        if (!Addons.allowsVod(type, "m3u")) return false
        val legacy = "iptv:" + Integer.toHexString(ch.url.hashCode())
        if (m.id != idFor(ch.url) && m.id != legacy) return false
        openInternal(a, ch, m.id) {}
        return true
    }
}
