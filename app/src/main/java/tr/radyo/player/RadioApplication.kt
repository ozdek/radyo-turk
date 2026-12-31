package tr.radyo.player

import android.app.Application
import android.content.Context
import android.content.res.Resources
import tr.radyo.core.L10n
import tr.radyo.player.data.Settings
import java.util.TimeZone

/** Sets the language before anything (screen, player service or car) asks for a word. */
class RadioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        applyLanguage(this)
    }
}

/** The language picked in the settings, or else the one that fits the device. */
internal fun applyLanguage(ctx: Context) {
    val picked = Settings.language(ctx)
    L10n.use(picked.ifEmpty { L10n.automatic(Resources.getSystem().configuration.locales[0].language, TimeZone.getDefault().id) })
}
