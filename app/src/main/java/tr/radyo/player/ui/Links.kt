package tr.radyo.player.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri

/** Opens a link and lets the listener pick the app (browser, YouTube, Spotify…) instead of the one Android would choose. */
/** Whether an app that plays audio links is installed (a TV answers with a stub of its own when there is none). */
internal fun hasExternalPlayer(ctx: Context, url: String): Boolean = runCatching {
    ctx.packageManager.queryIntentActivities(Intent(Intent.ACTION_VIEW).setDataAndType(url.toUri(), "audio/*"), 0)
        .any { it.activityInfo.packageName != ctx.packageName && "stub" !in it.activityInfo.packageName }
}.getOrDefault(false)

internal fun openWithChooser(ctx: Context, url: String, mime: String? = null) {
    val view = Intent(Intent.ACTION_VIEW)
    if (mime != null) view.setDataAndType(url.toUri(), mime) else view.data = url.toUri()
    runCatching { ctx.startActivity(Intent.createChooser(view, "Şununla aç").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(ctx, "Açılamadı", Toast.LENGTH_SHORT).show() }
}
