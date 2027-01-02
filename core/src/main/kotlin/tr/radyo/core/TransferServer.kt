package tr.radyo.core

import java.io.Closeable
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/**
 * A tiny web page on the home network for moving the backup and the favourites to and from a phone's browser, for a TV
 * that has no file picker. It runs only while the TV shows its screen, and everything sits behind the [code] shown there.
 * The functions are called on the server's own threads.
 */
class TransferServer(
    private val code: String,
    private val backup: () -> String,
    private val playlist: () -> String,
    /** Takes an uploaded file's text and says what came of it, in words for the phone. */
    private val receive: (String) -> String,
    preferredPort: Int = 8765,
) : Closeable {
    private val socket = runCatching { ServerSocket(preferredPort) }.getOrElse { ServerSocket(0) }
    private val pool = Executors.newCachedThreadPool()
    private val wrong = AtomicInteger()
    val port: Int get() = socket.localPort

    init {
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: continue
                runCatching { pool.execute { client.use { runCatching { serve(it) } } } }.onFailure { client.close() }
            }
        }
    }

    override fun close() {
        socket.close()
        pool.shutdown()
    }

    private fun serve(client: Socket) {
        client.soTimeout = 15_000
        val input = client.getInputStream().buffered()
        val request = line(input)?.split(' ') ?: return
        if (request.size < 2) return
        var length = 0
        while (true) {
            val header = line(input) ?: return
            if (header.isEmpty()) break
            if (header.startsWith("Content-Length:", true)) length = header.substringAfter(':').trim().toIntOrNull() ?: 0
        }
        val (method, path) = request[0] to request[1].substringBefore('?')
        val parts = path.trim('/').split('/')
        when {
            path == "/" || path == "/favicon.ico" -> reply(client, 200, HTML, askPage())
            // A code can't be guessed at leisure: after a few wrong ones nothing is served until the screen is opened again.
            wrong.get() >= MAX_WRONG -> reply(client, 403, TEXT, "403")
            parts[0] != code -> { wrong.incrementAndGet(); reply(client, 403, HTML, askPage()) }
            method == "GET" && parts.size == 1 -> reply(client, 200, HTML, filesPage())
            method == "GET" && parts.getOrNull(1) == BACKUP_NAME -> reply(client, 200, TEXT, backup(), BACKUP_NAME)
            method == "GET" && parts.getOrNull(1) == PLAYLIST_NAME -> reply(client, 200, "audio/x-mpegurl; charset=utf-8", playlist(), PLAYLIST_NAME)
            method == "POST" && parts.getOrNull(1) == "upload" -> {
                if (length !in 1..MAX_UPLOAD) return reply(client, 413, TEXT, tx("Dosya okunamadı"))
                val body = ByteArray(length)
                var got = 0
                while (got < length) {
                    val n = input.read(body, got, length - got)
                    if (n < 0) return
                    got += n
                }
                reply(client, 200, TEXT, receive(body.decodeToString().removePrefix("\uFEFF")))
            }
            else -> reply(client, 404, TEXT, "404")
        }
    }

    private fun line(input: InputStream): String? {
        val out = StringBuilder()
        while (out.length < 8192) {
            val c = input.read()
            if (c < 0) return null
            if (c == '\n'.code) return out.toString().trimEnd('\r')
            out.append(c.toChar())
        }
        return null
    }

    private fun reply(client: Socket, status: Int, type: String, body: String, fileName: String? = null) {
        val bytes = body.toByteArray()
        val head = buildString {
            append("HTTP/1.1 ").append(status).append(" -\r\n")
            append("Content-Type: ").append(type).append("\r\n")
            append("Content-Length: ").append(bytes.size).append("\r\n")
            fileName?.let { append("Content-Disposition: attachment; filename=\"").append(it).append("\"\r\n") }
            append("Cache-Control: no-store\r\nConnection: close\r\n\r\n")
        }
        client.getOutputStream().run { write(head.toByteArray()); write(bytes); flush() }
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun page(body: String) = "<!doctype html><html lang=\"${L10n.code}\" dir=\"${if (L10n.rightToLeft) "rtl" else "ltr"}\">" +
        "<head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>Dayı Radyo</title><style>" +
        "body{font:18px system-ui,sans-serif;background:#121c25;color:#f6efe0;max-width:26em;margin:0 auto;padding:1.5em}" +
        "a,button,input{display:block;box-sizing:border-box;width:100%;font:inherit;margin:.6em 0;padding:.8em;border:0;border-radius:.8em;text-align:center}" +
        "a,button{background:#f0783c;color:#121c25;font-weight:700;text-decoration:none}input{background:#1d2c39;color:inherit}" +
        "</style></head><body><h2>Dayı Radyo</h2>$body</body></html>"

    private fun askPage() = page(
        "<form onsubmit=\"location='/'+this.c.value.trim();return false\"><input name=\"c\" inputmode=\"numeric\" autocomplete=\"off\" placeholder=\"" +
            esc(tx("Kod")) + "\" required><button>" + esc(tx("Aç")) + "</button></form>",
    )

    private fun filesPage() = page(
        "<a href=\"/$code/$BACKUP_NAME\">${esc(tx("Yedeği indir"))}</a>" +
            "<a href=\"/$code/$PLAYLIST_NAME\">${esc(tx("Favorileri indir (M3U)"))}</a>" +
            "<h3>${esc(tx("Dosyadan içeri al"))}</h3><p>${esc(tx("Yedek ya da M3U/PLS dosyası seçin. İçindekiler mevcut listeye eklenir."))}</p>" +
            "<input type=\"file\" id=\"f\"><p id=\"r\" role=\"status\"></p>" +
            "<script>f.onchange=async()=>{if(!f.files[0])return;r.textContent='…';" +
            "try{r.textContent=await(await fetch('/$code/upload',{method:'POST',body:f.files[0]})).text()}catch(e){r.textContent='✗'}f.value=''}</script>",
    )

    companion object {
        const val BACKUP_NAME = "dayi-radyo-yedek.txt"
        const val PLAYLIST_NAME = "dayi-radyo-favoriler.m3u"
        private const val MAX_UPLOAD = 2_000_000
        private const val MAX_WRONG = 10
        private const val TEXT = "text/plain; charset=utf-8"
        private const val HTML = "text/html; charset=utf-8"

        /** This device's address on the home network, or null when it is on none. Cable and Wi-Fi come before others. */
        fun lanAddress(): String? = runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .sortedBy { if (it.name.startsWith("wlan") || it.name.startsWith("eth")) 0 else 1 }
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
        }.getOrNull()
    }
}
