package tr.radyo.player.data

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import tr.radyo.core.LogoSearch
import tr.radyo.core.RadioStation
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** Logos the listener chose by hand (a link, or a picture from the gallery copied into the app). They win over every other logo. */
object CustomLogos {
    /** Changes whenever a logo is set or cleared, so screens that read it redraw. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences("customlogos", Context.MODE_PRIVATE)

    fun get(ctx: Context, uuid: String): String? = prefs(ctx).getString(uuid, null)

    fun setUrl(ctx: Context, uuid: String, url: String) {
        prefs(ctx).edit().putString(uuid, url.trim()).apply()
        version++
    }

    /** Copies a picked picture into the app (the permission to read it ends with the picker). */
    fun setPicture(ctx: Context, uuid: String, uri: Uri): Boolean {
        val dir = File(ctx.filesDir, "logos").apply { mkdirs() }
        val file = File(dir, uuid.filter { it.isLetterOrDigit() || it == '-' } + "-" + System.currentTimeMillis() + ".img")
        val ok = runCatching {
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                val bytes = input.readNBytes(3_000_000)
                if (bytes.isEmpty()) return false
                file.writeBytes(bytes)
            } ?: return false
        }.isSuccess
        if (!ok) return false
        clear(ctx, uuid)
        prefs(ctx).edit().putString(uuid, Uri.fromFile(file).toString()).apply()
        version++
        return true
    }

    fun clear(ctx: Context, uuid: String) {
        prefs(ctx).getString(uuid, null)?.takeIf { it.startsWith("file:") }?.let { runCatching { File(Uri.parse(it).path.orEmpty()).delete() } }
        prefs(ctx).edit().remove(uuid).apply()
        version++
    }
}

/**
 * Looks for a logo for a station that has none. [Level]s: 0 strict (another entry of the same radio, its site's share image or icon,
 * its Wikipedia picture), 1 balanced (also entries with the same stream link, more icons of the site, picture checked),
 * 2 aggressive (also names without "FM"/"Radyo", the site guessed from the stream link, looser Wikipedia match).
 * What is found is kept on the phone; "nothing found" is kept a week (a day when aggressive) and looked for again at a higher level.
 */
object LogoFinder {
    private val http = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).build()
    private val api by lazy { RadioApi() }
    private val gate = Semaphore(3)
    private val running = ConcurrentHashMap<String, Boolean>()
    private const val DAY = 24 * 3_600_000L
    private const val UA = "DayiRadyo/1.7 (https://github.com/ozdek/radyo-turk)"

    /** Changes when the saved results are wiped, so screens look again. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences("logos", Context.MODE_PRIVATE)

    /** What was found before: a link, "" when nothing was found lately, or null when it should be looked for. */
    fun cached(ctx: Context, uuid: String, level: Int): String? {
        val v = prefs(ctx).getString(uuid, null) ?: return null
        val p = v.split('\t')
        val url = p.getOrElse(0) { "" }
        if (url.isNotEmpty()) return url
        val at = p.getOrNull(1)?.toLongOrNull() ?: 0L
        val doneAt = p.getOrNull(2)?.toIntOrNull() ?: 0
        val wait = if (level >= 2) DAY else 7 * DAY
        return if (level > doneAt || System.currentTimeMillis() - at > wait) null else ""
    }

    /** Forgets every result, so the next time they are looked for from scratch. */
    fun reset(ctx: Context) {
        prefs(ctx).edit().clear().apply()
        version++
    }

    /** The logo link, or null when none could be found (then the lettered tile stays). */
    suspend fun find(ctx: Context, s: RadioStation, level: Int): String? {
        cached(ctx, s.uuid, level)?.let { return it.ifEmpty { null } }
        if (running.putIfAbsent(s.uuid, true) != null) return null
        try {
            val found = gate.withPermit { search(s, level) }
            prefs(ctx).edit().putString(s.uuid, (found ?: "") + "\t" + System.currentTimeMillis() + "\t" + level).apply()
            return found
        } finally {
            running.remove(s.uuid)
        }
    }

    private suspend fun search(s: RadioStation, level: Int): String? {
        LogoSearch.fromSameName(s.name, api.byName(s.name))?.let { return it }
        if (level >= 1) LogoSearch.fromSameStream(s.url, api.byUrl(s.url))?.let { return it }
        if (level >= 2) {
            val q = LogoSearch.looseQuery(s.name)
            if (q != s.name) LogoSearch.fromLooseName(s.name, api.byName(q))?.let { return it }
        }
        val home = s.homepage.ifBlank { api.byUuid(s.uuid)?.homepage.orEmpty() }
        val sites = ArrayList<String>()
        if (home.isNotBlank()) sites += home
        if (level >= 2) LogoSearch.siteFromStream(s.url)?.takeIf { LogoSearch.siteRelated(s.name, it) }?.let { if (it !in sites) sites += it }
        for (site in sites) fromSite(site, level)?.let { return it }
        for (lang in listOf("tr", "en")) fromWiki(lang, s.name, level)?.let { return it }
        return null
    }

    private suspend fun fromSite(site: String, level: Int): String? = withContext(Dispatchers.IO) {
        runCatching {
            var base = site
            val html = http.newCall(Request.Builder().url(site).header("User-Agent", UA).build()).execute().use { r ->
                if (!r.isSuccessful) return@use null
                base = r.request.url.toString()
                r.body.byteStream().use { it.readNBytes(150_000) }.decodeToString()
            } ?: return@runCatching null
            if (level == 0) return@runCatching LogoSearch.iconFromHtml(html, base)
            val candidates = ArrayList(LogoSearch.iconCandidates(html, base))
            LogoSearch.manifestUrl(html, base)?.let { m ->
                val json = http.newCall(Request.Builder().url(m).header("User-Agent", UA).build()).execute().use { r -> if (r.isSuccessful) r.body.string() else null }
                if (json != null) candidates.addAll(2.coerceAtMost(candidates.size), LogoSearch.iconsFromManifest(json, m).take(2))
            }
            val root = base.substringBefore("://") + "://" + base.substringAfter("://").substringBefore('/')
            candidates += "$root/apple-touch-icon.png"
            candidates += "$root/favicon.ico"
            candidates.distinct().take(8).firstOrNull { isPicture(it) }
        }.getOrNull()
    }

    /** True when the link answers with a picture that is more than a few bytes. */
    private fun isPicture(url: String): Boolean = runCatching {
        http.newCall(Request.Builder().url(url).header("User-Agent", UA).build()).execute().use { r ->
            r.isSuccessful && (r.header("Content-Type") ?: "").startsWith("image/") && (r.header("Content-Length")?.toLongOrNull() ?: 2000L) >= 500L
        }
    }.getOrDefault(false)

    private suspend fun fromWiki(lang: String, name: String, level: Int): String? = withContext(Dispatchers.IO) {
        runCatching {
            http.newCall(Request.Builder().url(LogoSearch.wikiUrl(lang, name)).header("User-Agent", UA).build()).execute().use { r ->
                if (!r.isSuccessful) return@use null
                val pages = LogoSearch.parseWiki(r.body.string())
                LogoSearch.pickWiki(name, pages) ?: if (level >= 2) LogoSearch.pickWikiLoose(name, pages) else null
            }
        }.getOrNull()
    }
}
