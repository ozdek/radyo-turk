package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistsTest {
    @Test fun parsesM3uWithNames() {
        val l = Playlists.parse("#EXTM3U\n#EXTINF:-1 tvg-logo=\"x\",Power Türk\nhttp://a.example/live\n\n#comment\nhttps://b.example:8000/x\nrtmp://no\n")
        assertEquals(listOf(Playlists.Entry("Power Türk", "http://a.example/live"), Playlists.Entry("b.example", "https://b.example:8000/x")), l)
    }

    @Test fun parsesPls() {
        val l = Playlists.parse("[playlist]\nNumberOfEntries=2\nFile1=http://a.example/1\nTitle1=Bir\nFile2=http://a.example/2\nLength2=-1\n")
        assertEquals(listOf(Playlists.Entry("Bir", "http://a.example/1"), Playlists.Entry("a.example", "http://a.example/2")), l)
    }

    @Test fun writesM3uThatReadsBack() {
        val s = RadioStation("u", "Kral\nFM", "http://a.example/live", "https://l/k.png", "", "TR", "MP3", 128, 0)
        val text = Playlists.writeM3u(listOf(s))
        assertTrue(text.startsWith("#EXTM3U\n#EXTINF:-1 tvg-logo=\"https://l/k.png\",Kral FM\n"))
        assertEquals(listOf(Playlists.Entry("Kral FM", "http://a.example/live")), Playlists.parse(text))
    }

    @Test fun customStationNeedsAGoodLinkAndKeepsItsIdForTheSameLink() {
        val a = Playlists.customStation(" Benim Radyom ", " http://a.example:8000/live ")!!
        val b = Playlists.customStation("Other name", "https://a.example:8000/live/")!!
        assertEquals("Benim Radyom", a.name)
        assertEquals(a.uuid, b.uuid)
        assertTrue(a.uuid.startsWith("custom-"))
        assertNull(Playlists.customStation("x", "ftp://a.example/live"))
        assertNull(Playlists.customStation("x", "http://a"))
        assertTrue(Playlists.customStation("", "https://a.example/x.m3u8")!!.hls)
    }
}
