package com.hortencioflix.tv.data

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

/** Definições guardadas no aparelho. */
object Prefs {
    private lateinit var sp: SharedPreferences
    private lateinit var psp: SharedPreferences
    lateinit var app: Application
        private set

    /** Chaves que pertencem a cada perfil (o resto — contas, add-ons, listas — é partilhado). */
    private val PERSONAL = setOf("progress", "watched", "iptvFav", "recentCh", "recentSearch", "hiddenContinue", "libraryFilter", "librarySort",
        "audioLang", "trackMem", "newEp", "newEpAt", "notifiedEp", "lastChannel")

    fun init(ctx: Application) {
        app = ctx
        sp = ctx.getSharedPreferences("hortencioflix", Context.MODE_PRIVATE)
        psp = profileSp(profileId)
        // Cifra chaves e tokens (incluindo URLs iptvVod:*) que ainda estejam em texto simples (migração única).
        for (k in SECRET) {
            val raw = sp.getString(k, "") ?: ""
            if (raw.isNotEmpty() && !Secrets.isEncrypted(raw)) put(k, raw)
        }
        for ((k, v) in sp.all) {
            if ((k == "iptvLists" || k.startsWith("iptvVod:")) && v is String && v.isNotEmpty() && !Secrets.isEncrypted(v)) {
                put(k, v)
            }
        }
        auditWatchedHistory()
    }

    /** Chaves e tokens: guardados cifrados (ver Secrets). */
    private val SECRET = setOf("stremioKey", "torboxKey", "debridKey", "ghToken", "traktToken", "traktSecret", "traktRefresh", "pin", "rokuPass")

    internal fun isSecretKey(key: String) = key in SECRET || key == "iptvLists" || key.startsWith("iptvVod:")

    private fun profileSp(id: String): SharedPreferences =
        if (id == "main") sp else app.getSharedPreferences("hortencioflix_p_$id", Context.MODE_PRIVATE)

    private fun spFor(key: String): SharedPreferences = if (key in PERSONAL || key.startsWith("subDelay:")) psp else sp

    // ---------- Perfis ----------

    data class Profile(val id: String, val name: String, val kids: Boolean)

    val profileId: String get() = sp.getString("profile", "main") ?: "main"

    fun profiles(): List<Profile> {
        val a = try { JSONArray(sp.getString("profiles", "[]")) } catch (e: Exception) { JSONArray() }
        val list = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { Profile(it.optString("id"), it.optString("n"), it.optBoolean("k")) }
        return if (list.none { it.id == "main" }) listOf(Profile("main", "Principal", false)) + list else list
    }

    private fun saveProfiles(list: List<Profile>) {
        val a = JSONArray()
        for (p in list) a.put(JSONObject().put("id", p.id).put("n", p.name).put("k", p.kids))
        sp.edit().putString("profiles", a.toString()).apply()
    }

    fun currentProfile(): Profile = profiles().firstOrNull { it.id == profileId } ?: Profile("main", "Principal", false)

    val isKids: Boolean get() = currentProfile().kids

    fun addProfile(name: String, kids: Boolean): Profile {
        val p = Profile("p" + System.currentTimeMillis().toString(36), name, kids)
        saveProfiles(profiles() + p)
        return p
    }

    fun removeProfile(id: String) {
        if (id == "main") return
        saveProfiles(profiles().filter { it.id != id })
        if (Build.VERSION.SDK_INT >= 24) {
            app.deleteSharedPreferences("hortencioflix_p_$id")
        } else {
            profileSp(id).edit().clear().apply()
        }
        if (profileId == id) switchProfile("main")
    }

    fun switchProfile(id: String) {
        sp.edit().putString("profile", id).apply()
        psp = profileSp(id)
        watchedCache = null
    }

    private fun flag(key: String, def: Boolean) = str(key, if (def) "1" else "0") == "1"
    private fun setFlag(key: String, v: Boolean) = put(key, if (v) "1" else "0")

    var showTorboxRow: Boolean
        get() = flag("showTorboxRow", true)
        set(v) = setFlag("showTorboxRow", v)

