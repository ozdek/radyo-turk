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
)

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
     * `/json/stations/search`: the most listened first, broken links left out.
     * [country] is a two-letter code or empty for every country.
     */
    fun searchPath(country: String, text: String, tag: String, offset: Int, limit: Int = PAGE): String = buildString {
        append("/json/stations/search?order=clickcount&reverse=true&hidebroken=true")
        append("&limit=").append(limit).append("&offset=").append(offset)
        if (country.isNotBlank()) append("&countrycode=").append(enc(country.trim().uppercase()))
        if (text.isNotBlank()) append("&name=").append(enc(text.trim()))
        if (tag.isNotBlank()) append("&tag=").append(enc(tag.trim().lowercase()))
    }

    /** `/json/stations/byuuid/{uuid}`: one station by its id (what a car's media list hands back when you pick one). */
    fun byUuidPath(uuid: String) = "/json/stations/byuuid/" + enc(uuid)

    /** `/json/url/{uuid}`: tells the directory a station was played (it counts the listens) and returns its link. */
    fun clickPath(uuid: String) = "/json/url/" + enc(uuid)

    fun parse(json: String): List<RadioStation> {
        val out = ArrayList<RadioStation>()
        val r = JsonReader.of(Buffer().writeUtf8(json))
        if (r.peek() != JsonReader.Token.BEGIN_ARRAY) return out
        r.beginArray()
        while (r.hasNext()) {
            var uuid = ""; var name = ""; var url = ""; var resolved = ""; var logo = ""; var tags = ""
            var cc = ""; var codec = ""; var bitrate = 0; var clicks = 0; var hls = false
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
                    else -> r.skipValue()
                }
            }
            r.endObject()
            val link = resolved.ifBlank { url }.trim()
            if (uuid.isNotBlank() && name.isNotBlank() && (link.startsWith("http://") || link.startsWith("https://"))) {
                out += RadioStation(
                    uuid, name.trim(), link, logo.trim().takeIf { it.startsWith("http") },
                    tags, cc, codec, bitrate, clicks, hls,
                )
            }
        }
        r.endArray()
        return out
    }
}

/** Saves a favourite station as one text line and reads it back (no database needed for a few dozen stations). */
object StationCodec {
    private const val SEP = '\t'

    private fun clean(s: String?) = (s ?: "").replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    fun encode(s: RadioStation): String =
        listOf(s.uuid, s.name, s.url, s.logo, s.tags, s.country, s.codec, s.bitrate.toString(), s.clicks.toString(), if (s.hls) "1" else "0")
            .joinToString(SEP.toString()) { clean(it) }

    fun decode(line: String): RadioStation? {
        val p = line.split(SEP)
        if (p.size < 10 || p[0].isBlank() || p[2].isBlank()) return null
        return RadioStation(
            p[0], p[1], p[2], p[3].ifBlank { null }, p[4], p[5], p[6],
            p[7].toIntOrNull() ?: 0, p[8].toIntOrNull() ?: 0, p[9] == "1",
        )
    }
}
