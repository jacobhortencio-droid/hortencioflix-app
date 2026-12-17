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
    private val quietScheduled = AtomicBoolean()
    @Volatile private var quietRetryAt = 0L
    // Do not exhaust the Roku PIN attempt budget through background sync.
    // Explicit sync remains available after correcting the code.
    private data class Pairing(val host: String, val code: String)
    @Volatile private var rejectedPairing: Pairing? = null
    @Volatile private var blockedHost: String? = null
    @Volatile private var blockedUntil: Long = 0

    private fun authFailure(status: Int, host: String, code: String): Result? {
        if (status == 409) return Result(false, "Os dados ou o perfil da Roku mudaram durante a sincronização. Seleciona o perfil principal nos dois aparelhos e tenta novamente.")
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
        val pairingState = Prefs.rokuSyncState() ?: return Result(false, "A sincronização Roku requer o perfil Principal em ambos os aparelhos.")
        val host = RokuAddress.host(pairingState.getValue("rokuIp")) ?: return Result(false, "Indica um endereço IPv4 local válido da Roku.")
        val k = pairingState.getValue("rokuSyncCode").trim()
        if (!validCode(k)) return Result(false, "Indica o código de quatro dígitos apresentado na Roku.")
        if (temporarilyBlocked(host)) return Result(false, "A sincronização está temporariamente bloqueada. Aguarda antes de tentar novamente.")
        if (!running.compareAndSet(false, true)) return Result(false, "Já está a sincronizar.")
        try {
            // Creating the household identifier must happen before the compare-and-commit snapshot.
            if (pairingState["cloudSync"] == "1" && pairingState["curatorUrl"].orEmpty().startsWith("https://")) CloudSync.id()
            val initial = Prefs.rokuSyncState() ?: return Result(false, "O perfil mudou. Tenta novamente.")
            if (RokuAddress.host(initial.getValue("rokuIp")) != host || initial.getValue("rokuSyncCode").trim() != k ||
                initial["__profileEpoch"] != pairingState["__profileEpoch"]) return Result(false, "O emparelhamento ou perfil mudou. Tenta novamente.")
            fun localArray(key: String): JSONArray = try {
                JSONArray(initial.getValue(key))
            } catch (_: org.json.JSONException) { JSONArray() }
            val base = "http://$host:8889"
            val remote = try {
                client.newCall(Request.Builder().url("$base/sync.json?k=$k&v=2").build()).execute().use { r ->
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

            if (remote.optInt("v", 1) != 2) return Result(false, "Atualiza a Hortêncioflix na Roku para a versão com sincronização protegida contra conflitos. Os dados não foram alterados.")
            val revision = remote.getString("revision")
            if (Prefs.rokuSyncState() != initial) return Result(false, "Os dados locais mudaram. Tenta novamente.")

            // Vistos: junta os dois lados
            val localWatched = localArray("watched")
            val ids = LinkedHashSet<String>()
            for (i in 0 until localWatched.length()) ids.add(localWatched.optString(i))
            ids.addAll(SyncMerge.rokuToIds(remote.optJSONArray("watched") ?: JSONArray()))
            // Títulos acabados de ver num dos lados não voltam ao «Continuar a ver»
            val finished = HashSet<String>()
            val done = remote.optJSONArray("done") ?: JSONArray()
            for (i in 0 until done.length()) finished.add(done.optString(i))
            for (id in ids) if (!id.contains(':')) finished.add(id)
            val hidden = localArray("hiddenContinue")
            for (i in 0 until hidden.length()) finished.add(hidden.optString(i))

            val localProgress = localArray("progress")
            val remoteProgress = remote.optJSONArray("progress") ?: JSONArray()
            val progress = SyncMerge.progress(localProgress, remoteProgress, finished)
            val supportsXtream = remote.optInt("xtreamHistoryV", 0) == XtreamHistory.VERSION
            val localXtream = localArray(XtreamHistory.KEY)
            val lists = SyncMerge.byUrl(localArray("iptvLists"), remote.optJSONArray("iptvLists") ?: JSONArray(), 15)
            val commonAccounts = XtreamHistory.accounts(localArray("iptvLists")).values.toSet().intersect(
                XtreamHistory.accounts(remote.optJSONArray("iptvLists") ?: JSONArray()).values.toSet()).intersect(
                XtreamHistory.accounts(lists).values.toSet())
            val sharedXtream = if (supportsXtream) XtreamHistory.merge(localXtream, remote.optJSONArray(XtreamHistory.KEY) ?: JSONArray(), commonAccounts) else null
            val mergedXtream = sharedXtream?.let { XtreamHistory.merge(localXtream, it) }
            val favs = SyncMerge.byUrl(localArray("iptvFav"), remote.optJSONArray("iptvFav") ?: JSONArray(), 40)
            // Add-ons adicionados à mão: junta os dois lados (sem repetidos)
            val addons = LinkedHashSet<String>()
            val localAddons = localArray("addons")
            if (initial.getValue("addons").isEmpty()) addons.add(Addons.normalize(Addons.CINEMETA))
            for (i in 0 until localAddons.length()) localAddons.optString(i).takeIf { it.isNotEmpty() }?.let { addons.add(Addons.normalize(it)) }
            remote.optJSONArray("addons")?.let { a -> for (i in 0 until a.length()) a.optString(i).takeIf { it.startsWith("http") }?.let { addons.add(Addons.normalize(it)) } }

            // Envia para a Roku (já junto)
            // Direct IPTV IDs are platform-local. Filter before the 12-item Roku budget,
            // otherwise a recent Android IPTV history could erase unrelated Roku entries.
            val rokuProgress = SyncMerge.progress(localProgress, remoteProgress, finished, 12) { item ->
                !Session.isDirectId(item.optString("m")) && !Session.isDirectId(item.optString("v"))
            }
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
            val body = JSONObject().put("v", 2).put("revision", revision)
                .put("progress", rokuProgress)
                .put("watched", SyncMerge.idsToRoku(ids.filter { it.count { c -> c == ':' } == 2 }.takeLast(2000)))
                .put("iptvLists", lists)
                .put("iptvFav", rokuFavs)
                .put("addons", JSONArray(addons.toList()))
                // Preferências de reprodução: as do telemóvel passam para a Roku
                .put("prefs", JSONObject()
                    .put("subLang", initial.getValue("subLang"))
                    .put("dubPref", initial.getValue("dubPref"))
                    .put("rangePref", initial.getValue("rangePref"))
                    // servidor de fontes curadas (vazio = desligado na Roku também)
                    .put("curatorUrl", initial.getValue("curatorUrl"))
                    .put("curatorOn", initial.getValue("curatorOn"))
                    .put("tmdbKey", initial.getValue("tmdbKey"))
                    .put("cloudSyncId", if (initial["cloudSync"] == "1" && initial.getValue("curatorUrl").startsWith("https://")) initial.getValue("cloudSyncId") else "")
                    .put("iptvUa", iptvUa))
            if (sharedXtream != null) body.put("xtreamHistoryV", XtreamHistory.VERSION).put(XtreamHistory.KEY, sharedXtream)
            if (Prefs.rokuSyncState() != initial) return Result(false, "Os dados locais mudaram. Tenta novamente.")
            val ok = try {
                client.newCall(Request.Builder().url("$base/sync?k=$k&v=2")
                    .post(SyncMerge.asciiJson(body).toRequestBody("application/json".toMediaType())).build())
                    .execute().use { response ->
                        authFailure(response.code, host, k)?.let { return it }
                        if (!response.isSuccessful) return Result(false, "A Roku recusou os dados (" + response.code + ").")
                        val reply = response.body?.byteStream()?.readBounded(8192)?.toString(Charsets.UTF_8).orEmpty()
                        accepted(reply, revision) && (!supportsXtream || JSONObject(reply).optInt("xtreamHistoryV") == XtreamHistory.VERSION)
                    }
            } catch (e: Exception) { false }
            if (!ok) return Result(false, "A Roku não aceitou os dados. Tenta de novo.")
            if (!Prefs.applyRokuSync(initial, JSONArray(ids.toList().takeLast(4000)), progress, lists, favs, JSONArray(addons.toList()), mergedXtream))
                return Result(false, "A Roku aceitou os dados, mas o Android mudou ou não conseguiu gravá-los. Tenta novamente.")
            rejectedPairing = null
            blockedHost = null
            val xtreamStatus = if (supportsXtream) "${sharedXtream?.length() ?: 0} registos Xtream partilhados" else "histórico Xtream indisponível nesta versão da Roku"
            return Result(true, "Sincronizado: $xtreamStatus, ${rokuProgress.length()} títulos compatíveis enviados à Roku, ${ids.size} vistos, ${lists.length()} listas IPTV, ${favs.length()} favoritos, ${addons.size} add-ons e as preferências de legendas, áudio e imagem.")
        } finally {
            running.set(false)
        }
    }

    internal fun parseSnapshot(text: String): JSONObject? = try {
        JSONObject(text).takeIf { data ->
            (!data.has("app") || data.optString("app") == "hortencioflix-roku") &&
                (!data.has("v") || data.optInt("v") in 1..2) &&
                (data.optInt("v", 1) != 2 || (data.optString("profile") == "main" && validRevision(data.optString("revision")))) &&
                (!data.has("ok") || data.opt("ok") == true) &&
                data.optJSONArray("progress") != null && data.optJSONArray("watched") != null &&
                (!data.has("xtreamHistoryV") || (data.opt("xtreamHistoryV") is Number &&
                    data.optInt("xtreamHistoryV") == XtreamHistory.VERSION &&
                    (data.optJSONArray(XtreamHistory.KEY)?.let { XtreamHistory.validSnapshot(it, System.currentTimeMillis() / 1000) } == true)))
        }
    } catch (_: org.json.JSONException) { null }

    private fun validRevision(value: String): Boolean =
        value.length in 3..64 && value.all { it in '0'..'9' || it == '-' }

    internal fun accepted(text: String, revision: String): Boolean = try {
        val reply = JSONObject(text)
        validRevision(revision) && reply.opt("ok") == true && reply.optInt("v") == 2 && reply.optString("revision") == revision
    } catch (_: org.json.JSONException) { false }

    /** Em segundo plano, sem avisos (ao abrir a app e ao acabar de ver algo). */
    fun syncQuietly() {
        if (!configured || Prefs.profileId != "main" || Prefs.isKids) return
        if (android.os.SystemClock.elapsedRealtime() < quietRetryAt) return
        val host = RokuAddress.host(Prefs.str("rokuIp")) ?: return
        val code = Prefs.str("rokuSyncCode").trim()
        if (rejectedPairing == Pairing(host, code) || temporarilyBlocked(host)) return
        if (!quietScheduled.compareAndSet(false, true)) return
        Thread {
            try {
                if (rejectedPairing != Pairing(host, code) && !temporarilyBlocked(host)) {
                    val result = sync()
                    if (!result.ok) quietRetryAt = android.os.SystemClock.elapsedRealtime() + 30_000L
                }
            } catch (_: Exception) {
                quietRetryAt = android.os.SystemClock.elapsedRealtime() + 30_000L
            } finally { quietScheduled.set(false) }
        }.start()
    }
}
