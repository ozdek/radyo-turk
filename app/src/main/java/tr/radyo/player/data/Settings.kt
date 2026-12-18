package tr.radyo.player.data

import android.content.Context

/** Settings the service reads too (it shares the app's process and preferences). */
object Settings {
    private const val FILE = "settings"
    private const val COVERS = "covers"

    /** Album covers of the playing song, looked up by its title (default on). */
    fun covers(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(COVERS, true)

    /** The full-screen player (and a small bar in the lists) instead of the split screen (default off). */
    fun fullPlayer(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("fullPlayer", false)

    fun setFullPlayer(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("fullPlayer", on).apply()
    }

    /** Open on the favourites when the app starts (default off). */
    fun startFavorites(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("startFavorites", false)

    fun setStartFavorites(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("startFavorites", on).apply()
    }

    fun setCovers(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(COVERS, on).apply()
    }
}
