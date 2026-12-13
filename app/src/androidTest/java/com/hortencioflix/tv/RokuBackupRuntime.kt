package com.hortencioflix.tv

import android.app.Application
import com.hortencioflix.tv.data.BackupCrypto
import com.hortencioflix.tv.data.BackupSnapshot
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.RokuSync
import com.hortencioflix.tv.data.RokuUpdater
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import java.io.File

internal object RokuBackupRuntime {
    fun exercise(app: Application) {
        check(BuildConfig.DEBUG && app.packageName.endsWith(".debug"))
        Prefs.init(app)
        Prefs.switchProfile("main")
        Prefs.put("audioLang", "por")
        Prefs.put("rokuPass", "test-password")
        Prefs.put("stremioEmail", "backup@example.invalid")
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
        val portable = Prefs.exportAll(withSecrets = false).getJSONObject("prefs")
        check(!portable.has("rokuPass") && !portable.has("stremioEmail"))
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
        exerciseSyncRevision()
        exerciseCloudProfileGuard(child.id)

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

    private fun exerciseSyncRevision() {
        Prefs.put("rokuIp", "http://192.168.1.10:8888/")
        Prefs.put("rokuSyncCode", "1234")
        Prefs.put("watched", """["tt-local"]""")
        Prefs.put("progress", "[]")
        Prefs.put("curatorUrl", "https://example.invalid")
        Prefs.put("cloudSync", "1")
        Prefs.remove("cloudSyncId")
        var posts = 0
        fun fixture(version: Int = 2, status: Int = 200, replyRevision: String = "123-456",
            remoteProfile: String = "main", duringGet: () -> Unit = {}, duringPost: () -> Unit = {}) =
            OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                check(request.url.host == "192.168.1.10" && request.url.port == 8889)
                check(request.url.queryParameter("k") == "1234" && request.url.queryParameter("v") == "2")
                val response = Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                if (request.method == "GET") {
                    check(request.url.encodedPath == "/sync.json")
                    duringGet()
                    val snapshot = JSONObject("""{"ok":true,"app":"hortencioflix-roku","watched":[],
                        "progress":[{"m":"tt-remote","v":"tt-remote","t":25,"d":100,"a":1000}],"iptvLists":[],"iptvFav":[],"addons":[]}""")
                        .put("v", version).put("profile", remoteProfile).put("revision", "123-456")
                    response.code(200).message("OK").body(snapshot.toString().toResponseBody()).build()
                } else {
                    posts++
                    check(request.url.encodedPath == "/sync")
                    val buffer = Buffer()
                    checkNotNull(request.body).writeTo(buffer)
                    val body = JSONObject(buffer.readUtf8())
                    check(body.getInt("v") == 2 && body.getString("revision") == "123-456")
                    check(body.getJSONArray("progress").getJSONObject(0).getString("m") == "tt-remote")
                    check(body.getJSONObject("prefs").getString("cloudSyncId").length == 28)
                    duringPost()
                    response.code(status).message("Fixture").body(JSONObject()
                        .put("ok", status == 200).put("v", 2).put("revision", replyRevision).toString().toResponseBody()).build()
                }
            }.build()
        check(!RokuSync.sync(fixture(version = 1)).ok && posts == 0 && Prefs.progressList().length() == 0)
        check(!RokuSync.sync(fixture(remoteProfile = "child")).ok && posts == 0)
        check(!RokuSync.sync(fixture(duringGet = { Prefs.put("watched", """["tt-local","tt-edit"]""") })).ok && posts == 0)
        check(!RokuSync.sync(fixture(status = 409)).ok && posts == 1 && Prefs.progressList().length() == 0)
        check(!RokuSync.sync(fixture(replyRevision = "123-999")).ok && posts == 2 && Prefs.progressList().length() == 0)
        check(!RokuSync.sync(fixture(duringPost = { Prefs.put("watched", """["tt-local","tt-edit","tt-post"]""") })).ok &&
            posts == 3 && Prefs.progressList().length() == 0 && Prefs.array("watched").getString(2) == "tt-post")
        check(RokuSync.sync(fixture()).ok && posts == 4 && Prefs.progressList().getJSONObject(0).getInt("t") == 25)
        check(Prefs.array("watched").getString(0) == "tt-local")
    }

    private fun exerciseCloudProfileGuard(childId: String) {
        val before = checkNotNull(Prefs.cloudSyncState())
        val original = Prefs.str("progress")
        Prefs.switchProfile(childId)
        check(Prefs.cloudSyncState() == null && Prefs.rokuSyncState() == null)
        check(!RokuSync.sync(OkHttpClient.Builder().addInterceptor { error("Secondary profile must not connect") }.build()).ok)
        val childProgress = Prefs.str("progress")
        check(!Prefs.applyCloudSync(before, org.json.JSONArray(), null, 1L))
        check(Prefs.str("progress") == childProgress)
        Prefs.switchProfile("main")
        check(!Prefs.applyCloudSync(before, org.json.JSONArray(), null, 2L))
        check(Prefs.str("progress") == original)
        val current = checkNotNull(Prefs.cloudSyncState())
        check(Prefs.applyCloudSync(current, null, null, 3L))
        check(Prefs.str("progress") == original)
    }
}
