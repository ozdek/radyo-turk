package tr.radyo.core

import com.squareup.moshi.JsonReader
import okio.Buffer
import java.net.URLEncoder

/** A station from the community directory at radio-browser.info. */
data class RadioStation(
    val uuid: String,
    val name: String,
    /** The playable link: the directory's resolved one when it has it. */
    val url: String,
    val logo: String?,
    val tags: String,
    val country: String,
    val codec: String,
    val bitrate: Int,
    val clicks: Int,
    /** True for HLS (.m3u8) streams; the player picks the right source for them. */
    val hls: Boolean = false,
    /** The station's own website ("" when unknown). */
    val homepage: String = "",
    /** The language of the programme, as the directory names it ("turkish"), or "". */
    val language: String = "",
    /** How many listeners voted for it. */
    val votes: Int = 0,
    /** The directory's trend figure: positive when it is being listened to more than before. */
    val trend: Int = 0,
)

/** A genre or language of the directory with the number of stations that carry it. */
data class NameCount(val name: String, val count: Int)

/** The orders the directory can sort the station list by. */
enum class StationOrder(val param: String, val descending: Boolean = true) {
    Popular("clickcount"), Name("name", descending = false), Trending("clicktrend"), New("lastchangetime"), Votes("votes"),
}

/** Requests to and answers from the radio-browser.info API (https://api.radio-browser.info/). No network in here. */
object RadioBrowser {
    /** Round-robin name first, then known servers, in case it doesn't answer. */
    val SERVERS = listOf(
        "https://all.api.radio-browser.info",
        "https://de1.api.radio-browser.info",
        "https://fi1.api.radio-browser.info",
        "https://de2.api.radio-browser.info",
    )

    const val PAGE = 50

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /**
     * `/json/stations/search`: in the given [order] (the most listened first), broken links left out.
     * [country] is a two-letter code or empty for every country.
     */
    fun searchPath(
        country: String, text: String, tag: String, offset: Int, limit: Int = PAGE,
        order: StationOrder = StationOrder.Popular, language: String = "",
    ): String = buildString {
        append("/json/stations/search?order=").append(order.param).append("&reverse=").append(order.descending).append("&hidebroken=true")
        append("&limit=").append(limit).append("&offset=").append(offset)
        if (country.isNotBlank()) append("&countrycode=").append(enc(country.trim().uppercase()))
        if (text.isNotBlank()) append("&name=").append(enc(text.trim()))
        if (tag.isNotBlank()) append("&tag=").append(enc(tag.trim().lowercase()))
        if (language.isNotBlank()) append("&language=").append(enc(language.trim().lowercase()))
    }

    /** `/json/tags` (genres) or `/json/languages`: the most used first. */
    fun tagsPath() = "/json/tags?order=stationcount&reverse=true&hidebroken=true&limit=80"
    fun countriesPath() = "/json/countrycodes?order=stationcount&reverse=true&hidebroken=true"
    fun languagesPath() = "/json/languages?order=stationcount&reverse=true&hidebroken=true&limit=80"

    /** `/json/vote/{uuid}`: one vote for a station. */
    fun votePath(uuid: String) = "/json/vote/" + enc(uuid)

    /** The names and station counts of `/json/tags` or `/json/languages`; entries without a name or any station are left out. */
    fun parseNames(json: String): List<NameCount> {
        val out = ArrayList<NameCount>()
        val r = JsonReader.of(Buffer().writeUtf8(json))
        if (r.peek() != JsonReader.Token.BEGIN_ARRAY) return out
        r.beginArray()
        while (r.hasNext()) {
            var name = ""; var count = 0
            r.beginObject()
            while (r.hasNext()) {
                val k = r.nextName()
                if (r.peek() == JsonReader.Token.NULL) { r.skipValue(); continue }
                when (k) { "name" -> name = r.nextString(); "stationcount" -> count = r.nextInt(); else -> r.skipValue() }
            }
            r.endObject()
            if (name.isNotBlank() && count > 0) out += NameCount(name.trim(), count)
        }
        r.endArray()
        return out
    }