    /** Tamanho das legendas: 0 pequeno, 1 normal, 2 grande, 3 muito grande */
    var subSize: Int
        get() = str("subSize", "1").toIntOrNull() ?: 1
        set(v) = put("subSize", v.toString())

    /** Cor: 0 branco, 1 amarelo */
    var subColor: Int
        get() = str("subColor", "0").toIntOrNull() ?: 0
        set(v) = put("subColor", v.toString())

    /** Fundo: 0 contorno, 1 semitransparente, 2 preto */
    var subBg: Int
        get() = str("subBg", "0").toIntOrNull() ?: 0
        set(v) = put("subBg", v.toString())

    /** Posição: 0 em baixo, 1 mais acima */
    var subPos: Int
        get() = str("subPos", "0").toIntOrNull() ?: 0
        set(v) = put("subPos", v.toString())

    var askResume: Boolean
        get() = flag("askResume", true)
        set(v) = setFlag("askResume", v)

    var autoNext: Boolean
        get() = flag("autoNext", true)
        set(v) = setFlag("autoNext", v)

    /** Guia EPG global (XMLTV) — opcional */
    var epgUrl: String
        get() = str("epgUrl")
        set(v) = put("epgUrl", v.trim())

    fun recentSearches(): List<String> {
        val a = array("recentSearch")
        return (0 until a.length()).map { a.optString(it) }.filter { it.isNotEmpty() }
    }

    fun addRecentSearch(q: String) {
        val list = (listOf(q) + recentSearches().filter { !it.equals(q, true) }).take(10)
        putArray("recentSearch", JSONArray(list))
    }

    fun clearRecentSearches() = remove("recentSearch")

    // ---------- Episódios / filmes vistos ----------

    private var watchedCache: HashSet<String>? = null

    /**
     * Verifica o histórico `watched` sem eliminar nem reatribuir entradas legadas
     * cuja proveniência de conta não está comprovada.
     */
    fun auditWatchedHistory(verifiedOwnerByLegacyId: Map<String, String> = emptyMap()): Int {
        val a = array("watched")
        var migrated = 0
        val out = JSONArray()
        val seen = LinkedHashSet<String>()
        for (i in 0 until a.length()) {
            val raw = a.optString(i)
            if (raw.isEmpty()) continue
            val owner = verifiedOwnerByLegacyId[raw]
            val finalId = when (val r = MediaId.migrateLegacyXtream(raw, owner)) {
                is MediaId.MigrationResult.Migrated -> { migrated++; r.newId.canonical() }
                is MediaId.MigrationResult.Unchanged -> r.id.canonical()
                is MediaId.MigrationResult.UnprovenOrigin -> raw
            }
            if (seen.add(finalId)) out.put(finalId)
        }
        if (migrated > 0) {
            watchedCache = null
            putArray("watched", out)
        }
        return migrated
    }

    private fun watchedSet(): HashSet<String> {
        watchedCache?.let { return it }
        val a = array("watched")
        val set = HashSet<String>()
        for (i in 0 until a.length()) set.add(a.optString(i))
        watchedCache = set
        return set
    }

    fun isWatched(videoId: String) = watchedSet().contains(videoId)

    fun setWatched(ids: Collection<String>, watched: Boolean) {
        val set = watchedSet()
        if (watched) set.addAll(ids) else set.removeAll(ids.toSet())
        val list = set.toList().takeLast(4000)
        putArray("watched", JSONArray(list))
    }

    // ---------- Add-ons e catálogos ----------

    fun disabledAddons(): Set<String> {
        val a = array("addonsOff")
        return (0 until a.length()).map { a.optString(it) }.toSet()
    }

    fun setAddonEnabled(base: String, on: Boolean) {
        val s = disabledAddons().toMutableSet()
        if (on) s.remove(base) else s.add(base)
        putArray("addonsOff", JSONArray(s.toList()))
    }

    fun isCatalogHidden(key: String): Boolean {
        val a = array("catsOff")
        for (i in 0 until a.length()) if (a.optString(i) == key) return true
        return false
    }

    fun setCatalogHidden(key: String, hidden: Boolean) {
        val a = array("catsOff")
        val set = (0 until a.length()).map { a.optString(it) }.toMutableSet()
        if (hidden) set.add(key) else set.remove(key)
        putArray("catsOff", JSONArray(set.toList()))
    }

