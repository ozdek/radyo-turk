package tr.radyo.player

import android.app.Application
import android.content.ComponentName
import android.os.Bundle
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import tr.radyo.core.Countries
import tr.radyo.core.RadioBrowser
import tr.radyo.core.RadioStation
import tr.radyo.player.data.Favorites
import tr.radyo.player.data.RadioApi

data class ListState(
    val stations: List<RadioStation> = emptyList(),
    val loading: Boolean = false,
    val endReached: Boolean = false,
    val error: Boolean = false,
)

data class PlayState(
    val station: RadioStation? = null,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    /** The song the station says it is playing (from the stream's ICY metadata), if any. */
    val song: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val api = RadioApi()
    val favorites = Favorites(app)

    // ---- Directory ----
    /** Two-letter country code, or empty for every country. Turkey first, as on radio-browser.info/search?countrycode=TR. */
    val country = MutableStateFlow(Countries.DEFAULT)
    val query = MutableStateFlow("")
    val tag = MutableStateFlow("")
    private val _list = MutableStateFlow(ListState())
    val list: StateFlow<ListState> = _list
    private var loadJob: Job? = null

    init {
        reload()
        connect()
    }

    fun setCountry(code: String) { country.value = code; reload() }
    fun setTag(t: String) { tag.value = if (tag.value == t) "" else t; reload() }
    fun setQuery(q: String) { query.value = q; reload(debounce = true) }

    private fun reload(debounce: Boolean = false) {
        loadJob?.cancel()
        _list.value = ListState(loading = true)
        loadJob = viewModelScope.launch {
            if (debounce) delay(400)
            fetch(0)
        }
    }

    fun loadMore() {
        val s = _list.value
        if (s.loading || s.endReached || s.error || s.stations.isEmpty()) return
        _list.value = s.copy(loading = true)
        loadJob = viewModelScope.launch { fetch(s.stations.size) }
    }

    fun retry() = reload()

    private suspend fun fetch(offset: Int) {
        api.search(country.value, query.value, tag.value, offset)
            .onSuccess { page ->
                val old = if (offset == 0) emptyList() else _list.value.stations
                _list.value = ListState(
                    stations = (old + page).distinctBy { it.uuid },
                    endReached = page.size < RadioBrowser.PAGE,
                )
            }
            .onFailure { _list.value = _list.value.copy(loading = false, error = _list.value.stations.isEmpty()) }
    }

    // ---- Playback (the service does the playing; this only drives it) ----
    private var controller: MediaController? = null
    private val _play = MutableStateFlow(PlayState())
    val play: StateFlow<PlayState> = _play

    /** When the sleep timer will pause the radio (epoch millis), or 0 for none. */
    val sleepAt = MutableStateFlow(0L)

    private fun connect() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            val c = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = c
            c.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) = publish(player)
            })
            publish(c)
        }, androidx.core.content.ContextCompat.getMainExecutor(ctx))
    }

    private fun publish(p: Player) {
        val meta = p.mediaMetadata
        val title = meta.title?.toString()
        _play.value = _play.value.copy(
            playing = p.isPlaying,
            buffering = p.playbackState == Player.STATE_BUFFERING,
            song = title?.takeIf { it.isNotBlank() && it != LIVE },
            // The service may already be playing a station from before (the app was closed and opened again).
            station = _play.value.station ?: p.currentMediaItem?.mediaId?.let { id ->
                (_list.value.stations + favorites.items.value).firstOrNull { it.uuid == id }
            },
        )
    }

    fun play(s: RadioStation) {
        val c = controller ?: return
        val item = MediaItem.Builder()
            .setMediaId(s.uuid)
            .setUri(s.url)
            .apply { if (s.hls) setMimeType(MimeTypes.APPLICATION_M3U8) }
            .setMediaMetadata(
                // Title is replaced by the song once the station sends it; the artist line keeps the station's name.
                MediaMetadata.Builder().setTitle(LIVE).setArtist(s.name).setStation(s.name)
                    .setArtworkUri(s.logo?.toUri()).setIsPlayable(true).build(),
            )
            .build()
        _play.value = PlayState(station = s, buffering = true)
        c.setMediaItem(item)
        c.prepare()
        c.play()
        api.reportPlay(s.uuid)
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying || c.playWhenReady) c.pause() else c.play()
    }

    fun stop() {
        controller?.run { stop(); clearMediaItems() }
        _play.value = PlayState()
        setSleep(0)
    }

    fun setSleep(minutes: Int) {
        sleepAt.value = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
        controller?.sendCustomCommand(
            SessionCommand(PlaybackService.ACTION_SLEEP, Bundle.EMPTY),
            Bundle().apply { putInt(PlaybackService.KEY_MINUTES, minutes) },
        )
    }

    override fun onCleared() {
        controller?.release()
        controller = null
    }

    private companion object { const val LIVE = "Canlı yayın" }
}
