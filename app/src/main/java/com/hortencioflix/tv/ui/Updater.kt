package com.hortencioflix.tv.ui

import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.hortencioflix.tv.BuildConfig
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Prefs
import com.hortencioflix.tv.data.ReleaseManifest
import com.hortencioflix.tv.data.ReleaseStaging
import com.hortencioflix.tv.data.ReleaseTransport
import com.hortencioflix.tv.data.StagedUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import kotlin.coroutines.coroutineContext

/** Atualização do APK após validação do manifesto, ficheiro e assinatura instalada. */
object Updater {
    private val downloadLock = Mutex()
    private val packageName = ReleaseManifest.ANDROID_PACKAGE
    internal suspend fun latest(ctx: Context, http: OkHttpClient? = null): ReleaseManifest? = withContext(Dispatchers.IO) {
        if (BuildConfig.DEBUG) return@withContext null
        ReleaseTransport.latest(ctx, BuildConfig.UPDATE_CHANNEL, http)
    }

    private fun staging(ctx: Context) = ReleaseStaging(
        File(ctx.cacheDir, "signed-updates").apply { mkdirs() },
        { ReleaseTransport.authenticate(ctx, it, BuildConfig.UPDATE_CHANNEL) },
        { release, file -> isMatchingUpdate(ctx, release, file) },
    )

    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): Set<Signature> =
        if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners.orEmpty().toSet()
        else info.signatures.orEmpty().toSet()

    @Suppress("DEPRECATION")
    private fun isMatchingUpdate(ctx: Context, release: ReleaseManifest, file: File): Boolean {
        if (ctx.packageName != packageName || release.channel != BuildConfig.UPDATE_CHANNEL ||
            !release.canUpdateAndroid(BuildConfig.VERSION_CODE) || !release.android.matches(file)
        ) return false
        return try {
            val flags = if (Build.VERSION.SDK_INT >= 28) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val packages = ctx.packageManager
            val candidate = packages.getPackageArchiveInfo(file.path, flags) ?: return false
            if (candidate.packageName != packageName || candidate.versionName != release.android.version ||
                PackageInfoCompat.getLongVersionCode(candidate) != release.androidVersionCode.toLong()
            ) return false
            val installedSigners = signers(packages.getPackageInfo(packageName, flags))
            installedSigners.isNotEmpty() && signers(candidate) == installedSigners
        } catch (_: Exception) {
            false
        }
    }

    /**
     * A referência à versão anterior só muda depois de se validar e guardar o novo APK.
     * A fila de transferência tem um único escritor, incluindo a verificação periódica.
     */
    internal suspend fun fetch(
        ctx: Context,
        release: ReleaseManifest,
        onlyNew: Boolean = false,
        http: OkHttpClient? = null,
        onPct: (Int) -> Unit = {},
    ): File? = withContext(Dispatchers.IO) {
        if (BuildConfig.DEBUG || release.channel != BuildConfig.UPDATE_CHANNEL ||
            !release.canUpdateAndroid(BuildConfig.VERSION_CODE)
        ) return@withContext null
        downloadLock.withLock {
            val scope = coroutineContext
            val checkActive = { scope.ensureActive() }
            try {
                staging(ctx).stage(release, onlyNew, checkActive) { partial ->
                    ReleaseTransport.download(release, release.android, partial, checkActive, onPct, resume = true, context = ctx, http = http)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    fun checkOnStart(a: FragmentActivity) {
        if (BuildConfig.DEBUG) return
        a.lifecycleScope.launch { checkOnStartInternal(a) }
    }

    private suspend fun checkOnStartInternal(a: FragmentActivity) {
        val ready = withContext(Dispatchers.IO) { downloadLock.withLock { staging(a).ready() } }
        if (a.isFinishing) return
        if (ready != null && Prefs.str("updSkip") != ready.release.androidVersionCode.toString()) {
            val version = ready.release.android.version
            a.dialog().setTitle("Nova versão pronta a instalar")
                .setMessage("A versão $version está pronta. Tens a ${BuildConfig.VERSION_NAME}. As tuas definições mantêm-se.")
                .setPositiveButton("Instalar") { _, _ -> installVerified(a, ready) }
                .setNegativeButton("Mais tarde", null)
                .setNeutralButton("Ignorar esta versão") { _, _ -> skip(ready.release) }
                .show()
            return
        }
        val last = Prefs.str("updCheck", "0").toLongOrNull() ?: 0L
        val now = System.currentTimeMillis()
        if (now - last < 3 * 3600 * 1000L) return
        Prefs.put("updCheck", now.toString())
        val release = latest(a) ?: return
        if (release.canUpdateAndroid(BuildConfig.VERSION_CODE) &&
            Prefs.str("updSkip") != release.androidVersionCode.toString()
        ) prompt(a, release, true)
    }

    fun checkNow(a: FragmentActivity) {
        if (BuildConfig.DEBUG) {
            a.toast("As atualizações na aplicação estão disponíveis nos canais beta e estável.")
            return
        }
        a.toast("A procurar atualizações…")
        a.lifecycleScope.launch {
            val release = latest(a)
            if (a.isFinishing) return@launch
            when {
                release == null -> a.dialog().setTitle("Canal indisponível")
                    .setMessage("A publicação de um manifesto assinado disponibiliza as atualizações deste canal. Tenta novamente mais tarde.")
                    .setPositiveButton("OK", null).show()
                release.canUpdateAndroid(BuildConfig.VERSION_CODE) -> prompt(a, release, false)
                else -> a.toast("Já tens a versão mais recente (${BuildConfig.VERSION_NAME}).")
            }
        }
    }

    private fun skip(release: ReleaseManifest) = Prefs.put("updSkip", release.androidVersionCode.toString())

    private fun prompt(a: FragmentActivity, release: ReleaseManifest, allowSkip: Boolean) {
        if (a.isFinishing) return
        val b = a.dialog().setTitle("Nova versão disponível")
            .setMessage("Está disponível a versão ${release.android.version}. Tens a ${BuildConfig.VERSION_NAME}. Queres atualizar agora?")
            .setPositiveButton("Atualizar") { _, _ -> download(a, release) }
            .setNegativeButton("Mais tarde", null)
        if (allowSkip) b.setNeutralButton("Ignorar esta versão") { _, _ -> skip(release) }
        b.show()
    }

    private fun download(a: FragmentActivity, release: ReleaseManifest) {
        val box = LinearLayout(a)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(a.dp(24), a.dp(16), a.dp(24), a.dp(8))
        val label = TextView(a)
        label.text = "A descarregar…"
        label.setTextColor(a.themeColor(R.attr.hfText))
        val bar = ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal)
        bar.max = 100
        box.addView(label)
        box.addView(bar)
        val dlg: AlertDialog = a.dialog().setTitle("Atualizar para ${release.android.version}")
            .setView(box).setCancelable(false).create()
        dlg.show()
        a.lifecycleScope.launch {
            val file = try {
                fetch(a, release) { pct -> a.runOnUiThread { bar.progress = pct; label.text = "A descarregar… $pct%" } }
            } finally {
                dlg.dismiss()
            }
            if (a.isFinishing) return@launch
            if (file == null) {
                a.toast("Falhou a transferência ou a verificação da atualização. Tenta de novo mais tarde.")
                return@launch
            }
            installVerified(a, StagedUpdate(release, file))
        }
    }

    private fun installVerified(a: FragmentActivity, staged: StagedUpdate) {
        a.lifecycleScope.launch {
            val verified = withContext(Dispatchers.IO) { isMatchingUpdate(a, staged.release, staged.file) }
            if (a.isFinishing) return@launch
            if (verified) install(a, staged.file)
            else a.toast("Verifica novamente se existe uma atualização disponível.")
        }
    }

    private fun install(a: FragmentActivity, f: File) {
        if (Build.VERSION.SDK_INT >= 26 && !a.packageManager.canRequestPackageInstalls()) {
            a.toast("Autoriza a Hortêncioflix a instalar apps e volta a tocar em Atualizar.")
            try {
                a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.packageName)))
            } catch (_: ActivityNotFoundException) {
                a.toast("Ativa «Fontes desconhecidas» para a Hortêncioflix nas definições do aparelho.")
            }
            return
        }
        try {
            val uri = FileProvider.getUriForFile(a, a.packageName + ".files", f)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            a.startActivity(intent)
        } catch (_: Exception) {
            a.toast("O instalador está indisponível.")
        }
    }
}
