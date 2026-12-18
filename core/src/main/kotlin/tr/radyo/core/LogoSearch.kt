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
}
