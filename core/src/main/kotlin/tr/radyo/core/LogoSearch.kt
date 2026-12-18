package tr.radyo.core

import com.squareup.moshi.JsonReader
import okio.Buffer
import java.net.URI
import java.net.URLEncoder
import java.util.Locale

/** Finding a logo for a station that has none, and the lettered tile shown while there is none. No network in here. */
object LogoSearch {
    private val TR = Locale.forLanguageTag("tr")

    /** Up to two capital letters from the station's name ("Power Türk" -> "PT", "Süper FM" -> "SF", "Kral" -> "K"). */
    fun initials(name: String): String {
        val words = name.split(' ', '-', '.', '_').map { w -> w.filter { it.isLetterOrDigit() } }.filter { it.isNotEmpty() }
        return when {
            words.isEmpty() -> "?"
            words.size == 1 -> words[0].take(if (words[0].length > 1 && words[0].all { it.isUpperCase() } && words[0].length <= 3) words[0].length else 1)
            else -> words.take(2).joinToString("") { it.take(1) }
        }.uppercase(TR)
    }

    private val PALETTE = longArrayOf(0xFFE9702E, 0xFF2E86C1, 0xFF8E44AD, 0xFF27AE60, 0xFFC0392B, 0xFF16A085, 0xFFD4AC0D, 0xFF5D6D7E, 0xFFB03A6E, 0xFF3F51B5)

    /** The same name always gets the same colour (ARGB). */
    fun color(name: String): Long = PALETTE[Math.floorMod(Dedupe.key(name).hashCode(), PALETTE.size)]

    /** `/json/stations/byname/{name}`: stations whose name contains it (another entry of the same radio may have a logo). */
    fun byNamePath(name: String) = "/json/stations/byname/" + URLEncoder.encode(name.trim(), "UTF-8").replace("+", "%20") + "?hidebroken=true&limit=15"

    /** The logo of another entry that is the same radio (same name once case, accents and notes are dropped). */
    fun fromSameName(name: String, others: List<RadioStation>): String? {
        val key = Dedupe.key(name)
        return others.firstOrNull { it.logo != null && Dedupe.key(it.name) == key }?.logo
    }

    private val TAG = Regex("<(meta|link)\\b[^>]*>", RegexOption.IGNORE_CASE)
    private fun attr(tag: String, name: String): String? =
        Regex("\\b$name\\s*=\\s*(\"([^\"]*)\"|'([^']*)')", RegexOption.IGNORE_CASE).find(tag)?.let { it.groupValues[2].ifEmpty { it.groupValues[3] } }

    /** An icon link from a web page: its share image, else a touch icon, else a plain icon; made absolute against [base]. */
    fun iconFromHtml(html: String, base: String): String? {
        var share: String? = null; var touch: String? = null; var icon: String? = null
        for (m in TAG.findAll(html.take(200_000))) {
            val tag = m.value
            if (m.groupValues[1].equals("meta", true)) {
                val p = (attr(tag, "property") ?: attr(tag, "name"))?.lowercase()
                if (share == null && (p == "og:image" || p == "twitter:image")) share = attr(tag, "content")
            } else {
                val rel = attr(tag, "rel")?.lowercase() ?: continue
                val href = attr(tag, "href") ?: continue
                if (touch == null && rel.contains("apple-touch-icon")) touch = href
                else if (icon == null && rel.split(' ').contains("icon") && !href.endsWith(".ico", true)) icon = href
            }
        }
        val raw = touch ?: share ?: icon ?: return null
        return runCatching { URI(base).resolve(raw.trim()).toString() }.getOrNull()?.takeIf { it.startsWith("http") }
    }

    /** Wikipedia: pages that match the name, each with its picture. */
    fun wikiUrl(lang: String, name: String): String =
        "https://$lang.wikipedia.org/w/api.php?action=query&format=json&generator=search&gsrlimit=3&prop=pageimages&piprop=thumbnail&pithumbsize=300&redirects=1&gsrsearch=" +
            URLEncoder.encode("${name.trim()} radyo", "UTF-8")

    data class Page(val title: String, val image: String)

