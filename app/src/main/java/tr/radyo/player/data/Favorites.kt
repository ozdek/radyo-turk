package tr.radyo.player.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import tr.radyo.core.RadioStation
import tr.radyo.core.StationCodec

/** The listener's favourite stations in the order they were arranged, kept on the phone (nothing is sent anywhere). */
class Favorites(context: Context) {
    private val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<RadioStation>> = _items

    private fun load(): List<RadioStation> {
        prefs.getString(ORDERED, null)?.let { s -> return s.split(SEP).filter { it.isNotBlank() }.mapNotNull { StationCodec.decode(it) } }
        // Before the order could be changed they were a set, shown alphabetically.
        return (prefs.getStringSet(KEY, emptySet()) ?: emptySet()).mapNotNull { StationCodec.decode(it) }.sortedBy { it.name.lowercase() }
    }

    private fun save(list: List<RadioStation>) {
        _items.value = list
        prefs.edit().putString(ORDERED, list.joinToString(SEP) { StationCodec.encode(it) }).apply()
    }

    fun isFavorite(uuid: String) = _items.value.any { it.uuid == uuid }

    /** Adds a station at the end of the list, or takes it out. */
    fun toggle(station: RadioStation) {
        save(if (isFavorite(station.uuid)) _items.value.filterNot { it.uuid == station.uuid } else _items.value + station)
    }

    /** Moves a favourite up ([delta] -1) or down (+1) one place. */
    fun move(uuid: String, delta: Int) {
        val list = _items.value.toMutableList()
        val from = list.indexOfFirst { it.uuid == uuid }
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        save(list)
    }

    /** Puts the favourites in the order of [uuids] (after dragging); any not named keep their order at the end. */
    fun arrange(uuids: List<String>) {
        val place = uuids.withIndex().associate { it.value to it.index }
        val next = _items.value.sortedBy { place[it.uuid] ?: Int.MAX_VALUE }
        if (next != _items.value) save(next)
    }

    private companion object {
        const val KEY = "stations"
        const val ORDERED = "ordered"
        const val SEP = "\u001e"
    }
}
