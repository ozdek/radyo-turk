package tr.radyo.core

import com.squareup.moshi.JsonReader
import okio.Buffer
import java.net.URLEncoder

/** Finding the album cover of the song a station says it is playing (iTunes Search API). No network in here. */
object CoverArt {
    data class Track(val track: String, val artist: String, val art: String)

    private const val SEP = " - "

    /** Only titles shaped like "Artist - Song" are looked up: jingles, news and station names are not songs. */
    fun lookupable(song: String): Boolean {
        val s = song.trim()
        return s.length >= 5 && s.contains(SEP) && !s.startsWith(SEP) && !s.endsWith(" -")
    }

    fun searchUrl(song: String): String =
        "https://itunes.apple.com/search?media=music&entity=song&limit=5&country=TR&term=" +
            URLEncoder.encode(song.replace(SEP, " ").trim(), "UTF-8")

    fun parse(json: String): List<Track> {
        val out = ArrayList<Track>()
        val r = JsonReader.of(Buffer().writeUtf8(json))
        if (r.peek() != JsonReader.Token.BEGIN_OBJECT) return out
        r.beginObject()
        while (r.hasNext()) {
            if (r.nextName() != "results" || r.peek() != JsonReader.Token.BEGIN_ARRAY) { r.skipValue(); continue }
            r.beginArray()
            while (r.hasNext()) {
                var track = ""; var artist = ""; var art = ""
                r.beginObject()
                while (r.hasNext()) {
                    val k = r.nextName()
                    if (r.peek() != JsonReader.Token.STRING) { r.skipValue(); continue }
                    when (k) {
                        "trackName" -> track = r.nextString()
                        "artistName" -> artist = r.nextString()
                        "artworkUrl100" -> art = r.nextString()
                        else -> r.skipValue()
                    }
                }
                r.endObject()
                if (track.isNotBlank() && art.isNotBlank()) out += Track(track, artist, art)
            }
            r.endArray()
        }
        r.endObject()
        return out
    }

    /** The cover of the first result that really is this song: its title and one word of its artist are in what the radio sent. */
    fun pick(song: String, tracks: List<Track>): String? {
        val songKey = Dedupe.key(song)
        for (t in tracks) {
            val title = Dedupe.key(t.track)
            if (title.length < 2 || !songKey.contains(title)) continue
            val words = t.artist.split(' ', '&', ',').map { Dedupe.key(it) }.filter { it.length >= 3 }
            if (words.isEmpty() || words.any { songKey.contains(it) }) return big(t.art)
        }
        return null
    }

    /** The 100 px link the API gives, asked for at 600 px. */
    fun big(url: String): String = url.replace(Regex("/\\d+x\\d+(bb|cc)?\\.(jpg|png)$"), "/600x600bb.jpg")
}
