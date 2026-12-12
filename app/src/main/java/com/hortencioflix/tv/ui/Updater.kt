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
import com.hortencioflix.tv.data.Http
import com.hortencioflix.tv.data.Prefs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

/** Atualização automática a partir do ramo «apk» do repositório GitHub. */
object Updater {
    private const val BASE = "https://raw.githubusercontent.com/jacobhortencio-droid/hortencioflix-app/apk/"
    private val downloadLock = Mutex()

    private fun headers(): Map<String, String> {
        val t = Prefs.str("ghToken")
        return if (t.isEmpty()) emptyMap() else mapOf("Authorization" to "token $t")
    }

    /** Número da última versão publicada (o N de 1.0.N), ou null se não for possível ler. */
    var latestName = ""
        private set

    suspend fun latest(): Int? = withContext(Dispatchers.IO) {
        if (BuildConfig.DEBUG) return@withContext null
        val txt = Http.getStringH(BASE + "version.txt?t=" + System.currentTimeMillis() / 60000, headers())?.trim()
        latestName = txt ?: ""
        txt?.substringAfterLast('.')?.toIntOrNull()
    }

    /** APK já descarregado em segundo plano (pela verificação diária), pronto a instalar. */
    private fun readyApk(ctx: Context): Pair<Int, File>? {
        val v = Prefs.str("updReady").toIntOrNull() ?: return null
        val f = File(updatesDir(ctx), "update-$v.apk")
        return if (isMatchingUpdate(ctx, f, v)) v to f else null
    }

