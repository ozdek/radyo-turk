package tr.radyo.player.data

import tr.radyo.core.tx
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import tr.radyo.core.Updates
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: Updates.Release) : UpdateState
    data class Downloading(val release: Updates.Release, val percent: Int) : UpdateState
    data class Ready(val release: Updates.Release, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/**
 * Updates from GitHub Releases. Android doesn't let an app outside Google Play install itself silently, so the
 * automatic part is: look for a newer version when the app opens, download it when not on mobile data, check it, and ask;
 * installing is one tap on Android's own confirmation.
 */
class Updater(private val context: Context) {
    private val http = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()
    private val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val dir = File(context.cacheDir, "updates")

    val current: String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty()

    /** The beta app ("Dayı Radyo β") follows the beta pre-releases; the stable app follows the stable releases. */
    private val beta = context.packageName.endsWith(".beta")

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state

    /** Look for updates by itself (each time the app comes to the front, at most every 3 hours) and download them on Wi-Fi. */
    private val _auto = MutableStateFlow(prefs.getBoolean(AUTO, true))
    val auto: StateFlow<Boolean> = _auto

    fun setAuto(on: Boolean) {
        _auto.value = on
        prefs.edit().putBoolean(AUTO, on).apply()
    }

    private fun get(url: String, api: Boolean = false): okhttp3.Response {
        val req = Request.Builder().url(url).header("User-Agent", "DayiRadyo/$current")
            .apply { if (api) header("Accept", "application/vnd.github+json") }
            .build()
        return http.newCall(req).execute()
    }

    /** Asks GitHub for the newest release (the button in the settings, and [look]). */
    suspend fun check(): UpdateState = withContext(Dispatchers.IO) {
        if (_state.value is UpdateState.Downloading) return@withContext _state.value
        val before = _state.value
        _state.value = UpdateState.Checking
        val next = try {
            get(if (beta) Updates.LIST_URL else Updates.LATEST_URL, api = true).use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body.string()
                val release = if (beta) Updates.parseBeta(body) else Updates.parse(body)
                prefs.edit().putLong(LAST, System.currentTimeMillis()).apply()
                when {
                    release == null || !Updates.isNewer(current, release.version) -> UpdateState.UpToDate.also { remember(null) }
                    else -> { remember(release); found(release) }
                }
            }
        } catch (e: CancellationException) {
            _state.value = before
            throw e
        } catch (e: Exception) {
            UpdateState.Failed(tx("GitHub'a ulaşılamadı. İnternet bağlantınızı kontrol edin."))
        }
        _state.value = next
        next
    }

    private fun found(r: Updates.Release) = cached(r)?.let { UpdateState.Ready(r, it) } ?: UpdateState.Available(r)

    private val looking = Mutex()
    /** The version whose download ahead failed: left to the button until the app starts again. */
    private var failed: String? = null

    /**
     * Runs each time the app comes to the front: checks when a check is due, fetches the newer version's APK ahead (not on
     * mobile data), and returns the version to ask the listener about now, if any.
     */
    suspend fun look(): Updates.Release? = looking.withLock {
        if (!_auto.value) return null
        val known = remembered()
        if (Updates.dueForCheck(prefs.getLong(LAST, 0L), System.currentTimeMillis())) {
            // No answer (offline): what was found earlier still counts, and the next start asks again.
            if (check() is UpdateState.Failed && known != null) _state.value = found(known)
        } else if (known != null && _state.value !is UpdateState.Downloading) _state.value = found(known)
        val r = when (val s = _state.value) { is UpdateState.Available -> s.release; is UpdateState.Ready -> s.release; else -> return null }
        if (_state.value is UpdateState.Available && failed != r.version && !onMobileData() && download(r) is UpdateState.Failed) {
            failed = r.version
            _state.value = UpdateState.Available(r)
        }
        r.takeIf { Updates.shouldAsk(current, it.version, prefs.getString(LATER, null), prefs.getLong(LATER_AT, 0L), System.currentTimeMillis()) }
    }

    /** "Sonra": not asked again about [r] for a day. */
    fun later(r: Updates.Release) = prefs.edit().putString(LATER, r.version).putLong(LATER_AT, System.currentTimeMillis()).apply()

    /** What was found is kept on disk, so that a restart between two checks still knows about it. */
    private fun remember(r: Updates.Release?) = prefs.edit().run {
        if (r == null) remove(FOUND) else putString(FOUND, listOf(r.version, r.apkUrl, r.apkSize.toString(), r.sha256Url.orEmpty(), r.notes).joinToString(SEP))
    }.apply()

    private fun remembered(): Updates.Release? {
        val p = prefs.getString(FOUND, null)?.split(SEP, limit = 5)?.takeIf { it.size == 5 } ?: return null
        return Updates.Release(p[0], p[1], p[2].toLongOrNull() ?: 0L, p[3].ifEmpty { null }, p[4]).takeIf { Updates.isNewer(current, it.version) }
    }

    /** True on mobile data, where the quiet download waits for the listener's say-so. */
    fun onMobileData(): Boolean =
        (context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)?.isActiveNetworkMetered == true

    private fun fileFor(r: Updates.Release) = File(dir, "dayi-radyo-${r.version}.apk")

    /** An APK of this version already downloaded and complete. */
    private fun cached(r: Updates.Release): File? = fileFor(r).takeIf { it.isFile && (r.apkSize <= 0 || it.length() == r.apkSize) }

    /** Downloads the APK and checks its size and SHA-256 (from the .sha256 file published with it). */
    suspend fun download(r: Updates.Release): UpdateState = withContext(Dispatchers.IO) {
        cached(r)?.let { return@withContext UpdateState.Ready(r, it).also { s -> _state.value = s } }
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        val part = File(dir, "download.part")
        _state.value = UpdateState.Downloading(r, 0)
        val next = try {
            val digest = MessageDigest.getInstance("SHA-256")
            get(r.apkUrl).use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val total = resp.body.contentLength().takeIf { it > 0 } ?: r.apkSize
                var done = 0L
                var lastPercent = -1
                resp.body.byteStream().use { input ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            digest.update(buf, 0, n)
                            done += n
                            val p = if (total > 0) (done * 100 / total).toInt().coerceIn(0, 100) else 0
                            if (p != lastPercent) { lastPercent = p; _state.value = UpdateState.Downloading(r, p) }
                        }
                    }
                }
                if (r.apkSize > 0 && done != r.apkSize) error("size")
            }
            val got = digest.digest().joinToString("") { "%02x".format(it) }
            val want = r.sha256Url?.let { url -> get(url).use { resp -> if (resp.isSuccessful) Updates.parseSha256(resp.body.string()) else null } }
            if (want != null && want != got) {
                part.delete()
                UpdateState.Failed(tx("İndirilen dosya doğrulanamadı. Daha sonra tekrar deneyin."))
            } else {
                val target = fileFor(r)
                target.delete()
                part.renameTo(target)
                UpdateState.Ready(r, target)
            }
        } catch (e: Exception) {
            part.delete()
            UpdateState.Failed(tx("Güncelleme indirilemedi. Daha sonra tekrar deneyin."))
        }
        _state.value = next
        next
    }

    enum class InstallResult { STARTED, NEEDS_PERMISSION, FAILED }

    /** Hands the APK to Android's installer, which asks the listener to confirm. */
    fun install(file: File): InstallResult {
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            // "Install unknown apps" for Dayı Radyo has to be allowed once, in Android's own settings.
            val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return if (runCatching { context.startActivity(settings) }.isSuccess) InstallResult.NEEDS_PERMISSION else InstallResult.FAILED
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            InstallResult.STARTED
        }.getOrDefault(InstallResult.FAILED)
    }

    /** After an update is installed, the downloaded file is no longer needed. */
    fun cleanUp() {
        dir.listFiles()?.forEach { f ->
            val v = f.name.removePrefix("dayi-radyo-").removeSuffix(".apk")
            if (f.name.endsWith(".part") || !Updates.isNewer(current, v)) f.delete()
        }
    }

    private companion object {
        const val AUTO = "auto"
        const val LAST = "last_check"
        const val LATER = "later"
        const val LATER_AT = "later_at"
        const val FOUND = "found"
        const val SEP = "\u001e"
    }
}
