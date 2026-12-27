package tr.radyo.player.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import tr.radyo.core.RadioStation
import tr.radyo.core.StationCodec
import tr.radyo.player.SongEntry

/** The stations played and the songs heard, newest first, kept on the phone only. */
class History(context: Context) {
    private val prefs = context.getSharedPreferences("history", Context.MODE_PRIVATE)
    private val _stations = MutableStateFlow(loadStations())
    private val _songs = MutableStateFlow(loadSongs())
    private val _playedAt = MutableStateFlow(loadTimes())
    val stations: StateFlow<List<RadioStation>> = _stations
    /** When each of [stations] was last played (by its id); none for those from before times were kept. */
    val playedAt: StateFlow<Map<String, Long>> = _playedAt
    val songs: StateFlow<List<SongEntry>> = _songs

    private fun loadStations() = (prefs.getString(STATIONS, null) ?: "").split(SEP).filter { it.isNotBlank() }.mapNotNull { StationCodec.decode(it) }

    private fun loadSongs() = (prefs.getString(SONGS, null) ?: "").split(SEP).mapNotNull { line ->
        val p = line.split('\t')
        if (p.size < 3) null else p[0].toLongOrNull()?.let { SongEntry(p[1], p[2], it) }
    }

    private fun loadTimes(): Map<String, Long> = (prefs.getString(TIMES, null) ?: "").split(SEP).mapNotNull { line ->
        line.substringAfterLast('\t', "").toLongOrNull()?.let { line.substringBeforeLast('\t') to it }
    }.toMap()

    /** [at]: when it was played; 0 when that isn't known (from a backup). */
    fun addStation(s: RadioStation, at: Long = System.currentTimeMillis()) {
        _stations.value = (listOf(s) + _stations.value.filterNot { it.uuid == s.uuid }).take(MAX_STATIONS)
        val kept = _stations.value.mapTo(HashSet()) { it.uuid }
        _playedAt.value = (if (at > 0) _playedAt.value + (s.uuid to at) else _playedAt.value - s.uuid).filterKeys { it in kept }
        prefs.edit().putString(STATIONS, _stations.value.joinToString(SEP) { StationCodec.encode(it) })
            .putString(TIMES, _playedAt.value.entries.joinToString(SEP) { "${it.key}\t${it.value}" }).apply()
    }

    fun addSong(e: SongEntry) {
        val last = _songs.value.firstOrNull()
        if (last != null && last.title == e.title && last.station == e.station) return
        _songs.value = (listOf(e) + _songs.value).take(MAX_SONGS)
        prefs.edit().putString(SONGS, _songs.value.joinToString(SEP) { "${it.at}\t${clean(it.title)}\t${clean(it.station)}" }).apply()
    }

    fun clear() {
        _stations.value = emptyList(); _songs.value = emptyList(); _playedAt.value = emptyMap()
        prefs.edit().clear().apply()
    }

    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ').replace('\u001e', ' ')

    private companion object {
        const val STATIONS = "stations"
        const val SONGS = "songs"
        const val TIMES = "times"
        const val SEP = "\u001e"
        const val MAX_STATIONS = 50
        const val MAX_SONGS = 200
    }
}