    // ---------- Poupança de dados ----------

    var dataSaver: Boolean
        get() = flag("dataSaver", false)
        set(v) = setFlag("dataSaver", v)

    fun onMeteredNetwork(): Boolean = try {
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        cm.isActiveNetworkMetered
    } catch (e: Exception) { false }

    /** «Wi-Fi», «Dados móveis», «Cabo» ou «Sem ligação». */
    @Suppress("DEPRECATION")
    fun networkKind(): String = try {
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        if (Build.VERSION.SDK_INT >= 23) {
            val caps = cm.activeNetwork?.let(cm::getNetworkCapabilities)
            when {
                caps == null -> "Sem ligação"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Cabo"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Dados móveis"
                else -> "Outra"
            }
        } else {
            when (cm.activeNetworkInfo?.takeIf { it.isConnected }?.type) {
                null -> "Sem ligação"
                ConnectivityManager.TYPE_WIFI -> "Wi-Fi"
                ConnectivityManager.TYPE_ETHERNET -> "Cabo"
                ConnectivityManager.TYPE_MOBILE -> "Dados móveis"
                else -> "Outra"
            }
        }
    } catch (e: Exception) { "Desconhecida" }

    // ---------- PIN ----------

    var pin: String
        get() = str("pin")
        set(v) = put("pin", v)

    // ---------- Cópia de segurança ----------

    private val BACKUP_EXCLUDED = setOf("library", "playLog", "srcStats", "playSession", "lastSync", "rokuLastSync", "rokuInstalled")
    private val BACKUP_CONNECTIONS = setOf(
        "traktId", "tmdbKey", "stremioEmail", "cloudSyncId", "curatorUrl", "rokuIp", "rokuSyncCode",
        "addons", "stremioAddons", "disabledAddons", "iptvLists", "epgUrl", "iptvFav",
        "recentCh", "lastChannel", "progress", "watched", "hiddenContinue", "trackMem",
    )

    private fun isPersonal(key: String) = key in PERSONAL || key.startsWith("subDelay:")

    fun exportAll(withSecrets: Boolean = true): JSONObject {
        fun snapshot(source: SharedPreferences, personalOnly: Boolean): JSONObject {
            val out = JSONObject()
            for ((key, value) in source.all) {
                if (value !is String || key in BACKUP_EXCLUDED || (personalOnly && !isPersonal(key))) continue
                if (!withSecrets && (isSecretKey(key) || key in BACKUP_CONNECTIONS || key.startsWith("iptvUa:"))) continue
                // Avoid turning an unreadable encrypted credential into a destructive empty value.
                val plain = if (isSecretKey(key)) Secrets.decrypt(value) else value
                if (!isSecretKey(key) || value.isEmpty() || plain.isNotEmpty()) out.put(key, plain)
            }
            return out
        }
        val others = JSONObject()
        for (profile in profiles()) {
            if (profile.id == "main" || !BackupSnapshot.validProfileId(profile.id)) continue
            others.put(profile.id, snapshot(profileSp(profile.id), personalOnly = true))
        }
        return JSONObject().put("app", BackupSnapshot.APP).put("v", 2)
            .put("prefs", snapshot(sp, personalOnly = false)).put("profilePrefs", others)
    }

