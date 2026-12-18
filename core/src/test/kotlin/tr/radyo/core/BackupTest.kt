package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTest {
    private fun st(id: String) = RadioStation(id, "Radyo $id", "http://a/$id", null, "pop", "TR", "MP3", 128, 1, false, "https://h/$id", "turkish", 3, 1)

    @Test fun roundTrip() {
        val d = Backup.Data(listOf(st("a"), st("b")), listOf(st("c")), listOf(st("d")))
        assertEquals(d, Backup.read(Backup.write(d)))
    }

    @Test fun foreignFilesAreRefused() {
        assertNull(Backup.read("hello"))
        assertNull(Backup.read(""))
    }

    @Test fun brokenLinesAreSkipped() {
        val text = Backup.HEADER + "\nF:broken\nX:whatever\n" + "F:" + StationCodec.encode(st("a")) + "\n"
        assertEquals(listOf(st("a")), Backup.read(text)!!.favorites)
    }

    @Test fun songLinksEncodeTheTitle() {
        assertTrue(SongLinks.youtube("Tarkan - Şımarık").contains("search_query=Tarkan+-+%C5%9E%C4%B1mar%C4%B1k"))
        assertTrue(SongLinks.spotify("A B").endsWith("/A%20B"))
        assertTrue(SongLinks.lyrics("A").contains("%C5%9Fark%C4%B1+s%C3%B6zleri"))
    }
}
