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
    private val partialName = Regex("update-[0-9]+-[a-f0-9]{64}\\.partial\\.apk")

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
        val partial = File(directory, apk.nameWithoutExtension + ".partial.apk")
        val nextReference = File(directory, "ready-release.partial")
        try {
            directory.listFiles()?.forEach {
                if (it != partial && partialName.matches(it.name)) it.delete()
            }
            File(directory, "download.partial.apk").delete()
            if (isValid(release, apk)) {
                partial.delete()
                if (previous?.envelope == release.envelope) return apk.takeUnless { onlyNew }
            } else {
                if (!download(partial)) return null
                if (!isValid(release, partial)) {
                    partial.delete()
                    return null
                }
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
