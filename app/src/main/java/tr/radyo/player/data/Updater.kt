package tr.radyo.player.data

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
 * automatic part is: look for a newer version now and then, download it when not on mobile data, check it, and leave
 * it ready; installing is one tap on Android's own confirmation.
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

    /** Look for updates by itself (on start, at most twice a day) and download them on Wi-Fi. */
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

    /** Asks GitHub for the newest release. [auto]: the quiet start-up check, which only runs every 12 hours. */
    suspend fun check(auto: Boolean = false): UpdateState = withContext(Dispatchers.IO) {
        if (auto) {
            if (!_auto.value || System.currentTimeMillis() - prefs.getLong(LAST, 0L) < 12 * 3_600_000L) return@withContext _state.value
        }
        if (_state.value is UpdateState.Downloading) return@withContext _state.value
        _state.value = UpdateState.Checking
        val next = try {
            get(if (beta) Updates.LIST_URL else Updates.LATEST_URL, api = true).use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body.string()
                val release = if (beta) Updates.parseBeta(body) else Updates.parse(body)
                prefs.edit().putLong(LAST, System.currentTimeMillis()).apply()
                when {
                    release == null || !Updates.isNewer(current, release.version) -> UpdateState.UpToDate
                    else -> cached(release)?.let { UpdateState.Ready(release, it) } ?: UpdateState.Available(release)
                }
            }
        } catch (e: Exception) {
            UpdateState.Failed("GitHub'a ulaşılamadı. İnternet bağlantınızı kontrol edin.")
        }
        _state.value = next
        next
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
                UpdateState.Failed("İndirilen dosya doğrulanamadı. Daha sonra tekrar deneyin.")
            } else {
                val target = fileFor(r)
                target.delete()
                part.renameTo(target)
                UpdateState.Ready(r, target)
            }
        } catch (e: Exception) {
            part.delete()
            UpdateState.Failed("Güncelleme indirilemedi. Daha sonra tekrar deneyin.")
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
    }
}
