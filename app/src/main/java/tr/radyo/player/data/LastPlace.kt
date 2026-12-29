package tr.radyo.player.data

import android.content.Context
import tr.radyo.core.Countries
import tr.radyo.core.StationOrder

/** Where the listener was (the page and what the directory was narrowed to), so that opening the app again carries on there. */
data class LastPlace(
    val page: Int = 0,
    /** Phone: 1 when Keşfet showed the countries. */
    val discover: Int = 0,
    val country: String = Countries.DEFAULT,
    val tag: String = "",
    val query: String = "",
    val language: String = "",
    val order: StationOrder = StationOrder.Popular,
) {
    companion object {
        /** The app has already been on screen since this process started (a playing radio keeps it alive). */
        var shown = false

        private fun prefs(ctx: Context) = ctx.getSharedPreferences("place", Context.MODE_PRIVATE)

        fun get(ctx: Context): LastPlace = prefs(ctx).run {
            LastPlace(
                getInt("page", 0), getInt("discover", 0), getString("country", null) ?: Countries.DEFAULT,
                getString("tag", null).orEmpty(), getString("query", null).orEmpty(), getString("language", null).orEmpty(),
                StationOrder.entries.firstOrNull { it.name == getString("order", null) } ?: StationOrder.Popular,
            )
        }

        fun setPage(ctx: Context, page: Int, discover: Int) = prefs(ctx).edit().putInt("page", page).putInt("discover", discover).apply()

        fun setList(ctx: Context, country: String, tag: String, query: String, language: String, order: StationOrder) =
            prefs(ctx).edit().putString("country", country).putString("tag", tag).putString("query", query)
                .putString("language", language).putString("order", order.name).apply()
    }
}
