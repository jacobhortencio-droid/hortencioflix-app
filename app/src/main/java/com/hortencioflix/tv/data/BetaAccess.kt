package com.hortencioflix.tv.data

import android.content.Context
import android.util.AtomicFile
import com.hortencioflix.tv.BuildConfig
import java.io.File
import java.io.IOException

/** Credencial individual beta, cifrada no aparelho e excluída de cópias de segurança. */
internal object BetaAccess {
    private val format = Regex("[0-9a-f]{64}")
    val enabled get() = BuildConfig.UPDATE_CHANNEL == "beta" && BuildConfig.BETA_ORIGIN.isNotEmpty()

    private fun storage(context: Context) = AtomicFile(File(context.noBackupFilesDir, "beta-access"))

    @Synchronized
    fun token(context: Context): String? {
        if (!enabled) return null
        return try {
            val stored = storage(context).openRead().use { it.readBounded(512) }?.toString(Charsets.UTF_8)
            stored?.takeIf(Secrets::isEncrypted)?.let(Secrets::decrypt)?.takeIf(format::matches)
        } catch (_: IOException) {
            null
        }
    }

    @Synchronized
    fun save(context: Context, token: String): Boolean {
        if (!enabled || !format.matches(token)) return false
        val encrypted = Secrets.encrypt(token)
        if (!Secrets.isEncrypted(encrypted)) return false
        val file = storage(context)
        val output = try { file.startWrite() } catch (_: IOException) { return false }
        return try {
            output.write(encrypted.toByteArray())
            file.finishWrite(output)
            true
        } catch (_: IOException) {
            file.failWrite(output)
            false
        }
    }

    @Synchronized
    fun remove(context: Context) = storage(context).delete()
}