    @Synchronized
    internal fun importAll(snapshot: BackupSnapshot.Snapshot): Int {
        val imported = BackupSnapshot.profileMetadata(snapshot.prefs["profiles"])
        val merged = BackupSnapshot.profileMetadata(sp.getString("profiles", null)).toMutableMap().apply { putAll(imported) }
        val requested = snapshot.prefs["profile"] ?: profileId
        val selected = if (requested == "main" || requested in merged) requested else "main"
        val global = sp.edit()
        val stremioChanged = snapshot.prefs["stremioKey"]?.let { it != stremioKey } == true
        if (stremioChanged) {
            global.remove("library")
            if (!snapshot.prefs.containsKey("stremioAddons")) global.remove("stremioAddons")
            if (!snapshot.prefs.containsKey("stremioEmail")) global.remove("stremioEmail")
        }
        var count = 0
        for ((key, value) in snapshot.prefs) {
            if (key in BACKUP_EXCLUDED || key == "profiles" || key == "profile") continue
            if (isSecretKey(key)) {
                when (val r = Secrets.encryptResult(value)) {
                    is Secrets.EncryptResult.Ok -> { secretErrors.remove(key); global.putString(key, r.value) }
                    is Secrets.EncryptResult.Failed -> { secretErrors[key] = r.state; continue }
                }
            } else {
                global.putString(key, value)
            }
            count++
        }
        for ((id, values) in snapshot.profiles) {
            val editor = profileSp(id).edit()
            for ((key, value) in values) {
                if (!isPersonal(key)) continue
                editor.putString(key, value)
                count++
            }
            if (!editor.commit()) throw java.io.IOException("Falhou a gravação de um perfil.")
        }
        if (snapshot.prefs.containsKey("profiles")) {
            global.putString("profiles", JSONArray(merged.values.toList()).toString())
            count++
        }
        global.putString("profile", selected)
        if (count == 0 && !snapshot.prefs.containsKey("profile")) throw BackupSnapshot.Invalid("A cópia não contém definições reconhecidas.")
        global.putString("lastSync", "0")
        if (!global.commit()) throw java.io.IOException("Falhou a gravação das definições.")
        if (stremioChanged) Stremio.discardLibrary()
        psp = profileSp(selected)
        watchedCache = null
        return count + if (snapshot.prefs.containsKey("profile")) 1 else 0
    }

    var traktScrobble: Boolean
        get() = flag("traktScrobble", true)
        set(v) = setFlag("traktScrobble", v)

    var notifyEpisodes: Boolean
        get() = flag("notifyEp", true)
        set(v) = setFlag("notifyEp", v)

    /** Serviço de debrid usado com o Torrentio: torbox, realdebrid, alldebrid, premiumize, debridlink, offcloud */
    var debridService: String
        get() = str("debridSvc", "torbox")
        set(v) = put("debridSvc", v)

    var debridKey: String
        get() = str("debridKey")
        set(v) = put("debridKey", v.trim())

    /** Índice da cor de destaque (0 = vermelho da marca). */
    var accent: Int
        get() = str("accent", "0").toIntOrNull() ?: 0
        set(v) = put("accent", v.toString())

    /** Tamanho dos posters: 0 pequeno, 1 normal, 2 grande. */
    var posterSize: Int
        get() = (str("posterSize", "1").toIntOrNull() ?: 1).coerceIn(0, 2)
        set(v) = put("posterSize", v.toString())

    fun posterScale(): Float = floatArrayOf(0.85f, 1f, 1.2f)[posterSize]

    /** Há um serviço debrid configurado (TorBox ou outro)? */
    fun hasDebrid(): Boolean = if (debridService == "torbox") torboxKey.isNotEmpty() else debridKey.isNotEmpty()

    /** Tema: "dark" (padrão), "amoled", "light" ou "glass". */
    var themeMode: String
        get() = str("themeMode").ifEmpty { if (amoled) "amoled" else "dark" }
        set(v) { put("themeMode", v); amoled = v == "amoled" }

    var amoled: Boolean
        get() = flag("amoled", false)
        set(v) = setFlag("amoled", v)

    var audioLang: String
        get() = str("audioLang")
        set(v) = put("audioLang", v)

    data class SecretHealth(val state: Secrets.CryptoState, val affectedKeys: Set<String>) {
        val ok: Boolean get() = state is Secrets.CryptoState.Ok && affectedKeys.isEmpty()
    }

    private val secretErrors = java.util.concurrent.ConcurrentHashMap<String, Secrets.CryptoState>()

    fun secretHealth(): SecretHealth {
        val worst = secretErrors.values.firstOrNull { it !is Secrets.CryptoState.Ok } ?: Secrets.lastState
        return SecretHealth(worst, secretErrors.keys.toSet())
    }

