package com.hortencioflix.tv

import android.app.Application
import com.hortencioflix.tv.data.BackupCrypto
import com.hortencioflix.tv.data.BackupSnapshot
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.RokuUpdater
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import java.io.File

internal object RokuBackupRuntime {
    fun exercise(app: Application) {
        check(BuildConfig.DEBUG && app.packageName.endsWith(".debug"))
        Prefs.init(app)
        Prefs.switchProfile("main")
        Prefs.put("audioLang", "por")
        Prefs.put("rokuPass", "test-password")
        val child = Prefs.addProfile("Perfil de referência", true)
        Prefs.switchProfile(child.id)
        Prefs.put("audioLang", "eng")
        Prefs.put("progress", """[{"m":"tt1","v":"tt1","t":30}]""")
        Prefs.put("watched", """["tt2"]""")
        val plain = Prefs.exportAll().toString()
        val wrapped = JSONObject(BackupCrypto.encrypt(plain, "runtime-only"))
        Prefs.put("audioLang", "deu")
        Prefs.put("progress", "[]")
        Prefs.put("watched", "[]")
        val retained = Prefs.addProfile("Mantido no aparelho", false)
        Prefs.switchProfile(retained.id)
        Prefs.put("audioLang", "fra")
        Prefs.put("rokuPass", "different")
        val restored = checkNotNull(BackupCrypto.decrypt(wrapped, "runtime-only"))
        Prefs.importAll(BackupSnapshot.decode(BackupSnapshot.envelope(restored)))
        check(Prefs.profileId == child.id && Prefs.str("audioLang") == "eng")
        check(Prefs.progressList().getJSONObject(0).getInt("t") == 30)
        check(Prefs.array("watched").getString(0) == "tt2")
        check(Prefs.str("rokuPass") == "test-password")
        check(!Prefs.exportAll(withSecrets = false).getJSONObject("prefs").has("rokuPass"))
        Prefs.switchProfile(retained.id)
        check(Prefs.str("audioLang") == "fra")
        Prefs.switchProfile("main")
        check(Prefs.str("audioLang") == "por")

        fun ecp(value: String) = RokuUpdater.parseInstalled(value.toByteArray())
        check(ecp("""<?xml version="1.0"?><apps><app id="dev" version="0.22.6">Hortêncioflix</app></apps>""")?.version == "0.22.6")
        check(ecp("""<apps><app id="11" version="1.0.0">Other</app></apps>""") != null)
        check(ecp("""<apps><app id="dev">Missing version</app></apps>""") == null)
        check(ecp("""<apps><app id="dev" version="0.22.6"/><app id="dev" version="0.22.7"/></apps>""") == null)
        check(ecp("invalid") == null)

        val zip = File.createTempFile("roku-runtime", ".zip", app.cacheDir)
        try {
            zip.writeText("disposable test body")
            for (qop in listOf("", """, qop="auth,auth-int"""")) {
                var posted = false
                val client = OkHttpClient.Builder().addInterceptor { chain ->
                    val request = chain.request()
                    check(request.url.encodedPath == "/plugin_install")
                    val response = Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                    if (request.method == "GET") {
                        response.code(401).message("Unauthorized").header(
                            "WWW-Authenticate", """Digest realm="Roku", nonce="fixture", algorithm=MD5$qop"""
                        ).body("".toResponseBody()).build()
                    } else {
                        posted = true
                        val auth = checkNotNull(request.header("Authorization"))
                        check(auth.startsWith("""Digest username="rokudev"""") && auth.contains("response="))
                        check(auth.contains("qop=auth") == qop.isNotEmpty())
                        check(request.body?.contentType()?.type == "multipart")
                        response.code(200).message("OK").body("<html>Success</html>".toResponseBody()).build()
                    }
                }.build()
                check(RokuUpdater.install("192.168.1.10", "runtime-only", zip, client).ok && posted)
            }
        } finally {
            zip.delete()
        }
    }
}
