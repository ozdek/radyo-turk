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

    /** Ask before playing on mobile data (default on). */
    fun warnMobile(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("warnMobile", true)
    fun setWarnMobile(ctx: Context, on: Boolean) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("warnMobile", on).apply() }

    /** What to play when the app opens: 0 nothing, 1 the last radio, 2 the first favourite. */
    fun startPlay(ctx: Context): Int = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt("startPlay", 0)
    fun setStartPlay(ctx: Context, v: Int) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt("startPlay", v).apply() }

    /** Carry on playing when a wired or Bluetooth headset is connected (default off). */
    fun headsetResume(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("headsetResume", false)
    fun setHeadsetResume(ctx: Context, on: Boolean) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("headsetResume", on).apply() }
}
