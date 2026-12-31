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

    private fun pre(tag: String, n: Int, name: String = "dayi-radyo-beta.apk") =
        """{"tag_name":"$tag","draft":false,"prerelease":true,"body":"b$n","assets":[
            {"name":"$name","browser_download_url":"${"https://github.com/ozdek/radyo-turk/releases/download/$tag/"}$name","size":$n}]}"""

    @Test fun betaChannelTakesTheNewestPrerelease() {
        val stable = release(asset("dayi-radyo.apk"))
        val list = "[" + listOf(pre("v1.7.0-beta.9", 9), stable, pre("v1.7.0-beta.8", 8)).joinToString(",") + "]"
        val r = Updates.parseBeta(list)!!
        assertEquals("1.7.0-beta.9", r.version)
        assertEquals(9L, r.apkSize)
    }

    @Test fun betaChannelIgnoresStableReleases() {
        assertNull(Updates.parseBeta("[" + release(asset("dayi-radyo.apk")) + "]"))
        assertNull(Updates.parseBeta("[]"))
        assertNull(Updates.parseBeta(pre("v1.7.0-beta.1", 1)))
    }

    @Test fun stableChannelIgnoresPrereleases() {
        assertNull(Updates.parse(pre("v1.7.0-beta.1", 1, "dayi-radyo.apk")))
    }

    @Test fun betasAreOrderedByNumber() {
        assertTrue(Updates.isNewer("1.7.0-beta.9", "1.7.0-beta.10"))
        assertFalse(Updates.isNewer("1.7.0-beta.10", "1.7.0-beta.10"))
        assertFalse(Updates.isNewer("1.7.0-beta.10", "1.7.0-beta.9"))
        assertTrue(Updates.isNewer("1.6.2", "1.7.0-beta.1"))
    }

    @Test fun betaChannelPicksTheHighestNumberEvenWhenTheListIsOrderedAsText() {
        fun pre(n: Int): String {
            val u = "https://github.com/ozdek/radyo-turk/releases/download/v1.7.0-beta.$n/"
            return """{"tag_name":"v1.7.0-beta.$n","draft":false,"prerelease":true,"body":"","assets":[{"name":"dayi-radyo-beta.apk","browser_download_url":"${u}dayi-radyo-beta.apk","size":5}]}"""
        }
        // GitHub lists tags by name as text: 9, 2, 10, 1.
        val r = Updates.parseBeta("[" + listOf(9, 2, 10, 1).joinToString(",") { pre(it) } + "]")!!
        assertEquals("1.7.0-beta.10", r.version)
    }

    @Test fun looksEveryThreeHours() {
        val h = 3_600_000L
        assertTrue(Updates.dueForCheck(0, 100 * h))
        assertFalse(Updates.dueForCheck(98 * h, 100 * h))
        assertTrue(Updates.dueForCheck(97 * h, 100 * h))
        assertTrue(Updates.dueForCheck(200 * h, 100 * h)) // the clock was set back
    }

    @Test fun laterMeansTomorrow() {
        val h = 3_600_000L
        assertTrue(Updates.shouldAsk("2.0.4", "2.1.0", null, 0, 100 * h))
        assertFalse(Updates.shouldAsk("2.0.4", "2.1.0", "2.1.0", 90 * h, 100 * h))
        assertTrue(Updates.shouldAsk("2.0.4", "2.1.0", "2.1.0", 76 * h, 100 * h))
        assertTrue(Updates.shouldAsk("2.0.4", "2.1.1", "2.1.0", 99 * h, 100 * h)) // a newer one than the one put off
        assertFalse(Updates.shouldAsk("2.1.0", "2.1.0", null, 0, 100 * h))
    }

    @Test fun notesInTheListenersLanguage() {
        val both = "### Türkçe\n\n- Yeni\n\n### English\n\n- New"
        assertEquals("- Yeni", Updates.notesFor(both, "tr"))
        assertEquals("- New", Updates.notesFor(both, "en"))
        assertEquals("- New", Updates.notesFor(both.replace("\n", "\r\n"), "de"))
        assertEquals("- Eski", Updates.notesFor("- Eski", "en"))
    }

    @Test fun notesAsPlainLines() {
        assertEquals(
            "Arayüz\n• Yeni ana sayfa\n• Bak: site",
            Updates.plainNotes("### Arayüz\n\n- **Yeni** ana sayfa\n- Bak: [site](https://x.y)\nSHA256: " + "a".repeat(64)),
        )
    }
}
