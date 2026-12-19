package com.hortencioflix.tv.data

import org.json.JSONObject
import java.security.MessageDigest

/**
 * Contrato tipado de identidade de media partilhado entre Android e Roku.
 * Substitui o parsing posicional por `:` em sincronização, «Continuar a ver»,
 * Watch Next, controlo remoto Roku e Trakt.
 *
 * Sem dependências Android: testável diretamente na JVM.
 */
sealed class MediaId {
    abstract fun canonical(): String

    open val isEpisode: Boolean get() = false
    open val isMovie: Boolean get() = false
    open val isFinishedMovieId: Boolean get() = false
    open val episodeLabel: String get() = ""

    data class StremioMovie(val id: String) : MediaId() {
        override val isMovie: Boolean get() = true
        override val isFinishedMovieId: Boolean get() = true
        override fun canonical(): String = id
    }

    data class StremioEpisode(val seriesId: String, val season: Int, val episode: Int) : MediaId() {
        override val isEpisode: Boolean get() = true
        override val episodeLabel: String get() = "T$season E$episode"
        override fun canonical(): String = "$seriesId:$season:$episode"
    }

    data class XtreamMovie(val accountKey: String?, val streamId: String, val ext: String) : MediaId() {
        override val isMovie: Boolean get() = true
        override val isFinishedMovieId: Boolean get() = true
        override fun canonical(): String =
            if (accountKey.isNullOrEmpty()) "xtv:$streamId:$ext" else "xtv:$accountKey:$streamId:$ext"
    }

    data class XtreamSeries(val accountKey: String?, val seriesId: String) : MediaId() {
        override fun canonical(): String =
            if (accountKey.isNullOrEmpty()) "xts:$seriesId" else "xts:$accountKey:$seriesId"
    }

    data class XtreamEpisode(val accountKey: String?, val episodeId: String, val ext: String) : MediaId() {
        override val isEpisode: Boolean get() = true
        override fun canonical(): String =
            if (accountKey.isNullOrEmpty()) "xte:$episodeId:$ext" else "xte:$accountKey:$episodeId:$ext"
    }

    /**
     * Identificador opaco para entradas M3U / `iptv:<hex>`.
     * Nunca expõe URLs com credenciais (`?username=...&password=...`) na sincronização.
     */
    data class IptvOpaque(val digestHex: String) : MediaId() {
        override fun canonical(): String = "iptv:$digestHex"
    }

    data class Unknown(val raw: String) : MediaId() {
        override fun canonical(): String = raw
    }

    /** Serialização tipada para o campo `watchedV2` na sincronização Android ↔ Roku. */
    fun toWatchedV2Json(): JSONObject? = when (this) {
        is StremioMovie -> JSONObject().put("k", KIND_STREMIO_MOVIE).put("id", id)
        is StremioEpisode -> JSONObject()
            .put("k", KIND_STREMIO_EPISODE)
            .put("id", seriesId)
            .put("s", season)
            .put("e", episode)
        is XtreamMovie -> JSONObject()
            .put("k", KIND_XTREAM_MOVIE)
            .put("id", streamId)
            .put("ext", ext)
            .apply { if (!accountKey.isNullOrEmpty()) put("a", accountKey) }
        is XtreamSeries -> JSONObject()
            .put("k", KIND_XTREAM_SERIES)
            .put("id", seriesId)
            .apply { if (!accountKey.isNullOrEmpty()) put("a", accountKey) }
        is XtreamEpisode -> JSONObject()
            .put("k", KIND_XTREAM_EPISODE)
            .put("id", episodeId)
            .put("ext", ext)
            .apply { if (!accountKey.isNullOrEmpty()) put("a", accountKey) }
        is IptvOpaque -> JSONObject().put("k", KIND_M3U).put("h", digestHex)
        is Unknown -> null
    }

