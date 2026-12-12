package com.hortencioflix.tv.data

import java.io.File
import java.io.IOException

internal data class StagedUpdate(val release: ReleaseManifest, val file: File)

/** Acesso serializado pelo atualizador. A referência local aponta para o APK autenticado. */
internal class ReleaseStaging(
    private val directory: File,
    private val authenticate: (ByteArray) -> ReleaseManifest?,
    private val isValid: (ReleaseManifest, File) -> Boolean,
) {
    private val reference = File(directory, "ready-release.json")
    private val apkName = Regex("update-[0-9]+-[a-f0-9]{64}\\.apk")

    fun ready(): StagedUpdate? {
        val release = readReference() ?: return null
        val apk = apkFile(release)
        return StagedUpdate(release, apk).takeIf { isValid(release, apk) }
    }

    fun stage(
        release: ReleaseManifest,
        onlyNew: Boolean,
        checkActive: () -> Unit,
        download: (File) -> Boolean,
    ): File? {
        val previous = readReference()
        if (previous != null && !release.canReplaceStaged(previous)) return null

        val apk = apkFile(release)
        val partial = File(directory, "download.partial.apk")
        val nextReference = File(directory, "ready-release.partial")
        try {
            if (isValid(release, apk)) {
                if (previous?.envelope == release.envelope) return apk.takeUnless { onlyNew }
            } else {
                if (!download(partial) || !isValid(release, partial)) return null
                checkActive()
                if (!partial.renameTo(apk)) return null
            }

            checkActive()
            nextReference.outputStream().use { output ->
                output.write(release.envelope.toByteArray())
                output.fd.sync()
            }
            checkActive()
            // O APK novo tem outro nome e a troca da referência no mesmo diretório é atómica em Android.
            if (!nextReference.renameTo(reference)) return null

            val previousApk = previous?.let(::apkFile)
            directory.listFiles()?.forEach {
                if (it != apk && it != previousApk && apkName.matches(it.name)) it.delete()
            }
            return apk
        } finally {
            partial.delete()
            nextReference.delete()
        }
    }

    private fun apkFile(release: ReleaseManifest) =
        File(directory, "update-${release.androidVersionCode}-${release.android.sha256}.apk")

    private fun readReference(): ReleaseManifest? = try {
        reference.inputStream().use { it.readBounded(ReleaseManifest.MAX_ENVELOPE) }?.let(authenticate)
    } catch (_: IOException) {
        null
    }
}
