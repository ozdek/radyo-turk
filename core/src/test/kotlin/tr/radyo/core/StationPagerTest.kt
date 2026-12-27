package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StationPagerTest {
    private class S(val id: String, val name: String, val clicks: Int, val url: String = "http://x/$id")

    /** A directory with one sorted list per tag. */
    private fun server(lists: Map<String, List<S>>): (String) -> String = { path ->
        val q = path.substringAfter('?').split('&').associate { it.substringBefore('=') to it.substringAfter('=') }
        lists[q["tag"].orEmpty()].orEmpty().drop(q.getValue("offset").toInt()).take(q.getValue("limit").toInt())
            .joinToString(",", "[", "]") { """{"stationuuid":"${it.id}","name":"${it.name}","url":"${it.url}","clickcount":${it.clicks}}""" }
    }

    private fun all(p: StationPager): List<RadioStation> {
        val out = ArrayList<RadioStation>()
        while (!p.ended) out += p.next()
        return out
    }

    private fun name(i: Int) = "R" + i.toString().padStart(4, '0')

    @Test fun aGenreWithTwoTagsGivesEveryStationOnceInOrder() {
        val both = (0 until 400).map { S("u$it", name(it), 1000 - it) }
        val lists = mapOf("haber" to both.filterIndexed { i, _ -> i % 3 != 0 }, "news" to both.filterIndexed { i, _ -> i % 2 == 0 || i % 3 == 0 })
        for (order in listOf(StationOrder.Popular, StationOrder.Name)) {
            val p = StationPager("TR", "", "haber", order, "", server(lists))
            assertEquals(both.map { it.id }, all(p).map { it.uuid })
        }
        val turns = all(StationPager("TR", "", "haber", StationOrder.New, "", server(lists)))
        assertEquals(both.map { it.id }.toSet(), turns.map { it.uuid }.toSet())
        assertEquals(400, turns.size)
    }

    @Test fun anUnusableEntryDoesNotEndTheList() {
        val l = (0 until 120).map { S("u$it", name(it), 500 - it, if (it == 7) "" else "http://x/$it") }
        val p = StationPager("TR", "", "pop", StationOrder.Popular, "", server(mapOf("pop" to l)))
        assertEquals(49, p.next().size)
        assertFalse(p.ended)
        assertEquals(70, all(p).size)
    }

    @Test fun aFailedRequestCanBeRepeatedWithoutLosingStations() {
        val l = (0 until 130).map { S("u$it", name(it), 500 - it) }
        val good = server(mapOf("haber" to l, "news" to l.takeLast(60)))
        var n = 0
        val p = StationPager("TR", "", "haber", StationOrder.Popular, "") { if (++n % 2 == 0) error("offline") else good(it) }
        val got = ArrayList<String>()
        while (!p.ended) runCatching { p.next() }.onSuccess { l2 -> got += l2.map { it.uuid } }
        assertEquals(l.map { it.id }, got)
    }

    @Test fun anEmptyListEnds() {
        val p = StationPager("TR", "yok", "", StationOrder.Popular, "", server(emptyMap()))
        assertTrue(p.next().isEmpty())
        assertTrue(p.ended)
    }

    @Test fun alphabeticalAsksForAscendingNames() {
        assertTrue(RadioBrowser.searchPath("TR", "", "", 0, order = StationOrder.Name).startsWith("/json/stations/search?order=name&reverse=false&hidebroken=true"))
    }
}
