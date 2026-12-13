package com.hortencioflix.tv

import com.hortencioflix.tv.data.ReleaseManifest
import com.hortencioflix.tv.data.ReleaseStaging
import java.io.File
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.util.Base64
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReleaseManifestTest {
    @get:Rule val folder = TemporaryFolder()

    companion object {
        private val signer = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        private val other = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    }

    private fun envelope(code: Int, bytes: ByteArray, channel: String = "stable"): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        val name = "1.9.$code" + if (channel == "beta") "-beta" else ""
        val payload = """{"schema":1,"channel":"$channel","commit":"${"a".repeat(40)}","android":{"version":"$name","versionCode":$code,"packageName":"com.hortencioflix.tv","file":"Hortencioflix-android.apk","sha256":"$digest","size":${bytes.size}},"roku":{"version":"0.22.3","file":"Hortencioflix-roku.zip","sha256":"$digest","size":${bytes.size}}}""".toByteArray()
        val signature = Signature.getInstance("SHA256withRSA").apply {
            initSign(signer.private)
            update(payload)
        }.sign()
        val codec = Base64.getEncoder()
        return JSONObject().put("payload", codec.encodeToString(payload))
            .put("signature", codec.encodeToString(signature)).toString().toByteArray()
    }

    private fun authenticate(data: ByteArray) = ReleaseManifest.authenticate(data, signer.public, "stable")

    @Test fun requiresAuthenticityChannelAndProgress() {
        val signed = envelope(137, byteArrayOf(1))
        val manifest = authenticate(signed)!!
        assertTrue(manifest.canUpdateAndroid(135))
        assertFalse(manifest.canUpdateAndroid(137))
        assertFalse(manifest.canUpdateRoku("0.22.3"))
        assertNull(ReleaseManifest.authenticate(signed, other.public, "stable"))
        assertNull(ReleaseManifest.authenticate(signed, signer.public, "beta"))
        assertNotNull(ReleaseManifest.authenticate(envelope(136, byteArrayOf(1), "beta"), signer.public, "beta"))
        val tampered = JSONObject(signed.toString(Charsets.UTF_8))
        val original = Base64.getDecoder().decode(tampered.getString("payload"))
        val altered = original.toString(Charsets.UTF_8).replace("1.9.137", "1.9.139")
        tampered.put("payload", Base64.getEncoder().encodeToString(altered.toByteArray()))
        assertNull(authenticate(tampered.toString().toByteArray()))
    }

    @Test fun interruptedDownloadPreservesPriorVerifiedUpdateAndCanRetry() {
        val oldBytes = byteArrayOf(1, 2)
        val newBytes = byteArrayOf(3, 4, 5)
        val old = authenticate(envelope(137, oldBytes))!!
        val next = authenticate(envelope(138, newBytes))!!
        val staging = ReleaseStaging(folder.root, ::authenticate) { manifest, file -> manifest.android.matches(file) }
        fun stage(manifest: ReleaseManifest, bytes: ByteArray, success: Boolean): File? =
            staging.stage(manifest, onlyNew = false, checkActive = {}) { file -> file.writeBytes(bytes); success }

        assertNotNull(stage(old, oldBytes, true))
        assertNull(stage(next, newBytes.copyOf(1), false))
        val partial = folder.root.listFiles()!!.single { it.name.endsWith(".partial.apk") }
        assertArrayEquals(newBytes.copyOf(1), partial.readBytes())
        assertNull(stage(next, oldBytes, true))
        assertEquals(137, staging.ready()!!.release.androidVersionCode)
        assertFalse(partial.exists())
        assertNull(stage(next, newBytes.copyOf(1), false))
        assertNotNull(staging.stage(next, onlyNew = false, checkActive = {}) {
            assertEquals(partial, it)
            assertArrayEquals(newBytes.copyOf(1), it.readBytes())
            it.appendBytes(newBytes.copyOfRange(1, newBytes.size))
            true
        })
        assertFalse(partial.exists())
        assertEquals(138, staging.ready()!!.release.androidVersionCode)
        assertNull(stage(old, oldBytes, true))
        assertArrayEquals(newBytes, staging.ready()!!.file.readBytes())
    }
}
