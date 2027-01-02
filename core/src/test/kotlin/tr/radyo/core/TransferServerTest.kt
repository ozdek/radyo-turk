package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class TransferServerTest {
    private var received = ""

    private fun server() = TransferServer("123456", { "BACKUP ş" }, { "#EXTM3U\n" }, { received = it; "tamam" }, preferredPort = 0)

    private fun call(s: TransferServer, path: String, body: String? = null): Pair<Int, String> {
        val c = URL("http://127.0.0.1:${s.port}$path").openConnection() as HttpURLConnection
        if (body != null) { c.doOutput = true; c.outputStream.use { it.write(body.toByteArray()) } }
        val code = c.responseCode
        return code to (if (code < 400) c.inputStream else c.errorStream).readBytes().decodeToString()
    }

    @Test fun servesTheFilesBehindTheCode() = server().use { s ->
        assertTrue(call(s, "/").second.contains("<form"))
        assertTrue(call(s, "/123456").second.contains("dayi-radyo-yedek.txt"))
        assertEquals("BACKUP ş", call(s, "/123456/dayi-radyo-yedek.txt").second)
        assertEquals("#EXTM3U\n", call(s, "/123456/dayi-radyo-favoriler.m3u").second)
        assertEquals("tamam", call(s, "/123456/upload", "\uFEFFyüklenen\nsatır").second)
        assertEquals("yüklenen\nsatır", received)
    }

    @Test fun locksAfterWrongCodes() = server().use { s ->
        assertEquals(403, call(s, "/000000/dayi-radyo-yedek.txt").first)
        repeat(9) { call(s, "/00000$it/upload", "x") }
        assertEquals("", received)
        assertEquals(403, call(s, "/123456").first)
    }
}