    fun str(key: String, def: String = ""): String {
        val raw = spFor(key).getString(key, null) ?: return def
        if (!isSecretKey(key)) return raw
        return when (val r = Secrets.decryptResult(raw)) {
            is Secrets.DecryptResult.Ok -> {
                secretErrors.remove(key)
                r.value
            }
            is Secrets.DecryptResult.MissingKey -> {
                secretErrors[key] = Secrets.CryptoState.Unavailable
                def
            }
            is Secrets.DecryptResult.Corrupted -> {
                secretErrors[key] = Secrets.CryptoState.CryptoError(r.reason)
                def
            }
        }
    }

    fun putSecretSafe(key: String, value: String): Secrets.EncryptResult {
        val prefs = spFor(key)
        val existing = prefs.getString(key, null) ?: ""
        val (toStore, res) = Secrets.applyEncryptPolicy(value, existing) { Secrets.encryptResult(it) }
        if (res is Secrets.EncryptResult.Ok) {
            secretErrors.remove(key)
            prefs.edit().putString(key, toStore).apply()
        } else if (res is Secrets.EncryptResult.Failed) {
            // Preserva o valor cifrado anterior e impede gravação silenciosa em texto simples.
            secretErrors[key] = res.state
        }
        return res
    }

    /** Gravação com confirmação explícita para UIs de credenciais (devolve false se Keystore falhar). */
    fun putChecked(key: String, value: String): Boolean {
        return if (isSecretKey(key)) putSecretSafe(key, value) is Secrets.EncryptResult.Ok
        else {
            spFor(key).edit().putString(key, value).apply()
            true
        }
    }

    fun put(key: String, value: String) {
        putChecked(key, value)
    }
    fun remove(key: String) { spFor(key).edit().remove(key).apply() }

    fun array(key: String): JSONArray = try { JSONArray(str(key, "[]")) } catch (e: Exception) { JSONArray() }
    fun putArray(key: String, arr: JSONArray) = put(key, arr.toString())

    var torboxKey: String
        get() = str("torboxKey")
        set(v) = put("torboxKey", v.trim())

    var stremioKey: String
        get() = str("stremioKey")
        set(v) = put("stremioKey", v)

    var stremioEmail: String
        get() = str("stremioEmail")
        set(v) = put("stremioEmail", v)

    /** Idioma das legendas: por, eng, spa, fre, off */
    var subLang: String
        get() = str("subLang", "por")
        set(v) = put("subLang", v)

    /** Qualidade máxima: 0 (todas), 2160, 1080, 720 */
    var maxQuality: Int
        get() = str("maxQ", "0").toIntOrNull() ?: 0
        set(v) = put("maxQ", v.toString())

    var cachedOnly: Boolean
        get() = str("cachedOnly", "0") == "1"
        set(v) = put("cachedOnly", if (v) "1" else "0")

    var hideRisky: Boolean
        get() = str("hideRisky", "0") == "1"
        set(v) = put("hideRisky", if (v) "1" else "0")

    var syncProgress: Boolean
        get() = str("syncProgress", "1") == "1"
        set(v) = put("syncProgress", if (v) "1" else "0")