    private fun updatesDir(ctx: Context): File {
        val d = if (Build.VERSION.SDK_INT >= 24) File(ctx.cacheDir, "updates") else File(ctx.externalCacheDir ?: ctx.cacheDir, "updates")
        d.mkdirs()
        return d
    }

    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): Set<Signature> =
        if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners.orEmpty().toSet()
        else info.signatures.orEmpty().toSet()

    @Suppress("DEPRECATION")
    private fun isMatchingUpdate(ctx: Context, file: File, version: Int): Boolean {
        if (version <= BuildConfig.VERSION_CODE || !file.isFile) return false
        return try {
            val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
            val packages = ctx.packageManager
            val candidate = packages.getPackageArchiveInfo(file.path, flags) ?: return false
            if (candidate.packageName != ctx.packageName || PackageInfoCompat.getLongVersionCode(candidate) != version.toLong()) return false
            val installedSigners = signers(packages.getPackageInfo(ctx.packageName, flags))
            installedSigners.isNotEmpty() && signers(candidate) == installedSigners
        } catch (e: Exception) {
            false
        }
    }

    /** Descarrega e confirma o APK da versão v (usado no ecrã e na verificação diária). */
    suspend fun fetch(ctx: Context, v: Int, onPct: (Int) -> Unit = {}): File? = withContext(Dispatchers.IO) {
        if (v <= BuildConfig.VERSION_CODE) return@withContext null
        downloadLock.withLock {
            val dir = updatesDir(ctx)
            val apk = File(dir, "update-$v.apk")
            if (isMatchingUpdate(ctx, apk, v)) return@withLock apk
            val partial = File(dir, "update-$v.partial.apk")
            try {
                val rb = Request.Builder().url(BASE + "Hortencioflix-android.apk?v=$v")
                for ((k, value) in headers()) rb.header(k, value)
                val expected = Http.client.newCall(rb.build()).execute().use { r ->
                    if (!r.isSuccessful) return@withLock null
                    val body = r.body ?: return@withLock null
                    val total = body.contentLength()
                    body.byteStream().use { input ->
                        partial.outputStream().use { out ->
                            val buf = ByteArray(64 * 1024)
                            var done = 0L
                            var lastPct = -1
                            while (true) {
                                ensureActive()
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                done += n
                                if (total > 0) {
                                    val pct = (done * 100 / total).toInt().coerceAtMost(100)
                                    if (pct != lastPct) { lastPct = pct; onPct(pct) }
                                }
                            }
                        }
                    }
                    total
                }
                if (expected >= 0 && partial.length() != expected) return@withLock null
                if (!isMatchingUpdate(ctx, partial, v)) return@withLock null
                ensureActive()
                if (!partial.renameTo(apk)) return@withLock null
                val updateName = Regex("update-\\d+\\.apk")
                val previousReady = "update-${Prefs.str("updReady")}.apk"
                dir.listFiles()?.forEach {
                    if (it != apk && it.name != previousReady && updateName.matches(it.name)) it.delete()
                }
                apk
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            } finally {
                partial.delete()
            }
        }
    }

    fun checkOnStart(a: FragmentActivity) {
        if (BuildConfig.DEBUG) return
        a.lifecycleScope.launch { checkOnStartInternal(a) }
    }

    private suspend fun checkOnStartInternal(a: FragmentActivity) {
        // Já há uma versão descarregada em segundo plano: só falta instalar.
        withContext(Dispatchers.IO) { readyApk(a) }?.let { (v, f) ->
            if (Prefs.str("updSkip") != v.toString()) {
                a.dialog().setTitle("Nova versão pronta a instalar")
                    .setMessage("A versão ${Prefs.str("updReadyName").ifEmpty { "nº $v" }} já foi descarregada (tens a ${BuildConfig.VERSION_NAME}).\nAs tuas definições mantêm-se.")
                    .setPositiveButton("Instalar") { _, _ -> install(a, f) }
                    .setNegativeButton("Mais tarde", null)
                    .setNeutralButton("Ignorar esta versão") { _, _ -> Prefs.put("updSkip", v.toString()) }
                    .show()
                return
            }
        }
        val last = Prefs.str("updCheck", "0").toLongOrNull() ?: 0L
        val now = System.currentTimeMillis()
        if (now - last < 3 * 3600 * 1000L) return
        Prefs.put("updCheck", now.toString())
        val v = latest() ?: return
        if (v > BuildConfig.VERSION_CODE && Prefs.str("updSkip") != v.toString()) prompt(a, v, true)
    }

    fun checkNow(a: FragmentActivity) {
        if (BuildConfig.DEBUG) {
            a.toast("As atualizações na aplicação estão disponíveis na edição de produção.")
            return
        }
        a.toast("A procurar atualizações…")
        a.lifecycleScope.launch {
            val v = latest()
            when {
                v == null -> a.dialog().setTitle("Não foi possível verificar")
                    .setMessage("O repositório da app é privado, por isso a app não consegue ler as versões novas.\n\nPara ativar as atualizações automáticas, torna o repositório público no GitHub ou cola um token de acesso em «Token GitHub para atualizações».")
                    .setPositiveButton("OK", null).show()
                v > BuildConfig.VERSION_CODE -> prompt(a, v, false)
                else -> a.toast("Já tens a versão mais recente (${BuildConfig.VERSION_NAME}).")
            }
        }
    }

    private fun prompt(a: FragmentActivity, v: Int, allowSkip: Boolean) {
        if (a.isFinishing) return
        val b = a.dialog().setTitle("Nova versão disponível")
            .setMessage("Está disponível a versão ${latestName.ifEmpty { "nº $v" }} (tens a ${BuildConfig.VERSION_NAME}).\nQueres atualizar agora? As tuas definições mantêm-se.")
            .setPositiveButton("Atualizar") { _, _ -> download(a, v) }
            .setNegativeButton("Mais tarde", null)
        if (allowSkip) b.setNeutralButton("Ignorar esta versão") { _, _ -> Prefs.put("updSkip", v.toString()) }
        b.show()
    }

    private fun download(a: FragmentActivity, v: Int) {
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
        val dlg: AlertDialog = a.dialog().setTitle("Atualizar para ${latestName.ifEmpty { "a versão nova" }}").setView(box).setCancelable(false).create()
        dlg.show()
        a.lifecycleScope.launch {
            val file = fetch(a, v) { pct -> a.runOnUiThread { bar.progress = pct; label.text = "A descarregar… $pct%" } }
            dlg.dismiss()
            if (file == null) { a.toast("Falhou a transferência (ou o ficheiro veio danificado). Tenta de novo mais tarde."); return@launch }
            install(a, file)
        }
    }

    private fun install(a: FragmentActivity, f: File) {
        if (Build.VERSION.SDK_INT >= 26 && !a.packageManager.canRequestPackageInstalls()) {
            a.toast("Autoriza a Hortêncioflix a instalar apps e volta a tocar em Atualizar.")
            try {
                a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.packageName)))
            } catch (e: ActivityNotFoundException) {
                a.toast("Ativa «Fontes desconhecidas» para a Hortêncioflix nas definições do aparelho.")
            }
            return
        }
        val uri = if (Build.VERSION.SDK_INT >= 24) FileProvider.getUriForFile(a, a.packageName + ".files", f) else Uri.fromFile(f)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            a.startActivity(i)
        } catch (e: Exception) {
            a.toast("Não foi possível abrir o instalador: ${e.message}")
        }
    }
}
