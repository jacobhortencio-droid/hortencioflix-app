package com.hortencioflix.tv

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import android.util.Base64
import com.hortencioflix.tv.data.ReleaseTransport

/** Exercises the signed updater on Android's native regex and crypto implementations. */
class ReleaseManifestInstrumentation : Instrumentation() {
    private lateinit var envelope: String

    override fun onCreate(arguments: Bundle) {
        super.onCreate(arguments)
        envelope = arguments.getString("envelope").orEmpty()
        start()
    }

    override fun onStart() {
        val result = Bundle()
        try {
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
            result.putString("stream", "PASS_ANDROID_RELEASE_MANIFEST")
            finish(Activity.RESULT_OK, result)
        } catch (error: Throwable) {
            result.putString("stream", error.stackTraceToString())
            finish(Activity.RESULT_CANCELED, result)
        }
    }
}
