package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserTest {
    @Test fun searchPathMatchesTheSiteListing() {
        // Same query as radio-browser.info/search?order=clickcount&reverse=true&hidebroken=true&countrycode=TR
        val p = RadioBrowser.searchPath("tr", "", "", 150)
        assertEquals(
            "/json/stations/search?order=clickcount&reverse=true&hidebroken=true&limit=50&offset=150&countrycode=TR",
            p,
        )
    }

    @Test fun searchPathEncodesTextAndTag() {
        val p = RadioBrowser.searchPath("", "Süper FM", "Türkü", 0)
        assertTrue(p.contains("&name=S%C3%BCper+FM"))
        assertTrue(p.contains("&tag=t%C3%BCrk%C3%BC"))
        assertFalse(p.contains("countrycode"))
    }

    @Test fun clickPathEncodesTheUuid() {
        assertEquals("/json/url/abc-123", RadioBrowser.clickPath("abc-123"))
    }

    @Test fun byUuidPathEncodesTheUuid() {
        assertEquals("/json/stations/byuuid/abc-123", RadioBrowser.byUuidPath("abc-123"))
    }

    private val sample = """
        [
          {"stationuuid":"u1","name":" Power Türk ","url":"http://a/x.mp3","url_resolved":"https://b/y.mp3",
           "favicon":"https://l/i.png","tags":"pop,türk","countrycode":"TR","codec":"MP3","bitrate":128,"clickcount":900,"hls":0,"lastcheckok":1},
          {"stationuuid":"u2","name":"No resolved","url":"http://a/z.aac","url_resolved":"","favicon":"","tags":"","countrycode":"TR","codec":"AAC","bitrate":64,"clickcount":5,"hls":1},
          {"stationuuid":"u3","name":"Bad scheme","url":"rtmp://a/z","url_resolved":null},
          {"stationuuid":"","name":"No uuid","url":"http://a/q"},
          {"stationuuid":"u5","name":"","url":"http://a/q"}
        ]
    """.trimIndent()

    @Test fun parseKeepsOnlyPlayableStations() {
        val s = RadioBrowser.parse(sample)
        assertEquals(listOf("u1", "u2"), s.map { it.uuid })
    }

    @Test fun parsePrefersTheResolvedLinkAndTrims() {
        val s = RadioBrowser.parse(sample)
        assertEquals("Power Türk", s[0].name)
        assertEquals("https://b/y.mp3", s[0].url)
        assertEquals("https://l/i.png", s[0].logo)
        assertEquals(128, s[0].bitrate)
        assertFalse(s[0].hls)
        assertEquals("http://a/z.aac", s[1].url)
        assertNull(s[1].logo)
        assertTrue(s[1].hls)
    }

    @Test fun parseOfANonArrayIsEmpty() {
        assertTrue(RadioBrowser.parse("{\"error\":1}").isEmpty())
    }

    @Test fun codecRoundTripsAStation() {
        val st = RadioBrowser.parse(sample)[0]
        assertEquals(st, StationCodec.decode(StationCodec.encode(st)))
    }

    @Test fun codecRejectsGarbage() {
        assertNull(StationCodec.decode("nonsense"))
        assertNull(StationCodec.decode(""))
    }

    @Test fun searchPathTakesAnOrderAndALanguage() {
        val p = RadioBrowser.searchPath("TR", "", "", 0, order = StationOrder.Trending.param, language = "Turkish")
        assertTrue(p.startsWith("/json/stations/search?order=clicktrend&reverse=true"))
        assertTrue(p.endsWith("&language=turkish"))
    }

    @Test fun parseNamesKeepsNamedEntriesWithStations() {
        val l = RadioBrowser.parseNames("""[{"name":"pop","stationcount":9},{"name":"","stationcount":3},{"name":"x","stationcount":0}]""")
        assertEquals(listOf(NameCount("pop", 9)), l)
    }

    @Test fun parseReadsTheExtraFieldsAndTheCodecKeepsThem() {
        val s = RadioBrowser.parse("""[{"stationuuid":"u","name":"A","url":"http://a/x","homepage":"https://a.example","language":"turkish","votes":7,"clicktrend":-2}]""").single()
        assertEquals("https://a.example", s.homepage)
        assertEquals(7, s.votes)
        assertEquals(-2, s.trend)
        assertEquals(s, StationCodec.decode(StationCodec.encode(s)))
    }

    @Test fun oldSavedFavouritesStillDecode() {
        val old = "u\tA\thttp://a/x\t\tpop\tTR\tMP3\t128\t5\t0"
        val s = StationCodec.decode(old)!!
        assertEquals("", s.homepage)
        assertEquals(0, s.votes)
    }

    @Test fun flagsAreRegionalIndicators() {
        assertEquals("\uD83C\uDDF9\uD83C\uDDF7", Countries.flag("tr"))
        assertEquals("", Countries.flag(""))
    }

    @Test fun countryCountsParseLikeNames() {
        val l = RadioBrowser.parseNames("""[{"name":"TR","stationcount":1500},{"name":"DE","stationcount":900}]""")
        assertEquals(listOf(NameCount("TR", 1500), NameCount("DE", 900)), l)
        assertTrue(RadioBrowser.countriesPath().startsWith("/json/countrycodes"))
    }
}
