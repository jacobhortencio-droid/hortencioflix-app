package com.hortencioflix.tv.data

import android.content.Context
import com.hortencioflix.tv.BuildConfig
import com.hortencioflix.tv.R
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.ByteString.Companion.toByteString
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.security.cert.CertificateFactory

/** Origens de distribuição fixas na compilação e certificado autenticado dentro da app. */
internal object ReleaseTransport {
    private const val REPO = "https://raw.githubusercontent.com/jacobhortencio-droid/hortencioflix-app/"
    private val client by lazy { Http.client.newBuilder().followRedirects(false).followSslRedirects(false).build() }

    fun latest(ctx: Context, channel: String, http: OkHttpClient? = null): ReleaseManifest? {
        val origin = origin(channel, ctx) ?: return null
        return try {
            // Stable 141 e 143 consultam o nome antigo e abortam no Android
            // quando encontram um manifesto. O novo caminho mantém esses clientes utilizáveis.
            val index = if (channel == "stable") "release-v2.json" else "release.json"
            val request = origin.request(index)
                .header("Cache-Control", "no-cache").build()
            val envelope = (http ?: client).newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body ?: return null
                if (body.contentLength() > ReleaseManifest.MAX_ENVELOPE) return null
                body.byteStream().readBounded(ReleaseManifest.MAX_ENVELOPE) ?: return null
            }
            authenticate(ctx, envelope, channel)
        } catch (_: IOException) {
            null
        }
    }

    fun authenticate(ctx: Context, envelope: ByteArray, channel: String): ReleaseManifest? {
        val key = ctx.resources.openRawResource(R.raw.release_certificate).use {
            CertificateFactory.getInstance("X.509").generateCertificate(it).publicKey
        }
        return ReleaseManifest.authenticate(envelope, key, channel)
    }

    /** Transfere para um ficheiro temporário do chamador, sem promover dados incompletos. */
    fun download(
        release: ReleaseManifest,
        artifact: ReleaseArtifact,
        target: File,
        checkActive: () -> Unit = {},
        onProgress: (Int) -> Unit = {},
        resume: Boolean = false,
        context: Context? = null,
        http: OkHttpClient? = null,
    ): Boolean {
        val origin = origin(release.channel, context) ?: return false
        val feed = origin.request("${artifact.file}?release=${release.commit}")
        if (release.channel != "stable") {
            return transferRequest(http ?: client, feed, artifact, target, resume, checkActive, onProgress)
        }
        val snapshot = Request.Builder().url("${REPO}refs/tags/hf-stable-artifact-${release.commit}/${artifact.file}")
        return transferRequest(http ?: client, snapshot, artifact, target, resume, checkActive, onProgress, legacy = feed)
    }

    internal fun transfer(
        client: OkHttpClient,
        url: String,
        artifact: ReleaseArtifact,
        target: File,
        resume: Boolean,
        checkActive: () -> Unit = {},
        onProgress: (Int) -> Unit = {},
        legacyUrl: String? = null,
    ): Boolean = transferRequest(client, Request.Builder().url(url), artifact, target, resume,
        checkActive, onProgress, legacyUrl?.let { Request.Builder().url(it) })

    private fun transferRequest(
        client: OkHttpClient,
        request: Request.Builder,
        artifact: ReleaseArtifact,
        target: File,
        resume: Boolean,
        checkActive: () -> Unit,
        onProgress: (Int) -> Unit,
        legacy: Request.Builder? = null,
    ): Boolean {
        return try {
            checkActive()
            var offset = if (resume) target.length() else 0
            if (offset >= artifact.size) {
                if (offset == artifact.size.toLong() && artifact.matches(target)) return true
                target.delete()
                offset = 0
            }
            fun open(builder: Request.Builder): okhttp3.Response {
                builder.header("Accept-Encoding", "identity")
                if (offset > 0) builder.header("Range", "bytes=$offset-")
                return client.newCall(builder.build()).execute()
            }
            val primary = open(request)
            val selected = if (primary.code == 404 && legacy != null) {
                primary.close()
                checkActive()
                open(legacy)
            } else primary
            selected.use { response ->
                when {
                    response.code == 200 -> offset = 0
                    response.code == 206 && offset > 0 -> {
                        if (response.header("Content-Range") != "bytes $offset-${artifact.size - 1}/${artifact.size}") return false
                    }
                    else -> return false
                }
                if (response.header("Content-Encoding")?.equals("identity", ignoreCase = true) == false) return false
                val body = response.body ?: return false
                val length = body.contentLength()
                if (length >= 0 && length != artifact.size - offset) return false
                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(64 * 1024)
                if (offset > 0) target.inputStream().use { prefix ->
                    var remaining = offset
                    while (remaining > 0) {
                        checkActive()
                        val n = prefix.read(buffer, 0, minOf(remaining, buffer.size.toLong()).toInt())
                        if (n <= 0) return false
                        digest.update(buffer, 0, n)
                        remaining -= n
                    }
                }
                var total = offset
                var lastPct = -1
                body.byteStream().use { input ->
                    FileOutputStream(target, offset > 0).use { output ->
                        while (true) {
                            checkActive()
                            val n = input.read(buffer)
                            if (n < 0) break
                            if (n > artifact.size - total) return false
                            output.write(buffer, 0, n)
                            digest.update(buffer, 0, n)
                            total += n
                            val pct = (total * 100L / artifact.size).toInt()
                            if (pct != lastPct) {
                                lastPct = pct
                                onProgress(pct)
                            }
                        }
                        if (total != artifact.size.toLong()) return false
                        output.fd.sync()
                    }
                }
                if (digest.digest().toByteString().hex() != artifact.sha256) {
                    target.delete()
                    return false
                }
                true
            }
        } catch (_: IOException) {
            false
        }
    }

    private class Origin(private val base: String, private val token: String? = null) {
        fun request(resource: String) = Request.Builder().url(base + resource).apply {
            token?.let { header("Authorization", "Bearer $it") }
        }
    }

    private fun origin(channel: String, context: Context?): Origin? = when (channel) {
        "stable" -> Origin("${REPO}apk/")
        "beta" -> context?.let(BetaAccess::token)?.let { Origin("${BuildConfig.BETA_ORIGIN}/beta/", it) }
        else -> null
    }
}
