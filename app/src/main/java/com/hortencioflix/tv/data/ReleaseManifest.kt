package com.hortencioflix.tv.data

import okio.ByteString
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature

/** Dados da distribuição autenticados antes de serem usados pelo atualizador. */
internal class ReleaseManifest private constructor(
    val channel: String,
    val commit: String,
    val androidVersionCode: Int,
    val android: ReleaseArtifact,
    val roku: ReleaseArtifact,
    val envelope: ByteString,
) {
    fun canUpdateAndroid(installedCode: Int) = androidVersionCode > installedCode

    fun canReplaceStaged(current: ReleaseManifest): Boolean =
        channel == current.channel && (androidVersionCode > current.androidVersionCode ||
            (androidVersionCode == current.androidVersionCode && commit == current.commit && android == current.android))

    fun canUpdateRoku(installed: String?): Boolean = installed == null ||
        compareRokuVersions(roku.version, installed)?.let { it > 0 } == true

    companion object {
        const val MAX_ENVELOPE = 16 * 1024
        const val ANDROID_PACKAGE = "com.hortencioflix.tv"
        private const val MAX_APK = 160 * 1024 * 1024
        private const val MAX_ROKU_ZIP = 16 * 1024 * 1024
        private val commitPattern = Regex("[a-f0-9]{40}")
        private val digestPattern = Regex("[a-f0-9]{64}")
        private val versionPattern = Regex("(?:0|[1-9][0-9]{0,9})(?:\\.(?:0|[1-9][0-9]{0,9})){2}")
        // O envelope tem apenas dois campos Base64. A validação plana evita processar JSON
        // arbitrário antes de demonstrar a autenticidade do payload.
        private val envelopePattern = Regex(
            """\s*\{\s*"(payload|signature)"\s*:\s*"([A-Za-z0-9+/=]+)"\s*,\s*"(payload|signature)"\s*:\s*"([A-Za-z0-9+/=]+)"\s*\}\s*"""
        )

        fun authenticate(envelope: ByteArray, key: PublicKey, channel: String): ReleaseManifest? {
            if (channel != "stable" && channel != "beta" || envelope.size !in 1..MAX_ENVELOPE) return null
            val fields = envelopePattern.matchEntire(envelope.toString(Charsets.UTF_8))?.destructured ?: return null
            val (firstKey, firstValue, secondKey, secondValue) = fields
            if (firstKey == secondKey) return null
            val payload = decodeCanonical(if (firstKey == "payload") firstValue else secondValue) ?: return null
            val signature = decodeCanonical(if (firstKey == "signature") firstValue else secondValue) ?: return null
            return try {
                val verifier = Signature.getInstance("SHA256withRSA")
                verifier.initVerify(key)
                verifier.update(payload)
                if (!verifier.verify(signature)) return null

                val json = JSONObject(payload.toString(Charsets.UTF_8))
                if (json.get("schema") != 1 || json.get("channel") != channel) return null
                val commit = (json.get("commit") as? String)?.takeIf(commitPattern::matches) ?: return null

                val androidJson = json.getJSONObject("android")
                if (androidJson.get("packageName") != ANDROID_PACKAGE) return null
                val code = (androidJson.get("versionCode") as? Int)?.takeIf { it > 0 } ?: return null
                val android = artifact(androidJson, "Hortencioflix-android.apk", MAX_APK) ?: return null
                val suffix = if (channel == "beta") "-beta" else ""
                val baseVersion = android.version.removeSuffix(suffix)
                if (versionParts(baseVersion) == null || android.version != baseVersion + suffix) return null

                val roku = artifact(json.getJSONObject("roku"), "Hortencioflix-roku.zip", MAX_ROKU_ZIP) ?: return null
                if (versionParts(roku.version) == null) return null

                ReleaseManifest(channel, commit, code, android, roku, envelope.toByteString())
            } catch (_: GeneralSecurityException) {
                null
            } catch (_: JSONException) {
                null
            }
        }

        fun compareRokuVersions(left: String, right: String): Int? {
            val a = versionParts(left) ?: return null
            val b = versionParts(right) ?: return null
            for (i in a.indices) {
                val result = a[i].compareTo(b[i])
                if (result != 0) return result
            }
            return 0
        }

        private fun versionParts(value: String): List<Int>? {
            if (!versionPattern.matches(value)) return null
            return value.split('.').map { it.toIntOrNull() ?: return null }
        }

        private fun artifact(json: JSONObject, filename: String, maxSize: Int): ReleaseArtifact? {
            if (json.get("file") != filename) return null
            val version = json.get("version") as? String ?: return null
            val sha = (json.get("sha256") as? String)?.takeIf(digestPattern::matches) ?: return null
            val size = (json.get("size") as? Int)?.takeIf { it in 1..maxSize } ?: return null
            return ReleaseArtifact(version, filename, sha, size)
        }

        private fun decodeCanonical(value: String): ByteArray? =
            value.decodeBase64()?.takeIf { it.base64() == value }?.toByteArray()
    }
}

internal data class ReleaseArtifact(val version: String, val file: String, val sha256: String, val size: Int) {
    fun matches(file: File): Boolean {
        if (!file.isFile || file.length() != size.toLong()) return false
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val count = file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                var total = 0
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    if (n > size - total) return false
                    digest.update(buffer, 0, n)
                    total += n
                }
                total
            }
            count == size && digest.digest().toByteString().hex() == sha256
        } catch (_: java.io.IOException) {
            false
        }
    }
}

internal fun InputStream.readBounded(maxSize: Int): ByteArray? {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(minOf(maxSize, 4096))
    while (true) {
        val read = read(buffer)
        if (read < 0) return out.toByteArray()
        if (read > maxSize - out.size()) return null
        out.write(buffer, 0, read)
    }
}

/** Confirma versão interna do pacote Roku após autenticar e verificar o ficheiro. */
internal fun ReleaseArtifact.matchesRokuVersion(zip: File): Boolean = try {
    java.util.zip.ZipFile(zip).use { archive ->
        val manifests = archive.entries().asSequence().filter { it.name == "manifest" }.take(2).toList()
        if (manifests.size != 1 || manifests.single().isDirectory) false
        else {
            val data = archive.getInputStream(manifests.single()).use { it.readBounded(8 * 1024) }
            if (data == null) false else {
                val properties = java.util.Properties()
                data.inputStream().reader(Charsets.UTF_8).use { properties.load(it) }
                listOf("major_version", "minor_version", "build_version").map {
                    properties.getProperty(it)?.trim()?.toIntOrNull()
                }.joinToString(".") == version
            }
        }
    }
} catch (_: java.io.IOException) {
    false
} catch (_: IllegalArgumentException) {
    false
}
