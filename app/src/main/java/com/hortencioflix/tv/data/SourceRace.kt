package com.hortencioflix.tv.data

import android.os.SystemClock
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** Cancellable, bounded source verification; the player's scope owns every in-flight call. */
object SourceRace {
    data class Check(val ok: Boolean, val verdict: String, val finalUrl: String, val sizeBytes: Long,
        val ms: Long, val hls: Boolean = false, val uncertain: Boolean = false)

    private val client: OkHttpClient by lazy {
        Http.client.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(18, TimeUnit.SECONDS)
            .followRedirects(true).followSslRedirects(true)
            .build()
    }

    private fun request(s: StreamItem): Request {
        val b = Request.Builder().url(s.url).header("User-Agent", Http.UA)
        for ((k, v) in s.headers) b.header(k, v)
        return b.header("Range", "bytes=0-1023").header("Accept-Encoding", "identity").build()
    }

    private fun response(s: StreamItem, type: String, r: Response, t0: Long): Check {
        val contentType = r.header("Content-Type").orEmpty()
        val total = r.header("Content-Range")?.substringAfterLast('/')?.trim()?.toLongOrNull()
            ?: if (r.code == 200) r.header("Content-Length")?.toLongOrNull() ?: -1L else -1L
        val final = r.request.url.toString()
        val prefix = if (r.isSuccessful && (hlsMimeType(contentType) || hasHlsPlaylistPath(final)))
            r.peekBody(1024L).string() else ""
        val verdict = sourceProbeVerdict(r.code, contentType, final, prefix, total, type, SourcePicker.isDebrid(s.name))
        return Check(verdict.ok, verdict.reason, final, total, SystemClock.elapsedRealtime() - t0,
            verdict.hls, verdict.uncertain)
    }

    private fun failure(s: StreamItem, t0: Long, error: Exception): Check {
        val timeout = error is java.io.InterruptedIOException
        return Check(false, if (timeout) "não respondeu a tempo" else error.javaClass.simpleName,
            s.url, -1, SystemClock.elapsedRealtime() - t0, uncertain = error is IOException)
    }

    /** Kept for callers needing a synchronous check. */
    fun check(s: StreamItem, type: String): Check {
        val t0 = SystemClock.elapsedRealtime()
        return try {
            client.newCall(request(s)).execute().use { response(s, type, it, t0) }
        } catch (e: Exception) { failure(s, t0, e) }
    }

    private suspend fun checkAsync(s: StreamItem, type: String): Check = suspendCancellableCoroutine { continuation ->
        val t0 = SystemClock.elapsedRealtime()
        val call = try { client.newCall(request(s)) } catch (e: Exception) {
            continuation.resume(failure(s, t0, e))
            return@suspendCancellableCoroutine
        }
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) continuation.resume(failure(s, t0, e))
            }
            override fun onResponse(call: Call, r: Response) {
                val result = try {
                    r.use {
                        if (!continuation.isActive) return
                        response(s, type, it, t0)
                    }
                } catch (e: Exception) { failure(s, t0, e) }
                if (continuation.isActive) continuation.resume(result)
            }
        })
    }

    data class Pick(val index: Int, val check: Check?, val failed: Map<Int, Check>)

    /** Respect preference order, a 2.5s grace period, a total budget and at most 3 calls per race. */
    suspend fun pick(streams: List<StreamItem>, order: List<Int>, type: String, parallel: Int = 3,
        budgetMs: Long = 20_000, strictFirst: Boolean = false,
        onProgress: (String) -> Unit = {}): Pick = coroutineScope {
        val cand = order.filter { it in streams.indices }.distinct().take(8)
        if (cand.isEmpty() || budgetMs <= 0) return@coroutineScope Pick(-1, null, emptyMap())
        val cap = parallel.coerceIn(1, 3)
        val jobs = LinkedHashMap<Int, Deferred<Check>>()
        val doneAt = HashMap<Int, Long>()
        val failed = LinkedHashMap<Int, Check>()
        val t0 = SystemClock.elapsedRealtime()
        var next = 0
        fun launchMore() {
            while (next < cand.size && jobs.count { !it.value.isCompleted } < cap) {
                val i = cand[next++]
                jobs[i] = async { checkAsync(streams[i], type) }
            }
        }
        try {
            launchMore()
            onProgress("A testar as melhores fontes…")
            while (true) {
                val now = SystemClock.elapsedRealtime()
                for ((i, j) in jobs) if (j.isCompleted && i !in doneAt) {
                    doneAt[i] = now
                    val c = j.await()
                    if (!c.ok) failed[i] = c
                }
                for (i in cand) {
                    val j = jobs[i] ?: break
                    if (!j.isCompleted) break
                    val c = j.await()
                    if (c.ok) return@coroutineScope Pick(i, c, failed)
                }
                val firstDone = jobs[cand[0]]?.isCompleted == true
                val good = if (strictFirst && !firstDone) null else cand.firstOrNull { i ->
                    jobs[i]?.isCompleted == true && failed[i] == null && now - (doneAt[i] ?: now) >= 2500
                }
                if (good != null) return@coroutineScope Pick(good, jobs.getValue(good).await(), failed)
                val remaining = budgetMs - (now - t0)
                if (remaining <= 0) break
                launchMore()
                if (next >= cand.size && jobs.values.all { it.isCompleted }) {
                    // Process the last completed calls on the next iteration.
                    if (jobs.keys.all { it in doneAt }) break
                }
                if (failed.isNotEmpty()) onProgress("A testar fontes… (${failed.size} sem confirmação)")
                delay(minOf(120L, remaining))
            }
            Pick(-1, null, failed)
        } finally {
            jobs.values.forEach { if (!it.isCompleted) it.cancel() }
        }
    }
}
