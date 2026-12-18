package tr.radyo.player.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import tr.radyo.core.LogoSearch
import tr.radyo.core.Lyrics
import tr.radyo.core.NameCount
import tr.radyo.core.RadioBrowser
import tr.radyo.core.RadioStation
import tr.radyo.core.StationOrder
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
    suspend fun search(
        country: String, text: String, tag: String, offset: Int,
        order: String = StationOrder.Popular.param, language: String = "",
    ): Result<List<RadioStation>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val tags = Tags.asked(tag)
                if (tags.size <= 1) RadioBrowser.parse(get(RadioBrowser.searchPath(country, text, tags.firstOrNull().orEmpty(), offset, order = order, language = language)))
                else if (offset > 0) emptyList()
                else tags.flatMap { runCatching { RadioBrowser.parse(get(RadioBrowser.searchPath(country, text, it, 0, order = order, language = language))) }.getOrDefault(emptyList()) }
                    .distinctBy { it.uuid }.let { l -> if (order == StationOrder.Popular.param) l.sortedByDescending { it.clicks } else l }.take(RadioBrowser.PAGE)
            }
        }

    /** One station by its id, or null when it isn't found. */
    suspend fun byUuid(uuid: String): RadioStation? = withContext(Dispatchers.IO) {
        runCatching { RadioBrowser.parse(get(RadioBrowser.byUuidPath(uuid))).firstOrNull() }.getOrNull()
    }

    /** The genres or languages of the directory, the most used first (empty when it can't be reached). */
    suspend fun names(languages: Boolean): List<NameCount> = withContext(Dispatchers.IO) {
        runCatching { RadioBrowser.parseNames(get(if (languages) RadioBrowser.languagesPath() else RadioBrowser.tagsPath())) }.getOrDefault(emptyList())
    }

    /** The countries of the directory with their station counts (two-letter codes), the biggest first. */
    suspend fun countryCounts(): List<NameCount> = withContext(Dispatchers.IO) {
        runCatching { RadioBrowser.parseNames(get(RadioBrowser.countriesPath())).filter { it.name.length == 2 } }.getOrDefault(emptyList())
    }

    /** The lyrics of a song titled "Artist - Song" (LRCLIB), or null when none match. Only the title goes out. */
    suspend fun lyricsFor(song: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(Lyrics.searchUrl(song)).header("User-Agent", "DayiRadyo/0.1").build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                Lyrics.pick(song, Lyrics.parse(resp.body.string()))
            }
        }.getOrNull()
    }

    /** Stations whose name contains [name] (to borrow the logo of another entry of the same radio). */
    suspend fun byName(name: String): List<RadioStation> = withContext(Dispatchers.IO) {
        runCatching { RadioBrowser.parse(get(LogoSearch.byNamePath(name))) }.getOrDefault(emptyList())
    }

    /** Entries with the same stream link as [url]. */
    suspend fun byUrl(url: String): List<RadioStation> = withContext(Dispatchers.IO) {
        runCatching { RadioBrowser.parse(get(LogoSearch.byUrlPath(url))) }.getOrDefault(emptyList())
    }

    /** One vote for a station; true when the directory took it (it allows one vote per station and listener a day). */
    suspend fun vote(uuid: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { get(RadioBrowser.votePath(uuid)).contains("\"ok\":true") }.getOrDefault(false)
    }

    /** Tells the directory a station was played, which is how it counts listens. Failure doesn't matter. */
    fun reportPlay(uuid: String) {
        scope.launch { runCatching { get(RadioBrowser.clickPath(uuid)) } }
    }
}
