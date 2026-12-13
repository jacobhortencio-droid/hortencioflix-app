package com.hortencioflix.tv.data

import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.TimeUnit

/**
 * Sincroniza com a app da Roku pela rede de casa (porta 8889, com o código de 4 dígitos que a Roku mostra
 * em Definições): «Continuar a ver», episódios vistos, listas IPTV e favoritos ficam iguais nos dois.
 */
object RokuSync {
    fun validCode(code: String) = code.length == 4 && code.all { it in '0'..'9' }

    val configured get() = RokuAddress.host(Prefs.str("rokuIp")) != null && validCode(Prefs.str("rokuSyncCode").trim())

    private val lan by lazy {
        RokuConnection.client.newBuilder().readTimeout(8, TimeUnit.SECONDS).callTimeout(12, TimeUnit.SECONDS).build()
    }

    class Result(val ok: Boolean, val message: String)

    private val running = AtomicBoolean()
    // Do not exhaust the Roku PIN attempt budget through background sync.
    // Explicit sync remains available after correcting the code.
    private data class Pairing(val host: String, val code: String)
    @Volatile private var rejectedPairing: Pairing? = null
    @Volatile private var blockedHost: String? = null
    @Volatile private var blockedUntil: Long = 0

    private fun authFailure(status: Int, host: String, code: String): Result? {
        if (status == 403) {
            rejectedPairing = Pairing(host, code)
            return Result(false, "A Roku recusou o código. Confirma o código apresentado na TV. As tentativas automáticas ficam suspensas até uma sincronização bem-sucedida ou alteração do código.")
        }
        if (status == 429) {
            blockedUntil = android.os.SystemClock.elapsedRealtime() + 600_000L
            blockedHost = host
            return Result(false, "A Roku bloqueou temporariamente as tentativas. Aguarda 10 minutos antes de voltar a sincronizar.")
        }
        return null
    }

    private fun temporarilyBlocked(host: String): Boolean =
        blockedHost == host && android.os.SystemClock.elapsedRealtime() < blockedUntil

    fun sync(): Result = sync(lan)

