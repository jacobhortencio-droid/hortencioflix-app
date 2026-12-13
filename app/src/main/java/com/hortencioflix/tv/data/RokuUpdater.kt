package com.hortencioflix.tv.data

import android.content.Context
import android.util.Xml
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Instala a versão nova da Hortêncioflix na Roku pela rede de casa, usando o instalador do
 * modo de programador da própria Roku (http://IP-da-Roku, utilizador «rokudev»).
 */
object RokuUpdater {
    private const val MAX_ECP_RESPONSE = 256 * 1024

    val configured get() = RokuAddress.host(Prefs.str("rokuIp")) != null && Prefs.str("rokuPass").isNotEmpty()

    private val lan by lazy {
        RokuConnection.client.newBuilder().connectTimeout(4, TimeUnit.SECONDS).readTimeout(90, TimeUnit.SECONDS)
            .callTimeout(120, TimeUnit.SECONDS).followRedirects(false).build()
    }

    // Uma resposta ECP válida sem o canal dev representa uma primeira instalação.
    // Uma resposta indisponível impede a substituição, pois a versão não foi confirmada.
    internal data class Installed(val version: String?)

    internal fun installed(ip: String): Installed? = try {
        val request = Request.Builder().url("http://$ip:8060/query/apps").build()
        RokuConnection.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val xml = response.body?.byteStream()?.readBounded(MAX_ECP_RESPONSE) ?: return null
            parseInstalled(xml)
        }
    } catch (_: Exception) { null }

    internal fun parseInstalled(xml: ByteArray): Installed? {
        return try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            parser.setInput(xml.inputStream(), "UTF-8")
            var version: String? = null
            var apps = false
            while (true) {
                when (parser.nextToken()) {
                    XmlPullParser.END_DOCUMENT -> break
                    XmlPullParser.DOCDECL -> return null
                    XmlPullParser.START_TAG -> when {
                        parser.depth == 1 -> {
                            if (parser.name != "apps") return null
                            apps = true
                        }
                        parser.depth == 2 && parser.name == "app" &&
                            parser.getAttributeValue(null, "id") == "dev" -> {
                            if (version != null) return null
                            version = parser.getAttributeValue(null, "version") ?: return null
                            if (ReleaseManifest.compareRokuVersions(version, version) == null) return null
                        }
                    }
                }
            }
            if (apps) Installed(version) else null
        } catch (_: Exception) { null }
    }

    /** A Roku está a mostrar a Hortêncioflix neste momento? */
    private fun inUse(ip: String): Boolean? = try {
        val req = Request.Builder().url("http://$ip:8060/query/active-app").build()
        lan.newCall(req).execute().use { r ->
            if (!r.isSuccessful) return null
            r.body?.byteStream()?.readBounded(MAX_ECP_RESPONSE)?.toString(Charsets.UTF_8)?.contains("id=\"dev\"")
        }
    } catch (_: Exception) { null }

    private fun md5(s: String) = MessageDigest.getInstance("MD5").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    /** Resultado legível para mostrar ao utilizador. */
    class Outcome(val ok: Boolean, val message: String)

    /** Instala um ZIP de sideload autenticado do canal estável da Roku. */
    @Synchronized
    fun update(ctx: Context, force: Boolean = false): Outcome {
        val ip = RokuAddress.host(Prefs.str("rokuIp")) ?: return Outcome(false, "Indica um endereço IPv4 local válido da Roku.")
        val pass = Prefs.str("rokuPass")
        if (pass.isEmpty()) return Outcome(false, "Falta a palavra-passe de programador.")
        val release = ReleaseTransport.latest(ctx, "stable")
            ?: return Outcome(false, "O canal estável está indisponível ou aguarda uma publicação assinada.")
        val want = release.roku.version
        val have = installed(ip) ?: return Outcome(false, "Não foi possível confirmar a versão instalada na Roku.")
        if (!release.canUpdateRoku(have.version)) return Outcome(true, "A versão instalada na Roku é ${have.version}.")

        val zip = try { File.createTempFile("roku-update-", ".zip", ctx.cacheDir) } catch (_: IOException) {
            return Outcome(false, "Não foi possível preparar o ficheiro de atualização da Roku.")
        }
        return try {
            if (!ReleaseTransport.download(release, release.roku, zip) || !release.roku.matchesRokuVersion(zip)) {
                return Outcome(false, "Falhou a transferência ou a verificação da versão Roku.")
            }
            val now = installed(ip) ?: return Outcome(false, "Não foi possível reconfirmar a versão instalada na Roku.")
            if (!release.canUpdateRoku(now.version)) return Outcome(true, "A versão instalada na Roku é ${now.version}.")
            val active = inUse(ip) ?: return Outcome(false, "Não foi possível confirmar se a Roku está a reproduzir.")
            if (active) {
                if (!force && Prefs.str("rokuAutoRunning") == "1") {
                    return Outcome(false, "A Hortêncioflix está aberta na Roku; fica para depois.")
                }
                try {
                    lan.newCall(Request.Builder().url("http://$ip:8060/keypress/Home")
                        .post(ByteArray(0).toRequestBody(null)).build()).execute().use {
                        if (!it.isSuccessful) return Outcome(false, "Não foi possível sair da app na Roku.")
                    }
                    Thread.sleep(2500)
                } catch (_: IOException) {
                    return Outcome(false, "Não foi possível sair da app na Roku.")
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return Outcome(false, "Atualização da Roku interrompida.")
                }
            }

            val result = install(ip, pass, zip)
            if (result.ok) {
                val confirmed = (1..3).any { attempt ->
                    if (attempt > 1) try { Thread.sleep(850) } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        return Outcome(false, "O instalador aceitou o pacote. A confirmação da versão foi interrompida.")
                    }
                    installed(ip)?.version == want
                }
                if (!confirmed) return Outcome(false, "O instalador aceitou o pacote. A versão ainda não foi confirmada na Roku.")
                Prefs.put("rokuInstalled", want)
                PlayLog.add("🔄 Roku atualizada para $want")
                Outcome(true, "Roku atualizada para a versão $want.")
            } else {
                PlayLog.add("🔄 Roku: ${result.message}")
                result
            }
        } finally {
            zip.delete()
        }
    }

    internal fun install(ip: String, pass: String, zip: File, client: okhttp3.OkHttpClient = lan): Outcome {
        val url = "http://$ip/plugin_install"
        fun body() = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("mysubmit", "Replace")
            .addFormDataPart("archive", "hortencioflix.zip", zip.asRequestBody("application/zip".toMediaType()))
            .build()
        return try {
            // 1.º pedido (sem o ficheiro): a Roku responde 401 com os dados da autenticação «digest»
            val challenge = client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                if (r.code != 401) return Outcome(false, "Resposta inesperada da Roku (${r.code}). O modo de programador está ativo e o IP está certo?")
                r.header("WWW-Authenticate") ?: return Outcome(false, "A Roku não pediu autenticação.")
            }
            fun field(n: String) = Regex("$n=\"([^\"]*)\"").find(challenge)?.groupValues?.get(1) ?: ""
            val realm = field("realm")
            val nonce = field("nonce")
            val qop = field("qop")
            val algorithm = Regex("""(?i)\balgorithm\s*=\s*"?([\w-]+)""").find(challenge)?.groupValues?.get(1)
            if (!challenge.startsWith("Digest ", ignoreCase = true) || realm.isEmpty() || nonce.isEmpty() ||
                (algorithm != null && !algorithm.equals("MD5", true)) ||
                (qop.isNotEmpty() && "auth" !in qop.split(',').map(String::trim))) {
                return Outcome(false, "O instalador pediu um método de autenticação incompatível.")
            }
            val cnonce = md5(System.nanoTime().toString()).take(16)
            val nc = "00000001"
            val ha1 = md5("rokudev:$realm:$pass")
            val ha2 = md5("POST:/plugin_install")
            val resp = if (qop.isNotEmpty()) md5("$ha1:$nonce:$nc:$cnonce:auth:$ha2") else md5("$ha1:$nonce:$ha2")
            var auth = "Digest username=\"rokudev\", realm=\"$realm\", nonce=\"$nonce\", uri=\"/plugin_install\", response=\"$resp\""
            if (qop.isNotEmpty()) auth += ", qop=auth, nc=$nc, cnonce=\"$cnonce\""
            val opaque = field("opaque")
            if (opaque.isNotEmpty()) auth += ", opaque=\"$opaque\""
            client.newCall(Request.Builder().url(url).header("Authorization", auth).post(body()).build()).execute().use { r ->
                val html = r.body?.byteStream()?.readBounded(MAX_ECP_RESPONSE)?.toString(Charsets.UTF_8).orEmpty()
                when {
                    r.code == 401 -> Outcome(false, "Palavra-passe de programador da Roku errada.")
                    r.isSuccessful && (html.contains("Success", true) || html.contains("Identical to previous version", true)) -> Outcome(true, "Instalado.")
                    r.isSuccessful -> Outcome(false, "O instalador respondeu sem confirmar a instalação do pacote.")
                    else -> Outcome(false, "Erro da Roku (${r.code}).")
                }
            }
        } catch (e: Exception) {
            Outcome(false, "Não foi possível ligar à Roku em $ip (${e.javaClass.simpleName}). Está ligada e na mesma rede?")
        }
    }
}