    /** `/json/stations/byuuid/{uuid}`: one station by its id (what a car's media list hands back when you pick one). */
    fun byUuidPath(uuid: String) = "/json/stations/byuuid/" + enc(uuid)

    /** `/json/url/{uuid}`: tells the directory a station was played (it counts the listens) and returns its link. */
    fun clickPath(uuid: String) = "/json/url/" + enc(uuid)

    /** The usable stations of an answer, and how many entries it had in all. */
    class Page(val stations: List<RadioStation>, val total: Int)

    fun parse(json: String): List<RadioStation> = parsePage(json).stations

    fun parsePage(json: String): Page {
        val out = ArrayList<RadioStation>()
        var total = 0
        val r = JsonReader.of(Buffer().writeUtf8(json))
        if (r.peek() != JsonReader.Token.BEGIN_ARRAY) return Page(out, total)
        r.beginArray()
        while (r.hasNext()) {
            var uuid = ""; var name = ""; var url = ""; var resolved = ""; var logo = ""; var tags = ""
            var cc = ""; var codec = ""; var bitrate = 0; var clicks = 0; var hls = false
            var home = ""; var lang = ""; var votes = 0; var trend = 0
            total++
            r.beginObject()
            while (r.hasNext()) {
                val k = r.nextName()
                if (r.peek() == JsonReader.Token.NULL) { r.skipValue(); continue }
                when (k) {
                    "stationuuid" -> uuid = r.nextString()
                    "name" -> name = r.nextString()
                    "url" -> url = r.nextString()
                    "url_resolved" -> resolved = r.nextString()
                    "favicon" -> logo = r.nextString()
                    "tags" -> tags = r.nextString()
                    "countrycode" -> cc = r.nextString()
                    "codec" -> codec = r.nextString()
                    "bitrate" -> bitrate = r.nextInt()
                    "clickcount" -> clicks = r.nextInt()
                    "hls" -> hls = r.nextInt() == 1
                    "homepage" -> home = r.nextString()
                    "language" -> lang = r.nextString()
                    "votes" -> votes = r.nextInt()
                    "clicktrend" -> trend = r.nextInt()
                    else -> r.skipValue()
                }
            }
            r.endObject()
            val link = resolved.ifBlank { url }.trim()
            if (uuid.isNotBlank() && name.isNotBlank() && (link.startsWith("http://") || link.startsWith("https://"))) {
                out += RadioStation(
                    uuid, name.trim(), link, logo.trim().takeIf { it.startsWith("http") },
                    tags, cc, codec, bitrate, clicks, hls,
                    home.trim().takeIf { it.startsWith("http") }.orEmpty(), lang.trim(), votes, trend,
                )
            }
        }
        r.endArray()
        return Page(out, total)
    }
}

/** Saves a favourite station as one text line and reads it back (no database needed for a few dozen stations). */
object StationCodec {
    private const val SEP = '\t'

    private fun clean(s: String?) = (s ?: "").replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    fun encode(s: RadioStation): String =
        listOf(s.uuid, s.name, s.url, s.logo, s.tags, s.country, s.codec, s.bitrate.toString(), s.clicks.toString(), if (s.hls) "1" else "0", s.homepage, s.language, s.votes.toString(), s.trend.toString())
            .joinToString(SEP.toString()) { clean(it) }

    fun decode(line: String): RadioStation? {
        val p = line.split(SEP)
        if (p.size < 10 || p[0].isBlank() || p[2].isBlank()) return null
        return RadioStation(
            p[0], p[1], p[2], p[3].ifBlank { null }, p[4], p[5], p[6],
            p[7].toIntOrNull() ?: 0, p[8].toIntOrNull() ?: 0, p[9] == "1",
            p.getOrElse(10) { "" }, p.getOrElse(11) { "" }, p.getOrElse(12) { "" }.toIntOrNull() ?: 0, p.getOrElse(13) { "" }.toIntOrNull() ?: 0,
        )
    }
}
