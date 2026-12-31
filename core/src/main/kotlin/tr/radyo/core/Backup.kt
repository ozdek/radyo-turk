package tr.radyo.core

import java.net.URLEncoder

/** The favourites, hidden stations and history as one text file to save and bring back (no network, no account). */
object Backup {
    const val HEADER = "DAYI-RADYO-YEDEK 1"

    data class Data(
        val favorites: List<RadioStation> = emptyList(),
        val hidden: List<RadioStation> = emptyList(),
        val history: List<RadioStation> = emptyList(),
    )

    fun write(d: Data): String = buildString {
        append(HEADER).append('\n')
        d.favorites.forEach { append("F:").append(StationCodec.encode(it)).append('\n') }
        d.hidden.forEach { append("H:").append(StationCodec.encode(it)).append('\n') }
        d.history.forEach { append("R:").append(StationCodec.encode(it)).append('\n') }
    }

    /** The file's content, or null when it isn't one of ours. Lines that can't be read are skipped. */
    fun read(text: String): Data? {
        val lines = text.lines()
        if (lines.firstOrNull()?.trim() != HEADER) return null
        val f = ArrayList<RadioStation>(); val h = ArrayList<RadioStation>(); val r = ArrayList<RadioStation>()
        for (line in lines.drop(1)) {
            if (line.length < 3) continue
            val s = StationCodec.decode(line.substring(2)) ?: continue
            when (line.substring(0, 2)) { "F:" -> f += s; "H:" -> h += s; "R:" -> r += s }
        }
        return Data(f, h, r)
    }
}

/** Links that look a song up elsewhere (the player only passes the title along; no account, no key). */
object SongLinks {
    private fun q(s: String) = URLEncoder.encode(s.trim(), "UTF-8")
    fun youtube(title: String) = "https://www.youtube.com/results?search_query=" + q(title)
    fun spotify(title: String) = "https://open.spotify.com/search/" + q(title).replace("+", "%20")
    fun lyrics(title: String) = "https://www.google.com/search?q=" + q(tx("%1\$s şarkı sözleri", title))
}
