package com.hortencioflix.tv

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import android.util.Base64
import com.hortencioflix.tv.data.ReleaseTransport
import com.hortencioflix.tv.ui.Updater
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

/** Exercises the signed updater on Android's native regex and crypto implementations. */
class ReleaseManifestInstrumentation : Instrumentation() {
    private lateinit var envelope: String
    private var cycle = false
    private var rokuBackup = false

    override fun onCreate(arguments: Bundle) {
        super.onCreate(arguments)
        envelope = arguments.getString("envelope").orEmpty()
        cycle = arguments.getString("cycle") == "true"
        rokuBackup = arguments.getString("rokuBackup") == "true"
        start()
    }

    override fun onStart() {
        val result = Bundle()
        try {
            val marker = if (rokuBackup) {
                RokuBackupRuntime.exercise(targetContext.applicationContext as android.app.Application)
                "PASS_ANDROID_ROKU_BACKUP"
            } else if (cycle) {
                exerciseUpdate()
                "PASS_ANDROID_UPDATE_CYCLE"
            } else {
                exerciseManifest()
                "PASS_ANDROID_RELEASE_MANIFEST"
            }
            result.putString("stream", marker + "\n")
            finish(Activity.RESULT_OK, result)
        } catch (error: Throwable) {
            result.putString("stream", error.stackTraceToString())
            finish(Activity.RESULT_CANCELED, result)
        }
    }

    private fun exerciseManifest() {
        val bytes = Base64.decode(envelope, Base64.DEFAULT)
        val release = checkNotNull(ReleaseTransport.authenticate(targetContext, bytes, "stable"))
        check(release.androidVersionCode == 143)
        check(release.android.version == "1.9.143")
        check(release.commit == "2a45bb237cf91aaf7d3816f161e069d0984716b6")
        check(ReleaseTransport.authenticate(targetContext, bytes, "beta") == null)
        val tampered = bytes.toString(Charsets.UTF_8)
            .replace(Regex("(\"signature\"\\s*:\\s*\")([A-Za-z0-9+/])")) {
                it.groupValues[1] + if (it.groupValues[2] == "A") "B" else "A"
            }
        check(!tampered.toByteArray().contentEquals(bytes))
        check(ReleaseTransport.authenticate(targetContext, tampered.toByteArray(), "stable") == null)
        for (invalid in listOf("", "{", "{}", """{"payload":"YQ==","payload":"YQ=="}""",
            bytes.toString(Charsets.UTF_8).dropLast(2),
        )) {
            check(ReleaseTransport.authenticate(targetContext, invalid.toByteArray(), "stable") == null)
        }
        check(!release.canUpdateAndroid(143))
        check(!release.canUpdateAndroid(144))
    }

    // The emulator stays offline. The interceptor models the stable HTTPS
    // origin inside this test process, using APK and envelope signed by CI.
    private fun exerciseUpdate() = runBlocking {
        val ctx = targetContext
        val manifest = context.assets.open("update-fixture/release.json").use { it.readBytes() }
        val apk = context.assets.open("update-fixture/Hortencioflix-android.apk").use { it.readBytes() }
        val prefix = 131_072
        val requests = mutableListOf<String>()
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            check(request.url.isHttps && request.url.host == "raw.githubusercontent.com")
            val response = Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
            when {
                request.url.encodedPath.endsWith("/apk/release-v2.json") -> {
                    requests.add("index")
                    response.code(200).message("OK").body(manifest.toResponseBody()).build()
                }
                request.url.encodedPath.contains("/refs/tags/hf-stable-artifact-") -> {
                    check(request.header("Accept-Encoding") == "identity")
                    val range = request.header("Range")
                    requests.add(range ?: "full")
                    if (range == null) {
                        response.code(200).message("Interrupted").body(object : ResponseBody() {
                            override fun contentType() = null
                            override fun contentLength() = apk.size.toLong()
                            override fun source() = buffer
                            private val buffer = Buffer().write(apk, 0, prefix)
                        }).build()
                    } else {
                        check(range == "bytes=$prefix-")
                        response.code(206).message("Partial Content")
                            .header("Content-Range", "bytes $prefix-${apk.lastIndex}/${apk.size}")
                            .body(apk.copyOfRange(prefix, apk.size).toResponseBody()).build()
                    }
                }
                else -> error("Unexpected test request: ${request.url.encodedPath}")
            }
        }.build()
        val release = checkNotNull(Updater.latest(ctx, http))
        check(release.canUpdateAndroid(BuildConfig.VERSION_CODE))
        check(Updater.fetch(ctx, release, http = http) == null)
        val staged = checkNotNull(Updater.fetch(ctx, release, http = http))
        check(release.android.matches(staged))
        check(requests == listOf("index", "full", "bytes=$prefix-"))
    }
}
