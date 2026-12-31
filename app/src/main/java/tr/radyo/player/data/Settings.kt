package tr.radyo.player.data

import android.content.Context

/** Settings the service reads too (it shares the app's process and preferences). */
object Settings {
    private const val FILE = "settings"
    private const val COVERS = "covers"

    /** Album covers of the playing song, looked up by its title (default on). */
    fun covers(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(COVERS, true)

    /** The full-screen player (and a small bar in the lists) instead of the split screen (default on). */
    fun fullPlayer(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("fullPlayer", true)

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

    /** The player takes its colours from the cover (default on). */
    fun coverColors(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("coverColors", true)
    fun setCoverColors(ctx: Context, on: Boolean) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("coverColors", on).apply() }

    /** 0 dark blue (default), 1 black for OLED screens, 2 light, 3 what the phone uses. */
    fun theme(ctx: Context): Int = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt("theme", 0)
    fun setTheme(ctx: Context, v: Int) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt("theme", v).apply() }

    /** Round station logos (default off). */
    fun roundLogos(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("roundLogos", false)
    fun setRoundLogos(ctx: Context, on: Boolean) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("roundLogos", on).apply() }

    /** The station lists as a grid of logos instead of rows (the default on a television). */
    fun grid(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("grid", tr.radyo.player.ui.isTvDevice(ctx))
    fun setGrid(ctx: Context, on: Boolean) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("grid", on).apply() }

    /** Tighter station rows (default off). */
    fun compact(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("compact", false)
    fun setCompact(ctx: Context, on: Boolean) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("compact", on).apply() }

    /** The equalizer: on or off, and the level of each band in millibels (comma separated). */
    fun eqOn(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("eqOn", false)
    fun eqLevels(ctx: Context): List<Int> =
        (ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("eqLevels", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }
    fun setEq(ctx: Context, on: Boolean, levels: List<Int>) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("eqOn", on).putString("eqLevels", levels.joinToString(",")).apply()
    }

    /** Lyrics of the playing song, looked up by its title (default on). */
    fun lyrics(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("lyrics", true)
    fun setLyrics(ctx: Context, on: Boolean) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("lyrics", on).apply() }

    /** Look for the logo of stations that have none (default on). */
    fun logoSearch(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("logoSearch", true)
    fun setLogoSearch(ctx: Context, on: Boolean) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("logoSearch", on).apply() }

    /** The countries page: false alphabetical (default), true by number of stations. Turkey stays first either way. */
    /** The language picked in the settings; "" follows the device. */
    fun language(ctx: Context): String = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("language", "").orEmpty()
    fun setLanguage(ctx: Context, v: String) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("language", v).apply() }

    /** What the home page calls the listener; "" greets without a name. */
    fun hail(ctx: Context): String = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("hail", "").orEmpty()
    fun setHail(ctx: Context, v: String) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("hail", v).apply() }

    fun countriesByCount(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("countriesByCount", false)
    fun setCountriesByCount(ctx: Context, on: Boolean) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("countriesByCount", on).apply() }

    /** How hard to look for missing logos: 0 strict, 1 balanced, 2 aggressive (default). */
    fun logoLevel(ctx: Context): Int = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt("logoLevel", 2)
    fun setLogoLevel(ctx: Context, v: Int) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt("logoLevel", v).apply() }

    /** The genres on the home page, by their tag. None picked: the page has no genres part. */
    fun homeGenres(ctx: Context): Set<String> =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("homeGenres", null)?.split(',')?.filter { it.isNotEmpty() }?.toSet()
            ?: setOf("türkü", "haber", "arabesk", "slow", "pop", "rock", "spor", "dini")
    fun setHomeGenres(ctx: Context, v: Set<String>) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("homeGenres", v.joinToString(",")).apply() }

    /** The version whose news was last shown; null before there was such a thing. */
    fun seenVersion(ctx: Context): String? = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("seenVersion", null)
    fun setSeenVersion(ctx: Context, v: String) { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("seenVersion", v).apply() }
}