    fun parseWiki(json: String): List<Page> {
        val out = ArrayList<Page>()
        val r = JsonReader.of(Buffer().writeUtf8(json))
        if (r.peek() != JsonReader.Token.BEGIN_OBJECT) return out
        r.beginObject()
        while (r.hasNext()) {
            if (r.nextName() != "query") { r.skipValue(); continue }
            r.beginObject()
            while (r.hasNext()) {
                if (r.nextName() != "pages") { r.skipValue(); continue }
                r.beginObject()
                while (r.hasNext()) {
                    r.nextName()
                    var title = ""; var image = ""
                    r.beginObject()
                    while (r.hasNext()) {
                        when (r.nextName()) {
                            "title" -> title = r.nextString()
                            "thumbnail" -> {
                                r.beginObject()
                                while (r.hasNext()) { if (r.nextName() == "source") image = r.nextString() else r.skipValue() }
                                r.endObject()
                            }
                            else -> r.skipValue()
                        }
                    }
                    r.endObject()
                    if (title.isNotBlank() && image.startsWith("http")) out += Page(title, image)
                }
                r.endObject()
            }
            r.endObject()
        }
        r.endObject()
        return out
    }

    /** The picture of the page that is about this radio: its title holds the station's name. Looser matches are refused. */
    fun pickWiki(name: String, pages: List<Page>): String? {
        val key = Dedupe.key(name)
        if (key.length < 3) return null
        return pages.firstOrNull { Dedupe.key(it.title).let { t -> t.contains(key) } }?.image
    }

    // ---- Looser searching (Balanced and Aggressive levels) ----

    private val GENERIC_WORDS = setOf("fm", "radyo", "radyosu", "radio", "tv", "canli", "online", "yayin", "web", "muzik", "the")

    /** The name without words every radio has ("Kral FM" and "Kral Radyo" are both "kral"). Falls back to the plain key when nothing is left. */
    fun looseKey(name: String): String {
        val words = BRACKET.replace(name, " ").split(' ', '-', '.', '_', '/').filter { it.isNotBlank() }
        val kept = words.filter { Dedupe.key(it) !in GENERIC_WORDS }
        val k = Dedupe.key(kept.joinToString(" "))
        return if (k.length >= 3) k else Dedupe.key(name)
    }
    private val BRACKET = Regex("\\([^)]*\\)|\\[[^]]*]")

    /** The words to ask the directory for when looking for the same radio under a slightly different name. */
    fun looseQuery(name: String): String {
        val words = BRACKET.replace(name, " ").split(' ', '-', '.', '_', '/').filter { it.isNotBlank() && Dedupe.key(it) !in GENERIC_WORDS }
        return words.joinToString(" ").ifBlank { name }
    }

    /** `/json/stations/byurl`: entries with this stream link (a radio listed twice under different names). */
    fun byUrlPath(url: String) = "/json/stations/byurl?hidebroken=true&limit=15&url=" + URLEncoder.encode(url.trim(), "UTF-8")

    fun fromSameStream(url: String, others: List<RadioStation>): String? {
        val key = Dedupe.urlKey(url)
        return others.firstOrNull { it.logo != null && Dedupe.urlKey(it.url) == key }?.logo
    }

    fun fromLooseName(name: String, others: List<RadioStation>): String? {
        val key = looseKey(name)
        return others.firstOrNull { it.logo != null && looseKey(it.name) == key }?.logo
    }

    private val SECOND_LEVEL = setOf("com", "net", "org", "gen", "biz", "info", "web", "tv", "edu", "gov", "k12", "name", "av", "dr", "bel")
    private val HOSTING = setOf(
        "streamtheworld.com", "radiojar.com", "zeno.fm", "shoutcast.com", "live365.com", "radio.co", "airtime.pro", "radioking.com",
        "radionomy.com", "tunein.com", "akamaized.net", "akamaihd.net", "cloudfront.net", "amazonaws.com", "fastly.net", "herokuapp.com",
        "mediastre.am", "googleusercontent.com", "icecast.org", "streamguys1.com", "securenetsystems.net", "radiocdn.com",
    )

    /** The radio's own site, guessed from its stream link ("https://yayin.kralfm.com.tr/live" -> "https://kralfm.com.tr"), or null. */
    fun siteFromStream(url: String): String? {
        val host = runCatching { URI(url.trim()).host }.getOrNull()?.lowercase() ?: return null
        if (':' in host || host.all { it.isDigit() || it == '.' }) return null
        val labels = host.split('.')
        if (labels.size < 2) return null
        val take = if (labels.last().length == 2 && labels.size >= 3 && labels[labels.size - 2] in SECOND_LEVEL) 3 else 2
        val domain = labels.takeLast(take).joinToString(".")
        return if (domain in HOSTING) null else "https://$domain"
    }