    sealed class MigrationResult {
        data class Migrated(val newId: MediaId) : MigrationResult()
        data class Unchanged(val id: MediaId) : MigrationResult()
        data class UnprovenOrigin(val raw: String, val reason: String) : MigrationResult()
    }

    companion object {
        const val KIND_STREMIO_MOVIE = "stremio_movie"
        const val KIND_STREMIO_EPISODE = "stremio_episode"
        const val KIND_XTREAM_MOVIE = "xtream_movie"
        const val KIND_XTREAM_SERIES = "xtream_series"
        const val KIND_XTREAM_EPISODE = "xtream_episode"
        const val KIND_M3U = "m3u"

        private fun isNumericId(s: String): Boolean = s.isNotEmpty() && s.all { it in '0'..'9' }
        private fun isExt(s: String): Boolean = s.isNotEmpty() && s.length <= 8 && s.all { it.isLetterOrDigit() }
        private fun isHex(s: String, minLen: Int = 6): Boolean =
            s.length >= minLen && s.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

        /** Converte um URL M3U/IPTV num digest SHA-256 curto e opaco (sem credenciais). */
        fun opaqueM3uDigest(rawUrl: String): String {
            val md = MessageDigest.getInstance("SHA-256")
            val bytes = md.digest(rawUrl.trim().toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(16)
            for (i in 0 until 8) {
                val v = bytes[i].toInt() and 0xff
                sb.append("0123456789abcdef"[v shr 4]).append("0123456789abcdef"[v and 15])
            }
            return sb.toString()
        }

        fun parse(rawInput: String?): MediaId {
            val raw = rawInput?.trim().orEmpty()
            if (raw.isEmpty()) return Unknown("")

            if (raw.startsWith("iptv:", ignoreCase = true)) {
                val id = raw.substring(5).trim().lowercase()
                return if (isHex(id, minLen = 1) && id.length <= 64) IptvOpaque(id) else Unknown(raw)
            }

            if (raw.startsWith("http://", ignoreCase = true) ||
                raw.startsWith("https://", ignoreCase = true) ||
                raw.startsWith("m3u:", ignoreCase = true)
            ) {
                val u = if (raw.startsWith("m3u:", ignoreCase = true)) raw.substring(4).trim() else raw
                return if (u.isEmpty()) Unknown(raw) else IptvOpaque(opaqueM3uDigest(u))
            }

            if (raw.startsWith("xtv:")) {
                val p = raw.split(':')
                return when (p.size) {
                    3 -> if (isNumericId(p[1]) && isExt(p[2])) XtreamMovie(null, p[1], p[2]) else Unknown(raw)
                    4 -> if (isHex(p[1]) && isNumericId(p[2]) && isExt(p[3])) XtreamMovie(p[1].lowercase(), p[2], p[3]) else Unknown(raw)
                    else -> Unknown(raw)
                }
            }

            if (raw.startsWith("xts:")) {
                val p = raw.split(':')
                return when (p.size) {
                    2 -> if (isNumericId(p[1])) XtreamSeries(null, p[1]) else Unknown(raw)
                    3 -> if (isHex(p[1]) && isNumericId(p[2])) XtreamSeries(p[1].lowercase(), p[2]) else Unknown(raw)
                    else -> Unknown(raw)
                }
            }

            if (raw.startsWith("xte:")) {
                val p = raw.split(':')
                return when (p.size) {
                    3 -> if (isNumericId(p[1]) && isExt(p[2])) XtreamEpisode(null, p[1], p[2]) else Unknown(raw)
                    4 -> if (isHex(p[1]) && isNumericId(p[2]) && isExt(p[3])) XtreamEpisode(p[1].lowercase(), p[2], p[3]) else Unknown(raw)
                    else -> Unknown(raw)
                }
            }

            val p = raw.split(':')
            if (p.size == 3 && p[0].isNotEmpty()) {
                val s = p[1].toIntOrNull()
                val e = p[2].toIntOrNull()
                if (s != null && e != null && s >= 0 && e >= 0) {
                    return StremioEpisode(p[0], s, e)
                }
            }

            if (!raw.contains(':')) {
                return StremioMovie(raw)
            }

            return Unknown(raw)
        }

        fun fromWatchedV2Json(o: JSONObject?): MediaId? {
            if (o == null) return null
            return when (o.optString("k")) {
                KIND_STREMIO_MOVIE -> o.optString("id").takeIf { it.isNotEmpty() && !it.contains(':') }?.let { StremioMovie(it) }
                KIND_STREMIO_EPISODE -> {
                    val id = o.optString("id")
                    val s = o.optInt("s", -1)
                    val e = o.optInt("e", -1)
                    if (id.isNotEmpty() && !id.contains(':') && s >= 0 && e >= 0) StremioEpisode(id, s, e) else null
                }
                KIND_XTREAM_MOVIE -> {
                    val id = o.optString("id")
                    val ext = o.optString("ext")
                    val acct = o.optString("a").takeIf { it.isNotEmpty() }?.lowercase()
                    if (isNumericId(id) && isExt(ext) && (acct == null || isHex(acct))) XtreamMovie(acct, id, ext) else null
                }
                KIND_XTREAM_SERIES -> {
                    val id = o.optString("id")
                    val acct = o.optString("a").takeIf { it.isNotEmpty() }?.lowercase()
                    if (isNumericId(id) && (acct == null || isHex(acct))) XtreamSeries(acct, id) else null
                }
                KIND_XTREAM_EPISODE -> {
                    val id = o.optString("id")
                    val ext = o.optString("ext")
                    val acct = o.optString("a").takeIf { it.isNotEmpty() }?.lowercase()
                    if (isNumericId(id) && isExt(ext) && (acct == null || isHex(acct))) XtreamEpisode(acct, id, ext) else null
                }
                KIND_M3U -> {
                    // Aceita exclusivamente hash opaco `h` (nunca URLs cruas com potenciais credenciais).
                    val h = o.optString("h").trim().lowercase()
                    if (isHex(h, minLen = 1) && h.length <= 64) IptvOpaque(h) else null
                }
                else -> null
            }
        }

        /**
         * Migração idempotente e conservadora de IDs Xtream legados (sem accountKey).
         * Nunca assume que uma única conta atualmente ativa é proprietária do histórico antigo:
         * exige prova explícita de proveniência (`verifiedOwnerAccountKey`). Sem essa prova,
         * devolve `UnprovenOrigin` e preserva o registo legado intacto.
         */
        fun migrateLegacyXtream(raw: String, verifiedOwnerAccountKey: String?): MigrationResult {
            val parsed = parse(raw)
            val owner = verifiedOwnerAccountKey?.trim()?.lowercase()?.takeIf { isHex(it) }
            return when (parsed) {
                is XtreamMovie -> when {
                    !parsed.accountKey.isNullOrEmpty() -> MigrationResult.Unchanged(parsed)
                    owner != null -> MigrationResult.Migrated(parsed.copy(accountKey = owner))
                    else -> MigrationResult.UnprovenOrigin(raw, "unproven_historical_owner")
                }
                is XtreamSeries -> when {
                    !parsed.accountKey.isNullOrEmpty() -> MigrationResult.Unchanged(parsed)
                    owner != null -> MigrationResult.Migrated(parsed.copy(accountKey = owner))
                    else -> MigrationResult.UnprovenOrigin(raw, "unproven_historical_owner")
                }
                is XtreamEpisode -> when {
                    !parsed.accountKey.isNullOrEmpty() -> MigrationResult.Unchanged(parsed)
                    owner != null -> MigrationResult.Migrated(parsed.copy(accountKey = owner))
                    else -> MigrationResult.UnprovenOrigin(raw, "unproven_historical_owner")
                }
                else -> MigrationResult.Unchanged(parsed)
            }
        }
    }
}
