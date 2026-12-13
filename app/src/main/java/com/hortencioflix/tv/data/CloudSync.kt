package com.hortencioflix.tv.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Sincronização na nuvem (pelo teu servidor de Fontes curadas): «Continuar a ver», vistos e acabados ficam
 * iguais no telemóvel e na Roku em qualquer rede — sem a Roku ter de estar ligada nem na mesma Wi-Fi.
 * Cada lado envia o que tem e recebe a junção (o mais recente de cada título ganha).
 */
object CloudSync {
    private val client by lazy { Http.client.newBuilder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).callTimeout(20, TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build() }
    @Volatile private var lastAt = 0L
    private val running = AtomicBoolean()

    fun enabled() = Prefs.str("cloudSync", "1") == "1" && Prefs.str("curatorUrl").startsWith("https://")

    /** Código secreto da casa (criado uma vez; passa para a Roku na sincronização local). */
    @Synchronized
    fun id(): String {
        var id = Prefs.str("cloudSyncId")
        if (id.length < 20) {
            val abc = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
            val r = SecureRandom()
            id = (1..28).map { abc[r.nextInt(abc.length)] }.joinToString("")
            Prefs.put("cloudSyncId", id)
        }
        return id
    }

    fun addDone(metaId: String) = Prefs.recordCloudDone(metaId)

    /** Bloqueante (chamar fora da thread principal). force = ignora o intervalo mínimo de 20 s. */
    fun sync(force: Boolean = false): String {
        if (Prefs.cloudSyncState() == null) return "A sincronização na nuvem requer o perfil Principal."
        if (!enabled()) return "Sincronização na nuvem desligada (precisa do servidor de Fontes curadas)."
        if (!running.compareAndSet(false, true)) return "Já sincronizado."
        try {
            if (!force && System.currentTimeMillis() - lastAt < 20_000) return "Já sincronizado."
            id()
            val initial = Prefs.cloudSyncState() ?: return "O perfil mudou. Tenta novamente."
            if (initial["cloudSync"] != "1" || !initial.getValue("curatorUrl").startsWith("https://")) return "Sincronização na nuvem desligada."
            fun localArray(key: String): JSONArray = try {
                JSONArray(initial.getValue(key))
            } catch (_: org.json.JSONException) { JSONArray() }
            val body = JSONObject()
                .put("device", "android")
                .put("progress", localArray("progress"))
                .put("watched", JSONArray(localArray("watched").let { a -> (maxOf(0, a.length() - 3000) until a.length()).map { a.optString(it) } }))
                .put("done", localArray("doneRecent"))
                .put("hidden", localArray("hiddenContinue"))
            val url = initial.getValue("curatorUrl").trimEnd('/') + "/sync"
            if (Prefs.cloudSyncState() != initial) return "Os dados locais mudaram. Tenta novamente."
            val token = initial.getValue("cloudSyncId")
            if (token.length < 20) return "Identificador de sincronização inválido."
            val d = client.newCall(Request.Builder().url(url).header("User-Agent", Http.UA)
                .header("Authorization", "Bearer " + token)
                .post(body.toString().toRequestBody("application/json".toMediaType())).build()).execute().use { r ->
                if (!r.isSuccessful) return "O servidor respondeu ${r.code}."
                JSONObject(r.body?.string() ?: "{}")
            }
            if (!d.optBoolean("ok")) return d.optString("error", "Resposta inválida do servidor.")
            // «Continuar a ver»: a junção dos dois lados
            val progress = d.optJSONArray("progress")?.let { p ->
                val out = JSONArray()
                for (i in 0 until minOf(p.length(), 20)) out.put(p.get(i))
                out
            }
            // Merge with the original main-profile snapshot, never the currently selected profile.
            val watched = d.optJSONArray("watched")?.let { w ->
                val local = localArray("watched")
                val set = LinkedHashSet<String>()
                for (i in 0 until local.length()) local.optString(i).takeIf { it.isNotEmpty() }?.let(set::add)
                for (i in 0 until w.length()) w.optString(i).takeIf { it.isNotEmpty() }?.let(set::add)
                JSONArray(set.toList().takeLast(4000))
            }
            val syncedAt = System.currentTimeMillis()
            if (!Prefs.applyCloudSync(initial, progress, watched, syncedAt)) return "Os dados locais mudaram ou não foi possível gravá-los. Tenta novamente."
            lastAt = syncedAt
            return "Sincronizado: ${d.optJSONArray("progress")?.length() ?: 0} em «Continuar a ver»."
        } catch (e: Exception) {
            return "Sem ligação ao servidor (${e.javaClass.simpleName})."
        } finally {
            running.set(false)
        }
    }

    fun syncQuietly(force: Boolean = false) {
        if (enabled() && Prefs.cloudSyncState() != null) Thread { try { sync(force) } catch (e: Exception) {} }.start()
    }
}
