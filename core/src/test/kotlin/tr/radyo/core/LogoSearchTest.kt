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
}