    internal fun sync(client: OkHttpClient): Result {
        val host = RokuAddress.host(Prefs.str("rokuIp")) ?: return Result(false, "Indica um endereço IPv4 local válido da Roku.")
        val k = Prefs.str("rokuSyncCode").trim()
        if (!validCode(k)) return Result(false, "Indica o código de quatro dígitos apresentado na Roku.")
        if (temporarilyBlocked(host)) return Result(false, "A sincronização está temporariamente bloqueada. Aguarda antes de tentar novamente.")
        if (!running.compareAndSet(false, true)) return Result(false, "Já está a sincronizar.")
        try {
            val profile = Prefs.profileId
            val base = "http://$host:8889"
            val remote = try {
                client.newCall(Request.Builder().url("$base/sync.json?k=$k").build()).execute().use { r ->
                    authFailure(r.code, host, k)?.let { return it }
                    if (!r.isSuccessful) return Result(false, "A Roku respondeu ${r.code}.")
                    val data = r.body?.byteStream()?.readBounded(512 * 1024)
                        ?: return Result(false, "A resposta da Roku está vazia ou é demasiado grande.")
                    parseSnapshot(data.toString(Charsets.UTF_8))
                        ?: return Result(false, "A resposta de sincronização da Roku não é reconhecida.")
                }
            } catch (e: Exception) {
                return Result(false, "Não foi possível ligar à Roku. A Hortêncioflix tem de estar aberta na Roku, na mesma rede.")
            }

            // Vistos: junta os dois lados
            val localWatched = Prefs.array("watched")
            val ids = LinkedHashSet<String>()
            for (i in 0 until localWatched.length()) ids.add(localWatched.optString(i))
            ids.addAll(SyncMerge.rokuToIds(remote.optJSONArray("watched") ?: JSONArray()))
            // Títulos acabados de ver num dos lados não voltam ao «Continuar a ver»
            val finished = HashSet<String>()
            val done = remote.optJSONArray("done") ?: JSONArray()
            for (i in 0 until done.length()) finished.add(done.optString(i))
            for (id in ids) if (!id.contains(':')) finished.add(id)
            val hidden = Prefs.array("hiddenContinue")
            for (i in 0 until hidden.length()) finished.add(hidden.optString(i))

            val progress = SyncMerge.progress(Prefs.progressList(), remote.optJSONArray("progress") ?: JSONArray(), finished)
            val lists = SyncMerge.byUrl(Prefs.iptvLists(), remote.optJSONArray("iptvLists") ?: JSONArray(), 15)
            val favs = SyncMerge.byUrl(Prefs.favorites(), remote.optJSONArray("iptvFav") ?: JSONArray(), 40)
            // Add-ons adicionados à mão: junta os dois lados (sem repetidos)
            val addons = LinkedHashSet<String>()
            Prefs.localAddons().forEach { addons.add(Addons.normalize(it)) }
            remote.optJSONArray("addons")?.let { a -> for (i in 0 until a.length()) a.optString(i).takeIf { it.startsWith("http") }?.let { addons.add(Addons.normalize(it)) } }

            // Envia para a Roku (já junto)
            val rokuProgress = JSONArray()
            for (i in 0 until minOf(progress.length(), 12)) rokuProgress.put(progress.get(i))
            val rokuFavs = JSONArray()
            for (i in 0 until minOf(favs.length(), 20)) favs.optJSONObject(i)?.let { f ->
                val logo = f.optString("l")
                rokuFavs.put(JSONObject().put("n", f.optString("n")).put("u", f.optString("u")).put("l", if (logo.length > 110) "" else logo))
            }
            // Identificação (User-Agent) que cada servidor IPTV aceitou aqui: a Roku tenta primeiro essa
            val iptvUa = JSONArray()
            val seenHosts = HashSet<String>()
            for (i in 0 until lists.length()) {
                val u = lists.optJSONObject(i)?.optString("u") ?: continue
                val h = u.substringAfter("://", "").substringBefore('/').lowercase()
                if (h.isEmpty() || !seenHosts.add(h) || iptvUa.length() >= 8) continue
                iptvUa.put(JSONObject().put("h", h).put("ua", IptvLoader.uaFor(u)))
            }
            val body = JSONObject()
                .put("progress", rokuProgress)
                .put("watched", SyncMerge.idsToRoku(ids.filter { it.count { c -> c == ':' } == 2 }.takeLast(2000)))
                .put("iptvLists", lists)
                .put("iptvFav", rokuFavs)
                .put("addons", JSONArray(addons.toList()))
                // Preferências de reprodução: as do telemóvel passam para a Roku
                .put("prefs", JSONObject()
                    .put("subLang", Prefs.subLang)
                    .put("dubPref", Prefs.str("dubPref"))
                    .put("rangePref", Prefs.str("rangePref", "auto"))
                    // servidor de fontes curadas (vazio = desligado na Roku também)
                    .put("curatorUrl", Prefs.str("curatorUrl"))
                    .put("curatorOn", Prefs.str("curatorOn", "1"))
                    .put("tmdbKey", Prefs.str("tmdbKey"))
                    .put("cloudSyncId", if (CloudSync.enabled()) CloudSync.id() else "")
                    .put("iptvUa", iptvUa))
            if (profile != Prefs.profileId) return Result(false, "O perfil mudou durante a sincronização. Tenta novamente.")
            val ok = try {
                client.newCall(Request.Builder().url("$base/sync?k=$k")
                    .post(SyncMerge.asciiJson(body).toRequestBody("application/json".toMediaType())).build())
                    .execute().use { response ->
                        authFailure(response.code, host, k)?.let { return it }
                        response.isSuccessful
                    }
            } catch (e: Exception) { false }
            if (!ok) return Result(false, "A Roku não aceitou os dados. Tenta de novo.")
            if (profile != Prefs.profileId) return Result(false, "O perfil mudou durante a sincronização. Tenta novamente.")
            // Update Android only after Roku accepted the same merged state.
            Prefs.putArray("watched", JSONArray(ids.toList().takeLast(4000)))
            Prefs.putArray("progress", progress)
            Prefs.setIptvLists(lists)
            Prefs.putArray("iptvFav", favs)
            Prefs.setLocalAddons(addons.toList())
            rejectedPairing = null
            blockedHost = null
            Prefs.put("rokuLastSync", System.currentTimeMillis().toString())
            return Result(true, "Sincronizado: ${progress.length()} em «Continuar a ver», ${ids.size} vistos, ${lists.length()} listas IPTV, ${favs.length()} favoritos, ${addons.size} add-ons e as preferências de legendas, áudio e imagem.")
        } finally {
            running.set(false)
        }
    }

    internal fun parseSnapshot(text: String): JSONObject? = try {
        JSONObject(text).takeIf { data ->
            (!data.has("app") || data.optString("app") == "hortencioflix-roku") &&
                (!data.has("v") || data.optInt("v") == 1) &&
                (!data.has("ok") || data.opt("ok") == true) &&
                data.optJSONArray("progress") != null && data.optJSONArray("watched") != null
        }
    } catch (_: org.json.JSONException) { null }

    /** Em segundo plano, sem avisos (ao abrir a app e ao acabar de ver algo). */
    fun syncQuietly() {
        if (!configured) return
        val host = RokuAddress.host(Prefs.str("rokuIp")) ?: return
        val code = Prefs.str("rokuSyncCode").trim()
        if (rejectedPairing == Pairing(host, code) || temporarilyBlocked(host)) return
        Thread {
            try {
                if (rejectedPairing != Pairing(host, code) && !temporarilyBlocked(host)) sync()
            } catch (_: Exception) {}
        }.start()
    }
}
