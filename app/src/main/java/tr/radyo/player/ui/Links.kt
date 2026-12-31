package tr.radyo.player.ui

import tr.radyo.core.tx
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri

/** Opens a link and lets the listener pick the app (browser, YouTube, Spotify…) instead of the one Android would choose. */
internal fun openWithChooser(ctx: Context, url: String) {
    val view = Intent(Intent.ACTION_VIEW, url.toUri())
    runCatching { ctx.startActivity(Intent.createChooser(view, tx("Şununla aç")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(ctx, tx("Açılamadı"), Toast.LENGTH_SHORT).show() }
}
