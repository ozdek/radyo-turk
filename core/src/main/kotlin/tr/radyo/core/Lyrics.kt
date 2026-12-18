package tr.radyo.core

import com.squareup.moshi.JsonReader
import okio.Buffer
import java.net.URLEncoder

/** Finding the lyrics of the song a station says it is playing (LRCLIB's open search). No network in here. */
object Lyrics {
    data class Entry(val track: String, val artist: String, val text: String)

    /** Same rule as for covers: only "Artist - Song" titles are looked up. */
    fun lookupable(song: String) = CoverArt.lookupable(song)

    fun searchUrl(song: String): String =
        "https://lrclib.net/api/search?q=" + URLEncoder.encode(song.replace(" - ", " ").trim(), "UTF-8")

    fun parse(json: String): List<Entry> {
        val out = ArrayList<Entry>()
        val r = JsonReader.of(Buffer().writeUtf8(json))
        if (r.peek() != JsonReader.Token.BEGIN_ARRAY) return out
        r.beginArray()
        while (r.hasNext()) {
            var track = ""; var artist = ""; var text = ""
            r.beginObject()
            while (r.hasNext()) {
                val k = r.nextName()
                if (r.peek() != JsonReader.Token.STRING) { r.skipValue(); continue }
                when (k) {
                    "trackName" -> track = r.nextString()
                    "artistName" -> artist = r.nextString()
                    "plainLyrics" -> text = r.nextString()
                    else -> r.skipValue()
                }
            }
            r.endObject()
            if (track.isNotBlank() && text.isNotBlank()) out += Entry(track, artist, text.trim())
        }
        r.endArray()
        return out
    }

    /** The lyrics of the first result that really is this song: its title and a word of its artist are in what the radio sent. */
    fun pick(song: String, entries: List<Entry>): String? {
        val songKey = Dedupe.key(song)
        for (e in entries) {
            val title = Dedupe.key(e.track)
            if (title.length < 2 || !songKey.contains(title)) continue
            val words = e.artist.split(' ', '&', ',').map { Dedupe.key(it) }.filter { it.length >= 3 }
            if (words.isEmpty() || words.any { songKey.contains(it) }) return e.text
        }
        return null
    }
}
