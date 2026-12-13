package com.hortencioflix.tv.data

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Short guide for visible Xtream channels. Bounded workers, queue, cache and response bodies. */
object XtreamNow {
    data class Now(val title: String, val start: Long, val end: Long)

    private data class Entry(val loadedAt: Long, val items: List<Epg.Prog>?)
    private val lock = Any()
    private val cache = LinkedHashMap<String, Entry>(64, 0.75f, true)
    private val pending = HashMap<String, MutableList<() -> Unit>>()
    private val pool = ThreadPoolExecutor(3, 3, 0L, TimeUnit.MILLISECONDS, ArrayBlockingQueue(24))
    private val main = Handler(Looper.getMainLooper())
    private val client by lazy {
        Http.client.newBuilder().connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS).callTimeout(12, TimeUnit.SECONDS).build()
    }
    private const val TTL = 10 * 60_000L
    private const val EMPTY_TTL = 30_000L
    private const val CACHE_SIZE = 512
    private const val MAX_CALLBACKS = 8

    fun supports(url: String) = Xtream.fromLiveUrl(url) != null

    private fun fresh(entry: Entry): Boolean {
        val age = SystemClock.elapsedRealtime() - entry.loadedAt
        val items = entry.items.orEmpty()
        if (items.isEmpty()) return age in 0 until EMPTY_TTL
        return age in 0 until TTL && items.any { it.end > System.currentTimeMillis() }
    }

    fun cachedNowNext(url: String): Pair<Epg.Prog?, Epg.Prog?> {
        val items = synchronized(lock) {
            cache[url]?.takeIf(::fresh)?.items.orEmpty()
        }
        return Epg.nowNext(items, System.currentTimeMillis())
    }

    fun cached(url: String): Now? = cachedNowNext(url).first?.let { Now(it.title, it.start, it.end) }

    /** Join duplicate requests; a saturated queue never grows without bound. Callbacks run on main. */
    fun request(url: String, done: () -> Unit) {
        val (account, id) = Xtream.fromLiveUrl(url) ?: return
        synchronized(lock) {
            if (cache[url]?.let(::fresh) == true) return
            pending[url]?.let { callbacks ->
                if (callbacks.size < MAX_CALLBACKS) callbacks.add(done)
                return
            }
            pending[url] = arrayListOf(done)
        }
        try {
            pool.execute {
                var items: List<Epg.Prog>? = null
                try {
                    val api = account.api("get_short_epg", "stream_id", id) + "&limit=8"
                    val request = Request.Builder().url(api)
                        .header("User-Agent", IptvLoader.uaFor(url)).build()
                    items = client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) null else {
                            response.body?.byteStream()?.readBounded(XtreamGuide.MAX_BODY_BYTES)?.let {
                                XtreamGuide.parse(JSONObject(it.toString(Charsets.UTF_8)), System.currentTimeMillis())
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Failures get a short negative TTL rather than repeated requests on every bind.
                } finally {
                    val callbacks = synchronized(lock) {
                        cache[url] = Entry(SystemClock.elapsedRealtime(), items)
                        while (cache.size > CACHE_SIZE) {
                            val iterator = cache.entries.iterator()
                            iterator.next()
                            iterator.remove()
                        }
                        pending.remove(url).orEmpty()
                    }
                    main.post { callbacks.forEach { it() } }
                }
            }
        } catch (_: RejectedExecutionException) {
            synchronized(lock) { pending.remove(url) }
        }
    }
}
