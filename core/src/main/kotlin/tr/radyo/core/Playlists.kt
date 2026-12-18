package tr.radyo.core

/** Playlist files (M3U, M3U8, PLS) and radios the listener adds by hand. No network in here. */
object Playlists {
    data class Entry(val name: String, val url: String)

    private fun isStream(s: String) = s.startsWith("http://", true) || s.startsWith("https://", true)

    /** The entries of an M3U/PLS file, whichever it is: a name (when the file gives one) and a link each. */
    fun parse(text: String): List<Entry> {
        val lines = text.lines().map { it.trim() }
        return if (lines.any { it.equals("[playlist]", true) }) parsePls(lines) else parseM3u(lines)
    }

    private fun parseM3u(lines: List<String>): List<Entry> {
        val out = ArrayList<Entry>()
        var name = ""
        for (l in lines) {
            when {
                l.startsWith("#EXTINF", true) -> name = l.substringAfterLast(',', "").trim()
                l.startsWith("#") || l.isEmpty() -> Unit
                isStream(l) -> { out += Entry(name.ifBlank { hostOf(l) }, l); name = "" }
            }
        }
        return out
    }

    private fun parsePls(lines: List<String>): List<Entry> {
        val urls = HashMap<Int, String>(); val names = HashMap<Int, String>()
        val key = Regex("^(File|Title)(\\d+)\\s*=\\s*(.*)$", RegexOption.IGNORE_CASE)
        for (l in lines) {
            val m = key.find(l) ?: continue
            val n = m.groupValues[2].toInt()
            if (m.groupValues[1].equals("File", true)) urls[n] = m.groupValues[3].trim() else names[n] = m.groupValues[3].trim()
        }
        return urls.toSortedMap().filter { isStream(it.value) }.map { (n, u) -> Entry(names[n].orEmpty().ifBlank { hostOf(u) }, u) }
    }

    private fun hostOf(url: String) = url.substringAfter("://").substringBefore('/').substringBefore(':').removePrefix("www.")

    /** An M3U file for these stations (any player can open it). */
    fun writeM3u(stations: List<RadioStation>): String = buildString {
        append("#EXTM3U\n")
        for (s in stations) {
            append("#EXTINF:-1")
            s.logo?.let { append(" tvg-logo=\"").append(it).append('"') }
            append(',').append(s.name.replace('\n', ' ')).append('\n').append(s.url).append('\n')
        }
    }

    /** A radio the listener typed in: its id comes from the link, so adding the same link twice is the same radio. Null for a bad link or name. */
    fun customStation(name: String, url: String): RadioStation? {
        val link = url.trim()
        val title = name.trim().ifBlank { hostOf(link) }
        if (!isStream(link) || link.length < 12 || title.isBlank()) return null
        return RadioStation(
            "custom-" + Integer.toHexString(Dedupe.urlKey(link).hashCode()), title, link, null, "", "", "", 0, 0,
            hls = link.substringBefore('?').endsWith(".m3u8", true),
        )
    }
}
