package tr.radyo.player.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import tr.radyo.core.Dedupe
import tr.radyo.core.RadioStation
import tr.radyo.core.StationCodec

/**
 * Stations the listener doesn't want to see. Kept on the phone, like the favourites.
 * - [manual]: hidden by hand, shown again from the "Gizlenenler" page.
 * - [forced]: copies of a radio that automatic hiding would drop but the listener chose to show.
 * - [auto]: hide a radio the directory lists twice (on by default).
 */
class HiddenStations(context: Context) {
    private val prefs = context.getSharedPreferences("hidden", Context.MODE_PRIVATE)
    private val _manual = MutableStateFlow(loadManual())
    private val _forced = MutableStateFlow(prefs.getStringSet(FORCED, null)?.toSet().orEmpty())
    private val _auto = MutableStateFlow(prefs.getBoolean(AUTO, true))

    val manual: StateFlow<List<RadioStation>> = _manual
    val forced: StateFlow<Set<String>> = _forced
    val auto: StateFlow<Boolean> = _auto

    private fun loadManual(): List<RadioStation> =
        (prefs.getStringSet(MANUAL, null) ?: emptySet()).mapNotNull { StationCodec.decode(it) }.sortedBy { it.name.lowercase() }

    fun hide(s: RadioStation) {
        if (_manual.value.any { it.uuid == s.uuid }) return
        _manual.value = (_manual.value + s).sortedBy { it.name.lowercase() }
        prefs.edit().putStringSet(MANUAL, _manual.value.map { StationCodec.encode(it) }.toSet()).apply()
    }

    fun unhide(uuid: String) {
        _manual.value = _manual.value.filterNot { it.uuid == uuid }
        prefs.edit().putStringSet(MANUAL, _manual.value.map { StationCodec.encode(it) }.toSet()).apply()
    }

    /** Brings back one copy that automatic hiding dropped. */
    fun forceShow(uuid: String) {
        _forced.value = _forced.value + uuid
        prefs.edit().putStringSet(FORCED, _forced.value).apply()
    }

    fun setAuto(on: Boolean) {
        _auto.value = on
        prefs.edit().putBoolean(AUTO, on).apply()
    }

    /** What to show of [stations]: without the hidden ones and, when [auto] is on, without the copies. */
    fun visible(stations: List<RadioStation>): List<RadioStation> =
        Dedupe.split(stations, _manual.value.map { it.uuid }.toSet(), _forced.value, _auto.value).visible

    private companion object {
        const val MANUAL = "manual"
        const val FORCED = "forced"
        const val AUTO = "auto"
    }
}