    /** A guessed site only counts when its name has to do with the station's ("Kral FM" and kralfm.com.tr). */
    fun siteRelated(name: String, site: String): Boolean {
        val host = runCatching { URI(site).host }.getOrNull()?.lowercase() ?: return false
        val first = Dedupe.key(host.removePrefix("www.").substringBefore('.'))
        val loose = looseKey(name)
        return first.length >= 3 && loose.length >= 3 && (first.contains(loose) || loose.contains(first))
    }

    private val IMG = Regex("<img\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val LD_LOGO = Regex("\"logo\"\\s*:\\s*(\"([^\"]+)\"|\\{[^}]*?\"url\"\\s*:\\s*\"([^\"]+)\")", RegexOption.IGNORE_CASE)
    private val SIZE = Regex("(\\d+)x\\d+")

    /** Icon links a page offers, best first: touch icons (largest first), the page's own logo, other icons, share images. Made absolute against [base]. */
    fun iconCandidates(html: String, base: String): List<String> {
        val doc = html.take(200_000)
        val touch = ArrayList<Pair<Int, String>>(); val icons = ArrayList<String>(); val shares = ArrayList<String>()
        for (m in TAG.findAll(doc)) {
            val tag = m.value
            if (m.groupValues[1].equals("meta", true)) {
                val p = (attr(tag, "property") ?: attr(tag, "name"))?.lowercase()
                if (p == "og:image" || p == "twitter:image" || p == "og:image:secure_url") attr(tag, "content")?.let { shares += it }
            } else {
                val rel = attr(tag, "rel")?.lowercase() ?: continue
                val href = attr(tag, "href") ?: continue
                if (rel.contains("apple-touch-icon")) touch += (SIZE.find(attr(tag, "sizes").orEmpty())?.groupValues?.get(1)?.toIntOrNull() ?: 0) to href
                else if (rel.split(' ').contains("icon") || rel.contains("shortcut")) icons += href
            }
        }
        val logo = ArrayList<String>()
        LD_LOGO.find(doc)?.let { logo += it.groupValues[2].ifEmpty { it.groupValues[3] } }
        for (m in IMG.findAll(doc)) {
            val tag = m.value
            val src = attr(tag, "src") ?: continue
            if (listOf(src, attr(tag, "alt"), attr(tag, "class"), attr(tag, "id")).any { it?.contains("logo", ignoreCase = true) == true }) logo += src
            if (logo.size >= 4) break
        }
        val ordered = touch.sortedByDescending { it.first }.map { it.second } + logo + icons.filter { !it.endsWith(".ico", true) } + shares + icons.filter { it.endsWith(".ico", true) }
        return ordered.mapNotNull { raw -> runCatching { URI(base).resolve(raw.trim()).toString() }.getOrNull() }
            .filter { it.startsWith("http") && !it.endsWith(".svg", true) && !it.startsWith("data:") }.distinct()
    }

    /** The web-app manifest a page links to, absolute, or null. */
    fun manifestUrl(html: String, base: String): String? {
        for (m in TAG.findAll(html.take(200_000))) {
            if (!m.groupValues[1].equals("link", true)) continue
            if (attr(m.value, "rel")?.lowercase() != "manifest") continue
            val href = attr(m.value, "href") ?: continue
            return runCatching { URI(base).resolve(href.trim()).toString() }.getOrNull()?.takeIf { it.startsWith("http") }
        }
        return null
    }

    /** The icons of a manifest file, largest first, absolute against [base]. */
    fun iconsFromManifest(json: String, base: String): List<String> {
        val out = ArrayList<Pair<Int, String>>()
        for (m in Regex("\\{[^{}]*\"src\"\\s*:\\s*\"([^\"]+)\"[^{}]*}").findAll(json)) {
            val size = SIZE.find(m.value.replace("\\/", "/"))?.groupValues?.get(1)?.toIntOrNull() ?: 0
            out += size to m.groupValues[1].replace("\\/", "/")
        }
        return out.sortedByDescending { it.first }.mapNotNull { runCatching { URI(base).resolve(it.second).toString() }.getOrNull() }
            .filter { it.startsWith("http") && !it.endsWith(".svg", true) }
    }

    /** Like [pickWiki], but the page's title only has to hold the loose name ("Kral" for "Kral FM"). */
    fun pickWikiLoose(name: String, pages: List<Page>): String? {
        val key = looseKey(name)
        if (key.length < 4) return null
        return pages.firstOrNull { Dedupe.key(it.title).contains(key) }?.image
    }
}
