package tr.radyo.player.data

import android.content.Context

/** Settings the service reads too (it shares the app's process and preferences). */
object Settings {
    private const val FILE = "settings"
    private const val COVERS = "covers"

    /** Album covers of the playing song, looked up by its title (default on). */
    fun covers(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(COVERS, true)

    fun setCovers(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(COVERS, on).apply()
    }
}
