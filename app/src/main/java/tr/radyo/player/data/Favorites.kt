package tr.radyo.player.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import tr.radyo.core.RadioStation
import tr.radyo.core.StationCodec

/** The listener's favourite stations, kept on the phone (nothing is sent anywhere). */
class Favorites(context: Context) {
    private val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<RadioStation>> = _items

    private fun load(): List<RadioStation> =
        (prefs.getStringSet(KEY, emptySet()) ?: emptySet())
            .mapNotNull { StationCodec.decode(it) }
            .sortedBy { it.name.lowercase() }

    fun isFavorite(uuid: String) = _items.value.any { it.uuid == uuid }

    fun toggle(station: RadioStation) {
        val next = if (isFavorite(station.uuid)) _items.value.filterNot { it.uuid == station.uuid }
        else (_items.value + station).sortedBy { it.name.lowercase() }
        _items.value = next
        prefs.edit().putStringSet(KEY, next.map { StationCodec.encode(it) }.toSet()).apply()
    }

    private companion object { const val KEY = "stations" }
}
