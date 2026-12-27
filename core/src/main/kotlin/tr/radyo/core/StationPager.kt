package tr.radyo.core

/**
 * Walks through a station list one page at a time. A genre that goes by several tags ("haber" and "news") is read from one
 * list per tag; the lists are merged in their common [order] and a station that is in more than one comes once.
 * [fetch] gets a path and returns the answer; when it throws, [next] throws and can simply be called again.
 */
class StationPager(
    private val country: String, private val text: String, tag: String,
    private val order: StationOrder, private val language: String,
    private val fetch: (String) -> String,
) {
    private class Source(val tag: String) {
        val waiting = ArrayDeque<RadioStation>()
        var offset = 0
        var done = false
        var taken = 0
    }

    private val sources = Tags.asked(tag).ifEmpty { listOf("") }.map { Source(it) }
    private val seen = HashSet<String>()

    /** True when every station of the list has been handed out. */
    val ended: Boolean get() = sources.all { it.done && it.waiting.isEmpty() }

    /** The next page: up to [RadioBrowser.PAGE] stations, fewer (or none) at the end. */
    @Synchronized
    fun next(): List<RadioStation> {
        val out = ArrayList<RadioStation>()
        while (out.size < RadioBrowser.PAGE) {
            // Every list still going needs a station in hand to know whose turn it is. Once there is something to show, the
            // rest waits for the next page, so a failed request never loses stations already taken.
            if (sources.any { it.waiting.isEmpty() && !it.done }) { if (out.isNotEmpty()) break; sources.forEach(::fill) }
            val from = sources.filter { it.waiting.isNotEmpty() }.minWithOrNull { a, b ->
                compare(a.waiting.first(), b.waiting.first()).takeIf { it != 0 } ?: a.taken.compareTo(b.taken)
            } ?: break
            val s = from.waiting.removeFirst()
            from.taken++
            if (seen.add(s.uuid)) out += s
        }
        return out
    }

    private fun fill(s: Source) {
        while (s.waiting.isEmpty() && !s.done) {
            val page = RadioBrowser.parsePage(fetch(RadioBrowser.searchPath(country, text, s.tag, s.offset, order = order, language = language)))
            s.offset += RadioBrowser.PAGE
            // Counted before unusable entries are dropped: a page that lost one is not the last page.
            s.done = page.total < RadioBrowser.PAGE
            s.waiting += page.stations
        }
    }

    /** Whose station comes first. The directory doesn't tell the time of a change in a form kept here, so "new" takes turns. */
    private fun compare(a: RadioStation, b: RadioStation): Int = when (order) {
        StationOrder.Popular -> b.clicks.compareTo(a.clicks)
        StationOrder.Trending -> b.trend.compareTo(a.trend)
        StationOrder.Votes -> b.votes.compareTo(a.votes)
        StationOrder.Name -> Dedupe.key(a.name).compareTo(Dedupe.key(b.name))
        StationOrder.New -> 0
    }
}
