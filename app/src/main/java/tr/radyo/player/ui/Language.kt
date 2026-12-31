package tr.radyo.player.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import tr.radyo.core.L10n
import tr.radyo.core.tx
import tr.radyo.player.applyLanguage
import tr.radyo.player.data.Settings

/** The choices: "" (follow the device), then every language under its own name. */
internal fun languageChoices(): List<Pair<String, String>> = listOf("" to tx("Otomatik")) + L10n.LANGUAGES.toList()

/** The setting's title; "Language" is added so it can be found by someone who cannot read the current one. */
internal fun languageTitle(): String = tx("Dil").let { if (it == "Language") it else "$it · Language" }

internal fun languageName(ctx: Context): String = languageChoices().toMap()[Settings.language(ctx)].orEmpty()

/** Keeps the choice and draws the app again in it. */
internal fun pickLanguage(ctx: Context, code: String) {
    Settings.setLanguage(ctx, code)
    applyLanguage(ctx)
    var c: Context? = ctx
    while (c != null && c !is Activity) c = (c as? ContextWrapper)?.baseContext
    (c as? Activity)?.recreate()
}
