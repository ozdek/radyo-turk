package tr.radyo.core

import com.squareup.moshi.JsonReader
import okio.Buffer

/** Finding out whether a newer version is on GitHub Releases. No network in here: see the app's updater. */
object Updates {
    const val LATEST_URL = "https://api.github.com/repos/ozdek/radyo-turk/releases/latest"

    /** The newest releases, for the beta channel (pre-releases are not in `releases/latest`). */
    const val LIST_URL = "https://api.github.com/repos/ozdek/radyo-turk/releases?per_page=100"

    /** The APK is only ever fetched from this repository's release downloads. */
    const val ALLOWED_PREFIX = "https://github.com/ozdek/radyo-turk/releases/download/"

    data class Release(
        /** "1.2.3" (without the leading v). */
        val version: String,
        val apkUrl: String,
        val apkSize: Long,
        /** The `.sha256` file published next to the APK, when there is one. */
        val sha256Url: String?,
        val notes: String,
    )

    /** The release in GitHub's `releases/latest` answer, or null when it has no usable APK. */
    fun parse(json: String): Release? {
        val r = JsonReader.of(Buffer().writeUtf8(json))
        return if (r.peek() == JsonReader.Token.BEGIN_OBJECT) readRelease(r, beta = false) else null
    }

    /**
     * The newest beta pre-release (with its `dayi-radyo-beta.apk`) in GitHub's list of releases, or null. The list is ordered by
     * tag name as text ("beta.9" before "beta.10"), so the highest beta number is picked, not the first one.
     */
    fun parseBeta(json: String): Release? {
        val r = JsonReader.of(Buffer().writeUtf8(json))
        if (r.peek() != JsonReader.Token.BEGIN_ARRAY) return null
        r.beginArray()
        var found: Release? = null
        while (r.hasNext()) {
            val one = readRelease(r, beta = true)
            if (one != null && (found == null || isNewer(found.version, one.version))) found = one
        }
        r.endArray()
        return found
    }

    private fun readRelease(r: JsonReader, beta: Boolean): Release? {
        var tag = ""; var notes = ""; var draft = false; var pre = false
        class Asset(val name: String, val url: String, val size: Long)
        val assets = ArrayList<Asset>()
        r.beginObject()
        while (r.hasNext()) {
            val key = r.nextName()
            if (r.peek() == JsonReader.Token.NULL) { r.skipValue(); continue }
            when (key) {
                "tag_name" -> tag = r.nextString()
                "body" -> notes = r.nextString()
                "draft" -> draft = r.nextBoolean()
                "prerelease" -> pre = r.nextBoolean()
                "assets" -> {
                    r.beginArray()
                    while (r.hasNext()) {
                        var name = ""; var url = ""; var size = 0L
                        r.beginObject()
                        while (r.hasNext()) {
                            val k = r.nextName()
                            if (r.peek() == JsonReader.Token.NULL) { r.skipValue(); continue }
                            when (k) {
                                "name" -> name = r.nextString()
                                "browser_download_url" -> url = r.nextString()
                                "size" -> size = r.nextLong()
                                else -> r.skipValue()
                            }
                        }
                        r.endObject()
                        assets += Asset(name, url, size)
                    }
                    r.endArray()
                }
                else -> r.skipValue()
            }
        }
        r.endObject()
        if (draft || tag.isBlank()) return null
        // The stable channel never takes a pre-release; the beta channel takes only one.
        if (pre == !beta) return null
        val apk = if (beta) assets.firstOrNull { it.name == "dayi-radyo-beta.apk" }
        else assets.firstOrNull { it.name == "dayi-radyo.apk" } ?: assets.firstOrNull { it.name.endsWith(".apk") }
        apk ?: return null
        if (!apk.url.startsWith(ALLOWED_PREFIX)) return null
        val sha = assets.firstOrNull { it.name == apk.name + ".sha256" }?.url?.takeIf { it.startsWith(ALLOWED_PREFIX) }
        return Release(tag.removePrefix("v"), apk.url, apk.size, sha, notes.trim())
    }

    /** True when [latest] is a higher version than [current] ("1.10.0" > "1.9.0"; a "-suffix" build ranks below its release). */
    fun isNewer(current: String, latest: String): Boolean {
        fun nums(v: String) = v.removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val a = nums(current); val b = nums(latest)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (y != x) return y > x
        }
        // Betas of the same version are told apart by their number ("1.7.0-beta.12" < "1.7.0-beta.13").
        val x = beta(current); val y = beta(latest)
        if (x != null && y != null) return y > x
        return current.contains('-') && !latest.contains('-')
    }

    /** How often the app looks by itself when it comes to the front, and how long "Later" keeps the question away. */
    const val CHECK_EVERY_MS = 3 * 3_600_000L
    const val LATER_MS = 24 * 3_600_000L

    /** A clock set back counts as "long ago", so a wrong date can't stop the checks for good. */
    fun dueForCheck(lastCheckAt: Long, now: Long): Boolean = now - lastCheckAt !in 0 until CHECK_EVERY_MS

    /** Ask about [latest] unless the listener said "Later" to exactly that version within the last day. */
    fun shouldAsk(current: String, latest: String, laterVersion: String?, laterAt: Long, now: Long): Boolean =
        isNewer(current, latest) && (latest != laterVersion || now - laterAt !in 0 until LATER_MS)

    /** Notes written in both languages ("### Türkçe", then "### English"): the part for [language], English for any
     *  language but Turkish. Notes without both headings come back whole. */
    fun notesFor(notes: String, language: String): String {
        val lines = notes.lines()
        val turkish = lines.indexOfFirst { it.trim() == "### Türkçe" }
        val english = lines.indexOfFirst { it.trim() == "### English" }
        if (turkish < 0 || english < turkish) return notes
        val part = if (language == "tr") lines.subList(turkish + 1, english) else lines.subList(english + 1, lines.size)
        return part.joinToString("\n").trim()
    }

    /** Release notes as plain lines for a dialog: Markdown marks, links' addresses and the checksum lines are left out. */
    fun plainNotes(notes: String): String = notes.lines()
        .map { it.trim().replace(Regex("^#+\\s*"), "").replace(Regex("^[-*]\\s+"), "• ").replace("**", "").replace("`", "").replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1") }
        .filter { it.isNotBlank() && !it.contains("sha256", ignoreCase = true) && !Regex("[0-9a-f]{64}").containsMatchIn(it) }
        .joinToString("\n")

    private fun beta(v: String): Int? = Regex("-beta\\.(\\d+)").find(v)?.groupValues?.get(1)?.toIntOrNull()

    /** The hash in a `sha256sum` file ("<64 hex>  name"), lowercase, or null. */
    fun parseSha256(text: String): String? =
        Regex("\\b[0-9a-fA-F]{64}\\b").find(text)?.value?.lowercase()
}
