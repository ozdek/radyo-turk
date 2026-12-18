package tr.radyo.player.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import tr.radyo.core.LogoSearch
import tr.radyo.core.RadioStation
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Looks for a logo for a station that has none: another entry of the same radio in the directory, then its web site's icon,
 * then its Wikipedia picture. What is found is kept on the phone; "nothing found" is kept a week.
 */
object LogoFinder {
    private val http = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).build()
    private val api by lazy { RadioApi() }
    private val gate = Semaphore(3)
    private val running = ConcurrentHashMap<String, Boolean>()
    private const val WEEK = 7 * 24 * 3_600_000L
    private const val UA = "DayiRadyo/1.7 (https://github.com/ozdek/radyo-turk)"

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences("logos", Context.MODE_PRIVATE)

    /** What was found before: a link, "" when nothing was found lately, or null when it was never looked for. */
    fun cached(ctx: Context, uuid: String): String? {
        val v = prefs(ctx).getString(uuid, null) ?: return null
        val (url, at) = v.split('\t').let { it.getOrElse(0) { "" } to (it.getOrNull(1)?.toLongOrNull() ?: 0L) }
        return if (url.isEmpty() && System.currentTimeMillis() - at > WEEK) null else url
    }

    /** The logo link, or null when none could be found (then the lettered tile stays). */
    suspend fun find(ctx: Context, s: RadioStation): String? {
        cached(ctx, s.uuid)?.let { return it.ifEmpty { null } }
        if (running.putIfAbsent(s.uuid, true) != null) return null
        try {
            val found = gate.withPermit { search(s) }
            prefs(ctx).edit().putString(s.uuid, (found ?: "") + "\t" + System.currentTimeMillis()).apply()
            return found
        } finally {
            running.remove(s.uuid)
        }
    }

    private suspend fun search(s: RadioStation): String? {
        LogoSearch.fromSameName(s.name, api.byName(s.name))?.let { return it }
        val home = s.homepage.ifBlank { api.byUuid(s.uuid)?.homepage.orEmpty() }
        if (home.isNotBlank()) fromSite(home)?.let { return it }
        for (lang in listOf("tr", "en")) fromWiki(lang, s.name)?.let { return it }
        return null
    }

    private suspend fun fromSite(home: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            http.newCall(Request.Builder().url(home).header("User-Agent", UA).build()).execute().use { r ->
                if (!r.isSuccessful) return@use null
                val html = r.body.byteStream().use { it.readNBytes(150_000) }.decodeToString()
                LogoSearch.iconFromHtml(html, r.request.url.toString())
            }
        }.getOrNull()
    }

    private suspend fun fromWiki(lang: String, name: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            http.newCall(Request.Builder().url(LogoSearch.wikiUrl(lang, name)).header("User-Agent", UA).build()).execute().use { r ->
                if (!r.isSuccessful) return@use null
                LogoSearch.pickWiki(name, LogoSearch.parseWiki(r.body.string()))
            }
        }.getOrNull()
    }
}
