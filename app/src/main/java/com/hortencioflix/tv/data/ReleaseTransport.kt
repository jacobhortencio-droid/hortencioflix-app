package com.hortencioflix.tv.data

import android.content.Context
import com.hortencioflix.tv.R
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.ByteString.Companion.toByteString
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.security.cert.CertificateFactory

/** Origem pública fixa. O certificado corresponde à assinatura distribuída antes desta migração. */
internal object ReleaseTransport {
    private const val REPO = "https://raw.githubusercontent.com/jacobhortencio-droid/hortencioflix-app/"
    private val client by lazy { Http.client.newBuilder().followRedirects(false).followSslRedirects(false).build() }

    fun latest(ctx: Context, channel: String): ReleaseManifest? {
        val base = origin(channel) ?: return null
        return try {
            val request = Request.Builder().url("${base}release.json")
                .header("Cache-Control", "no-cache").build()
            val envelope = client.newCall(request).execute().use { response ->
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
    ): Boolean {
        val base = origin(release.channel) ?: return false
        return transfer(client, "$base${artifact.file}?release=${release.commit}", artifact, target, resume, checkActive, onProgress)
    }

    internal fun transfer(
        client: OkHttpClient,
        url: String,
        artifact: ReleaseArtifact,
        target: File,
        resume: Boolean,
        checkActive: () -> Unit = {},
        onProgress: (Int) -> Unit = {},
    ): Boolean {
        return try {
            checkActive()
            var offset = if (resume) target.length() else 0
            if (offset >= artifact.size) {
                if (offset == artifact.size.toLong() && artifact.matches(target)) return true
                target.delete()
                offset = 0
            }
            val request = Request.Builder().url(url)
                .header("Accept-Encoding", "identity")
            if (offset > 0) request.header("Range", "bytes=$offset-")
            client.newCall(request.build()).execute().use { response ->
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

    private fun origin(channel: String): String? = when (channel) {
        "stable" -> "${REPO}apk/"
        else -> null
    }
}
