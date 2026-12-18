package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsTest {
    private val json = """[
      {"trackName":"Other","artistName":"Someone","plainLyrics":"nope"},
      {"trackName":"Şımarık","artistName":"Tarkan","plainLyrics":" la la \n la ","syncedLyrics":"[00:01.00] la"},
      {"trackName":"Şımarık","artistName":"Tarkan","plainLyrics":null,"instrumental":true}]"""

    @Test fun onlyArtistDashSongTitlesAreLookedUp() {
        assertTrue(Lyrics.lookupable("Tarkan - Şımarık"))
        assertFalse(Lyrics.lookupable("Haber bülteni"))
    }

    @Test fun searchUrlEncodesTheTitle() {
        assertEquals("https://lrclib.net/api/search?q=Tarkan+%C5%9E%C4%B1mar%C4%B1k", Lyrics.searchUrl("Tarkan - Şımarık"))
    }

    @Test fun parseKeepsResultsWithLyrics() {
        assertEquals(2, Lyrics.parse(json).size)
    }

    @Test fun pickTakesTheMatchingSong() {
        assertEquals("la la \n la", Lyrics.pick("Tarkan - Şımarık", Lyrics.parse(json)))
    }

    @Test fun pickRefusesAnotherSong() {
        assertNull(Lyrics.pick("Sezen Aksu - Hadi Bakalım", Lyrics.parse(json)))
    }
}
