package com.hortencioflix.tv

import com.hortencioflix.tv.data.Secrets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretsPolicyTest {
    @Test
    fun encryptPolicyPreservesExistingCiphertextOnFailure() {
        val existingCipher = "enc1:deadbeef"
        val (stored, result) = Secrets.applyEncryptPolicy(
            plain = "new-secret-token",
            existingStored = existingCipher
        ) { Secrets.EncryptResult.Failed(Secrets.CryptoState.Unavailable) }

        assertEquals(existingCipher, stored)
        assertTrue(result is Secrets.EncryptResult.Failed)
        assertEquals(Secrets.CryptoState.Unavailable, (result as Secrets.EncryptResult.Failed).state)
    }

    @Test
    fun encryptPolicyNeverWritesPlaintextOnCryptoError() {
        val (stored, result) = Secrets.applyEncryptPolicy(
            plain = "sensitive-password",
            existingStored = ""
        ) { Secrets.EncryptResult.Failed(Secrets.CryptoState.CryptoError("KeystoreBroken")) }

        assertEquals("", stored)
        assertTrue(result is Secrets.EncryptResult.Failed)
        assertTrue((result as Secrets.EncryptResult.Failed).state is Secrets.CryptoState.CryptoError)
    }

    @Test
    fun encryptPolicyStoresEncryptedValueOnSuccess() {
        val (stored, result) = Secrets.applyEncryptPolicy(
            plain = "my-token",
            existingStored = "enc1:old"
        ) { Secrets.EncryptResult.Ok("enc1:newcipher") }

        assertEquals("enc1:newcipher", stored)
        assertTrue(result is Secrets.EncryptResult.Ok)
    }

    @Test
    fun encryptPolicyAllowsExplicitClear() {
        val (stored, result) = Secrets.applyEncryptPolicy(
            plain = "",
            existingStored = "enc1:old"
        ) { Secrets.EncryptResult.Failed(Secrets.CryptoState.Unavailable) }

        assertEquals("", stored)
        assertTrue(result is Secrets.EncryptResult.Ok)
    }
}
