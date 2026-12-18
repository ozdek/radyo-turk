package tr.radyo.player.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri

/** Opens a link and lets the listener pick the app (browser, YouTube, Spotify…) instead of the one Android would choose. */
internal fun openWithChooser(ctx: Context, url: String, mime: String? = null) {
    val view = Intent(Intent.ACTION_VIEW)
    if (mime != null) view.setDataAndType(url.toUri(), mime) else view.data = url.toUri()
    runCatching { ctx.startActivity(Intent.createChooser(view, "Şununla aç").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(ctx, "Açılamadı", Toast.LENGTH_SHORT).show() }
}