    fun localAddons(): List<String> {
        val arr = array("addons")
        if (arr.length() == 0 && str("addons").isEmpty()) return listOf(Addons.CINEMETA)
        return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotEmpty() }
    }

    fun setLocalAddons(list: List<String>) = putArray("addons", JSONArray(list))

    fun stremioAddons(): List<String> {
        val arr = array("stremioAddons")
        return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotEmpty() }
    }

    fun setStremioAddons(list: List<String>) = putArray("stremioAddons", JSONArray(list))

    // ---------- Progresso local ("Continuar a ver") ----------

    fun progressList(): JSONArray = array("progress")

    fun saveProgress(metaId: String, videoId: String, posSec: Long, durSec: Long, name: String, poster: String, type: String) {
        val hid = array("hiddenContinue")
        val keep = JSONArray()
        for (i in 0 until hid.length()) if (hid.optString(i) != metaId) keep.put(hid.optString(i))
        if (keep.length() != hid.length()) putArray("hiddenContinue", keep)
        val out = JSONArray()
        out.put(JSONObject().apply {
            put("m", metaId); put("v", videoId); put("t", posSec); put("d", durSec)
            put("n", name.takeIf { it != "null" }.orEmpty()); put("p", poster.takeIf { it != "null" }.orEmpty()); put("y", type); put("a", System.currentTimeMillis() / 1000)
        })
        val old = progressList()
        for (i in 0 until old.length()) {
            val o = old.optJSONObject(i) ?: continue
            if (o.optString("m") != metaId && out.length() < 20) out.put(o)
        }
        putArray("progress", out)
    }

    fun removeProgress(metaId: String) {
        val out = JSONArray()
        val old = progressList()
        for (i in 0 until old.length()) {
            val o = old.optJSONObject(i) ?: continue
            if (o.optString("m") != metaId) out.put(o)
        }
        putArray("progress", out)
    }

    fun resumeFor(videoId: String, metaId: String): Long {
        val arr = progressList()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("v") == videoId) return o.optLong("t")
        }
        val lib = Stremio.libraryItem(metaId)
        val st = lib?.optJSONObject("state")
        if (st != null) {
            val vid = st.optString("video_id")
            val off = st.optLong("timeOffset") / 1000
            if (off > 0 && (vid == videoId || vid.isEmpty() || vid == metaId)) return off
        }
        return 0
    }

    // ---------- IPTV ----------

    fun iptvLists(): JSONArray = array("iptvLists")
    fun setIptvLists(arr: JSONArray) = putArray("iptvLists", arr)

    fun favorites(): JSONArray = array("iptvFav")

    fun toggleFavorite(ch: Channel): Boolean {
        val old = favorites()
        val out = JSONArray()
        var removed = false
        for (i in 0 until old.length()) {
            val o = old.optJSONObject(i) ?: continue
            if (o.optString("u") == ch.url) removed = true else out.put(o)
        }
        if (!removed) {
            val withNew = JSONArray()
            withNew.put(JSONObject().put("n", ch.name).put("u", ch.url).put("l", ch.logo))
            for (i in 0 until out.length()) withNew.put(out.get(i))
            putArray("iptvFav", withNew)
        } else {
            putArray("iptvFav", out)
        }
        return !removed
    }

    private fun strSet(key: String): MutableSet<String> {
        val a = array(key)
        return (0 until a.length()).map { a.optString(it) }.toMutableSet()
    }

    private fun putSet(key: String, set: Set<String>) = putArray(key, JSONArray(set.toList().takeLast(5000)))

    fun hiddenGroups(): Set<String> = strSet("hiddenGroups")
    fun setGroupHidden(title: String, hidden: Boolean) {
        val s = strSet("hiddenGroups"); if (hidden) s.add(title) else s.remove(title); putSet("hiddenGroups", s)
    }

    fun deadChannels(): Set<String> = strSet("deadCh")
    fun setDead(urls: Collection<String>, alive: Collection<String>) {
        val s = strSet("deadCh"); s.addAll(urls); s.removeAll(alive.toSet()); putSet("deadCh", s)
    }

    var hideDead: Boolean
        get() = flag("hideDead", false)
        set(v) = setFlag("hideDead", v)

    fun moveFavorite(url: String, dir: Int) {
        val a = favorites()
        val list = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.toMutableList()
        val i = list.indexOfFirst { it.optString("u") == url }
        val j = i + dir
        if (i < 0 || j < 0 || j >= list.size) return
        val t = list[i]; list[i] = list[j]; list[j] = t
        putArray("iptvFav", JSONArray(list))
    }

    fun addRecentChannel(ch: Channel) {
        val old = array("recentCh")
        val out = JSONArray()
        out.put(JSONObject().put("n", ch.name).put("u", ch.url).put("l", ch.logo).put("g", ch.group).put("t", ch.tvgId))
        for (i in 0 until old.length()) {
            val o = old.optJSONObject(i) ?: continue
            if (o.optString("u") != ch.url && out.length() < 15) out.put(o)
        }
        putArray("recentCh", out)
    }

    fun recentChannels(): List<Channel> {
        val a = array("recentCh")
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
            .map { Channel(it.optString("n"), it.optString("l"), it.optString("u"), it.optString("g"), it.optString("t")) }
    }

    fun favoriteChannels(): List<Channel> {
        val arr = favorites()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
            .map { Channel(it.optString("n"), it.optString("l"), it.optString("u"), "Favoritos") }
    }
}
