package tr.radyo.player.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import tr.radyo.core.RadioBrowser
import tr.radyo.core.RadioStation
import tr.radyo.core.Tags
import java.util.concurrent.TimeUnit

/** Asks radio-browser.info for stations. Only the search words and country go out; nothing about the listener. */
class RadioApi(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    @Volatile private var preferred = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun get(path: String): String {
        var last: Throwable? = null
        val servers = RadioBrowser.SERVERS
        for (i in servers.indices) {
            val idx = (preferred + i) % servers.size
            try {
                val req = Request.Builder().url(servers[idx] + path)
                    .header("Accept", "application/json")
                    .header("User-Agent", "DayiRadyo/0.1")
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body.string()
                    preferred = idx
                    return body
                }
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IllegalStateException("no server")
    }

    /**
     * One page, the most listened first; tries the next server when one fails. A genre is asked for under every name it goes by
     * ("klasik" and "classical"); the answers are merged, so such a genre has only the first page.
     */
    suspend fun search(country: String, text: String, tag: String, offset: Int): Result<List<RadioStation>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val tags = Tags.asked(tag)
                if (tags.size <= 1) RadioBrowser.parse(get(RadioBrowser.searchPath(country, text, tags.firstOrNull().orEmpty(), offset)))
                else if (offset > 0) emptyList()
                else tags.flatMap { runCatching { RadioBrowser.parse(get(RadioBrowser.searchPath(country, text, it, 0))) }.getOrDefault(emptyList()) }
                    .distinctBy { it.uuid }.sortedByDescending { it.clicks }.take(RadioBrowser.PAGE)
            }
        }

    /** One station by its id, or null when it isn't found. */
    suspend fun byUuid(uuid: String): RadioStation? = withContext(Dispatchers.IO) {
        runCatching { RadioBrowser.parse(get(RadioBrowser.byUuidPath(uuid))).firstOrNull() }.getOrNull()
    }

    /** Tells the directory a station was played, which is how it counts listens. Failure doesn't matter. */
    fun reportPlay(uuid: String) {
        scope.launch { runCatching { get(RadioBrowser.clickPath(uuid)) } }
    }
}
