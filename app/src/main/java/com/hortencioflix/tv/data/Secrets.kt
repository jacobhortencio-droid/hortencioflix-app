package com.hortencioflix.tv.data

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Guarda chaves e tokens cifrados com uma chave que fica no Android Keystore (não sai do aparelho).
 * Expõe estados explícitos de saúde criptográfica para evitar gravação silenciosa em texto simples
 * e permitir recuperação segura através da UI e de cópias de segurança cifradas (BackupCrypto).
 */
object Secrets {
    private const val ALIAS = "hortencioflix_secrets"
    private const val PREFIX = "enc1:"

    sealed class CryptoState {
        object Ok : CryptoState()
        object Unavailable : CryptoState()
        data class CryptoError(val reason: String) : CryptoState()
    }

    sealed class EncryptResult {
        data class Ok(val value: String) : EncryptResult()
        data class Failed(val state: CryptoState) : EncryptResult()
    }

    sealed class DecryptResult {
        data class Ok(val value: String) : DecryptResult()
        object MissingKey : DecryptResult()
        data class Corrupted(val reason: String) : DecryptResult()
    }

    @Volatile
    var lastState: CryptoState = CryptoState.Ok
        private set

    @Volatile
    var failureCount: Int = 0
        private set

    private fun recordFailure(state: CryptoState) {
        lastState = state
        failureCount++
    }

    private fun key(): SecretKey? {
        if (Build.VERSION.SDK_INT < 23) {
            recordFailure(CryptoState.Unavailable)
            return null
        }
        return try {
            val ks = KeyStore.getInstance("AndroidKeyStore")
            ks.load(null)
            val k = (ks.getKey(ALIAS, null) as? SecretKey) ?: run {
                val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
                g.init(
                    KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build()
                )
                g.generateKey()
            }
            lastState = CryptoState.Ok
            k
        } catch (e: Throwable) {
            recordFailure(CryptoState.CryptoError(e.javaClass.simpleName + ": " + (e.message ?: "keystore")))
            null
        }
    }

    fun isEncrypted(s: String) = s.startsWith(PREFIX)

    /**
     * Cifragem explícita que nunca faz fallback silencioso para texto simples em caso de erro.
     * Usada por `Prefs.putSecretSafe` e `encryptStrict`.
     */
    fun encryptResult(plain: String): EncryptResult {
        if (plain.isEmpty() || isEncrypted(plain)) return EncryptResult.Ok(plain)
        val k = key() ?: return EncryptResult.Failed(
            if (lastState is CryptoState.Ok) CryptoState.Unavailable else lastState
        )
        return try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, k)
            lastState = CryptoState.Ok
            EncryptResult.Ok(PREFIX + Hex.enc(c.iv + c.doFinal(plain.toByteArray(Charsets.UTF_8))))
        } catch (e: Throwable) {
            val err = CryptoState.CryptoError(e.javaClass.simpleName + ": " + (e.message ?: "encrypt"))
            recordFailure(err)
            EncryptResult.Failed(err)
        }
    }

    /** Política pura (testável na JVM) para aplicar uma operação de cifragem sem sobrescrever com texto simples. */
    fun applyEncryptPolicy(
        plain: String,
        existingStored: String,
        encryptFn: (String) -> EncryptResult
    ): Pair<String, EncryptResult> {
        if (plain.isEmpty()) return "" to EncryptResult.Ok("")
        return when (val r = encryptFn(plain)) {
            is EncryptResult.Ok -> r.value to r
            is EncryptResult.Failed -> existingStored to r
        }
    }

    /** Decifragem explícita que distingue chave ausente de dados corrompidos. */
    fun decryptResult(stored: String): DecryptResult {
        if (!isEncrypted(stored)) return DecryptResult.Ok(stored)
        val k = key() ?: return DecryptResult.MissingKey
        return try {
            val raw = Hex.dec(stored.removePrefix(PREFIX))
            if (raw.size <= 12) {
                val err = DecryptResult.Corrupted("payload_too_short")
                recordFailure(CryptoState.CryptoError(err.reason))
                return err
            }
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, raw, 0, 12))
            lastState = CryptoState.Ok
            DecryptResult.Ok(String(c.doFinal(raw, 12, raw.size - 12), Charsets.UTF_8))
        } catch (e: Throwable) {
            val reason = e.javaClass.simpleName + ": " + (e.message ?: "decrypt")
            recordFailure(CryptoState.CryptoError(reason))
            DecryptResult.Corrupted(reason)
        }
    }

    /** Cifra o texto; se o aparelho não suportar, devolve o texto como está (compatibilidade com chamadores antigos). */
    fun encrypt(plain: String): String = when (val r = encryptResult(plain)) {
        is EncryptResult.Ok -> r.value
        is EncryptResult.Failed -> plain
    }

    /** Decifra; texto antigo (sem cifra) passa tal e qual. Se a chave se perdeu, devolve vazio. */
    fun decrypt(stored: String): String = when (val r = decryptResult(stored)) {
        is DecryptResult.Ok -> r.value
        is DecryptResult.MissingKey, is DecryptResult.Corrupted -> ""
    }

    fun needsRecovery(): Boolean = lastState !is CryptoState.Ok
}

object Hex {
    fun enc(b: ByteArray): String {
        val sb = StringBuilder(b.size * 2)
        for (x in b) { val v = x.toInt() and 0xff; sb.append("0123456789abcdef"[v shr 4]).append("0123456789abcdef"[v and 15]) }
        return sb.toString()
    }
    fun dec(s: String): ByteArray = ByteArray(s.length / 2) { ((Character.digit(s[it * 2], 16) shl 4) or Character.digit(s[it * 2 + 1], 16)).toByte() }
}

/** Cópia de segurança protegida por palavra-passe (PBKDF2 + AES-GCM). Funciona em qualquer aparelho. */
object BackupCrypto {
    private const val ITER = 120_000

    private fun derive(pass: String, salt: ByteArray): javax.crypto.spec.SecretKeySpec {
        val f = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
        val k = f.generateSecret(javax.crypto.spec.PBEKeySpec(pass.toCharArray(), salt, ITER, 256))
        return javax.crypto.spec.SecretKeySpec(k.encoded, "AES")
    }

    fun encrypt(json: String, pass: String): String {
        val rnd = java.security.SecureRandom()
        val salt = ByteArray(16).also { rnd.nextBytes(it) }
        val iv = ByteArray(12).also { rnd.nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, derive(pass, salt), GCMParameterSpec(128, iv))
        val data = c.doFinal(json.toByteArray(Charsets.UTF_8))
        return org.json.JSONObject().put("app", "hortencioflix").put("enc", 1)
            .put("salt", Hex.enc(salt)).put("iv", Hex.enc(iv)).put("data", Hex.enc(data)).toString()
    }

    /** Devolve o JSON original, ou null se a palavra-passe estiver errada. */
    fun decrypt(wrapper: org.json.JSONObject, pass: String): String? = try {
        val salt = wrapper.getString("salt").backupHex(32, 32)
        val iv = wrapper.getString("iv").backupHex(24, 24)
        val data = wrapper.getString("data").backupHex(32, BackupSnapshot.MAX_BYTES)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, derive(pass, salt), GCMParameterSpec(128, iv))
        String(c.doFinal(data), Charsets.UTF_8)
    } catch (e: Exception) { null }

    private fun String.backupHex(min: Int, max: Int): ByteArray {
        require(length in min..max && length % 2 == 0 && all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' })
        return Hex.dec(this)
    }
}
