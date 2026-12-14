package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesTest {
    private val base = "https://github.com/ozdek/radyo-turk/releases/download/v1.2.4/"

    private fun release(assets: String, extra: String = "") = """
        {"tag_name":"v1.2.4","name":"Dayı Radyo 1.2.4","draft":false,"prerelease":false,"body":"  Notlar  ",$extra
         "assets":[$assets]}
    """.trimIndent()

    private fun asset(name: String, url: String = base + name, size: Int = 3147514) =
        """{"name":"$name","browser_download_url":"$url","size":$size,"state":"uploaded"}"""

    @Test fun parsesTheStableApkAndItsHash() {
        val j = release(listOf(asset("dayi-radyo-v1.2.4.apk"), asset("dayi-radyo-v1.2.4.apk.sha256"), asset("dayi-radyo.apk"), asset("dayi-radyo.apk.sha256")).joinToString(","))
        val r = Updates.parse(j)!!
        assertEquals("1.2.4", r.version)
        assertEquals(base + "dayi-radyo.apk", r.apkUrl)
        assertEquals(base + "dayi-radyo.apk.sha256", r.sha256Url)
        assertEquals(3147514L, r.apkSize)
        assertEquals("Notlar", r.notes)
    }

    @Test fun fallsBackToTheVersionedApk() {
        val r = Updates.parse(release(asset("dayi-radyo-v1.2.4.apk")))!!
        assertEquals(base + "dayi-radyo-v1.2.4.apk", r.apkUrl)
        assertNull(r.sha256Url)
    }

    @Test fun refusesDraftsPrereleasesAndReleasesWithoutAnApk() {
        assertNull(Updates.parse(release(asset("dayi-radyo.apk")).replace("\"draft\":false", "\"draft\":true")))
        assertNull(Updates.parse(release(asset("dayi-radyo.apk")).replace("\"prerelease\":false", "\"prerelease\":true")))
        assertNull(Updates.parse(release(asset("notes.txt"))))
        assertNull(Updates.parse("[]"))
        assertNull(Updates.parse("{\"message\":\"Not Found\"}"))
    }

    @Test fun neverTakesAnApkFromAnotherAddress() {
        assertNull(Updates.parse(release(asset("dayi-radyo.apk", "https://evil.example/dayi-radyo.apk"))))
        assertNull(Updates.parse(release(asset("dayi-radyo.apk", "https://github.com/someone/else/releases/download/v1/dayi-radyo.apk"))))
    }

    @Test fun comparesVersionsByNumber() {
        assertTrue(Updates.isNewer("1.2.3", "1.2.4"))
        assertTrue(Updates.isNewer("1.9.0", "1.10.0"))
        assertTrue(Updates.isNewer("1.2.9", "2.0.0"))
        assertFalse(Updates.isNewer("1.2.3", "1.2.3"))
        assertFalse(Updates.isNewer("1.3.0", "1.2.9"))
        assertTrue(Updates.isNewer("1.2.3-auto", "1.2.3"))
        assertFalse(Updates.isNewer("1.2.3", "1.2.3-auto"))
        assertTrue(Updates.isNewer("v1.0", "v1.0.1"))
    }

    @Test fun readsTheHashFromAShaFile() {
        val h = "ab".repeat(32)
        assertEquals(h, Updates.parseSha256("$h  dayi-radyo.apk\n"))
        assertEquals(h, Updates.parseSha256(h.uppercase()))
        assertNull(Updates.parseSha256("no hash here"))
    }
}
