package tr.radyo.core

import com.squareup.moshi.JsonReader
import okio.Buffer

/** Finding out whether a newer version is on GitHub Releases. No network in here: see the app's updater. */
object Updates {
    const val LATEST_URL = "https://api.github.com/repos/ozdek/radyo-turk/releases/latest"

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
        if (r.peek() != JsonReader.Token.BEGIN_OBJECT) return null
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
        if (draft || pre || tag.isBlank()) return null
        val apk = assets.firstOrNull { it.name == "dayi-radyo.apk" }
            ?: assets.firstOrNull { it.name.endsWith(".apk") }
            ?: return null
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
        return current.contains('-') && !latest.contains('-')
    }

    /** The hash in a `sha256sum` file ("<64 hex>  name"), lowercase, or null. */
    fun parseSha256(text: String): String? =
        Regex("\\b[0-9a-fA-F]{64}\\b").find(text)?.value?.lowercase()
}
