package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoSearchTest {
    private fun st(name: String, logo: String?) = RadioStation("u$name", name, "http://a", logo, "", "TR", "MP3", 128, 0)

    @Test fun initials() {
        assertEquals("PT", LogoSearch.initials("Power Türk"))
        assertEquals("SF", LogoSearch.initials("Süper FM"))
        assertEquals("K", LogoSearch.initials("Kral"))
        assertEquals("FM", LogoSearch.initials("FM"))
        assertEquals("İR", LogoSearch.initials("istanbul radyo"))
        assertEquals("?", LogoSearch.initials("  "))
    }

    @Test fun colourIsStable() {
        assertEquals(LogoSearch.color("Power Türk"), LogoSearch.color("power türk (128k)"))
    }

    @Test fun anotherEntryOfTheSameRadioGivesItsLogo() {
        val l = listOf(st("Power FM (hd)", null), st("Power Fm", "https://l/p.png"), st("Other", "https://l/o.png"))
        assertEquals("https://l/p.png", LogoSearch.fromSameName("POWER FM", l))
        assertNull(LogoSearch.fromSameName("Kral", l))
    }

    @Test fun iconFromHtmlPrefersTouchIconThenShareImage() {
        val html = """<html><head><meta property="og:image" content="/share.jpg"><link rel="apple-touch-icon" href="icons/t.png"><link rel="icon" href="/f.ico"></head>"""
        assertEquals("https://x.example/a/icons/t.png", LogoSearch.iconFromHtml(html, "https://x.example/a/"))
        assertEquals("https://x.example/share.jpg", LogoSearch.iconFromHtml("""<meta property='og:image' content='/share.jpg'>""", "https://x.example/"))
        assertNull(LogoSearch.iconFromHtml("<html></html>", "https://x.example/"))
    }

    @Test fun wikiPagesAreParsedAndMatchedStrictly() {
        val json = """{"query":{"pages":{"1":{"title":"Power Türk","thumbnail":{"source":"https://w/p.png","width":1}},"2":{"title":"Başka","thumbnail":{"source":"https://w/b.png"}},"3":{"title":"Resimsiz"}}}}"""
        val pages = LogoSearch.parseWiki(json)
        assertEquals(2, pages.size)
        assertEquals("https://w/p.png", LogoSearch.pickWiki("Power Türk", pages))
        assertNull(LogoSearch.pickWiki("Kral FM", pages))
        assertTrue(LogoSearch.byNamePath("Süper FM").endsWith("S%C3%BCper%20FM?hidebroken=true&limit=15"))
    }

    @Test fun looseKeyDropsWordsEveryRadioHas() {
        assertEquals(LogoSearch.looseKey("Kral FM"), LogoSearch.looseKey("KRAL Radyo (128k)"))
        assertEquals("fm", LogoSearch.looseKey("FM").take(2))
        assertEquals("Kral", LogoSearch.looseQuery("Kral FM"))
    }

    @Test fun sameStreamAndLooseNameGiveTheLogo() {
        val l = listOf(RadioStation("a", "Kral Radyo", "https://s.example/live/", "https://l/k.png", "", "TR", "MP3", 128, 0))
        assertEquals("https://l/k.png", LogoSearch.fromSameStream("http://s.example/live", l))
        assertEquals("https://l/k.png", LogoSearch.fromLooseName("Kral FM", l))
        assertNull(LogoSearch.fromLooseName("Power FM", l))
    }

    @Test fun siteIsGuessedFromTheStream() {
        assertEquals("https://kralfm.com.tr", LogoSearch.siteFromStream("https://yayin.kralfm.com.tr:8080/live"))
        assertEquals("https://kralfm.com", LogoSearch.siteFromStream("http://stream.kralfm.com/x"))
        assertNull(LogoSearch.siteFromStream("http://192.168.1.2:8000/x"))
        assertNull(LogoSearch.siteFromStream("https://playerservices.streamtheworld.com/api"))
        assertTrue(LogoSearch.siteRelated("Kral FM", "https://kralfm.com.tr"))
        assertTrue(!LogoSearch.siteRelated("Power Türk", "https://kralfm.com.tr"))
    }

    @Test fun candidatesAreOrderedAndAbsolute() {
        val html = """<link rel="icon" href="/f.png"><link rel="apple-touch-icon" sizes="57x57" href="/t57.png"><link rel="apple-touch-icon" sizes="180x180" href="/t180.png">
            <meta property="og:image" content="https://x.example/og.jpg"><img src="/img/logo.png"><link rel="manifest" href="/m.json">"""
        val c = LogoSearch.iconCandidates(html, "https://x.example/")
        assertEquals(listOf("https://x.example/t180.png", "https://x.example/t57.png", "https://x.example/img/logo.png", "https://x.example/f.png", "https://x.example/og.jpg"), c)
        assertEquals("https://x.example/m.json", LogoSearch.manifestUrl(html, "https://x.example/"))
        assertEquals(listOf("https://x.example/big.png", "https://x.example/small.png"),
            LogoSearch.iconsFromManifest("""{"icons":[{"src":"small.png","sizes":"48x48"},{"src":"/big.png","sizes":"512x512"}]}""", "https://x.example/"))
    }
}
