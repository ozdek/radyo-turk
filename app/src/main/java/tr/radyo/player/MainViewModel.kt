package tr.radyo.player

import android.app.Application
import android.content.ComponentName
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tr.radyo.core.Countries
import tr.radyo.core.Dedupe
import tr.radyo.core.NameCount
import tr.radyo.core.RadioStation
import tr.radyo.core.StationOrder
import tr.radyo.core.StationPager
import tr.radyo.player.data.Favorites
import tr.radyo.player.data.HiddenStations
import tr.radyo.player.data.LastPlace
import tr.radyo.player.data.RadioApi
import tr.radyo.player.data.Settings
import tr.radyo.player.data.UpdateState
import tr.radyo.player.data.Updater

data class ListState(
    val stations: List<RadioStation> = emptyList(),
    val loading: Boolean = false,
    val endReached: Boolean = false,
    val error: Boolean = false,
)

/** The list as the listener sees it: without hidden stations and (when on) without a radio's second copy. */
data class Shown(
    val visible: List<RadioStation> = emptyList(),
    /** Copies that were hidden automatically in the current list. */
    val duplicates: List<RadioStation> = emptyList(),
)

data class PlayState(
    val station: RadioStation? = null,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    /** The song the station says it is playing (from the stream's ICY metadata), if any. */
    val song: String? = null,
    /** The cover of that song, when one was found (the station's own logo is not a cover). */
    val cover: String? = null,
)

/** A song a station played while the app listened (newest first in [MainViewModel.songLog]). */
data class SongEntry(val title: String, val station: String, val at: Long)

/** What the lyrics page shows: the song it is for, whether the lookup is running, and the text if one was found. */
data class LyricsUi(val song: String? = null, val loading: Boolean = false, val text: String? = null)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val api = RadioApi()
    val favorites = Favorites(app)
    val history = tr.radyo.player.data.History(app)

    private val last = LastPlace.get(app)

    // ---- Directory ----
    /** Two-letter country code, or empty for every country. Turkey first, as on radio-browser.info/search?countrycode=TR. */
    val country = MutableStateFlow(last.country)
    val query = MutableStateFlow(last.query)
    val tag = MutableStateFlow(last.tag)
    /** How the list is sorted: popular, trending, new, most voted. */
    val order = MutableStateFlow(last.order)
    /** Only stations in this language ("" for any). */
    val language = MutableStateFlow(last.language)
    fun setOrder(o: StationOrder) { order.value = o; reload() }
    fun setLanguage(l: String) { language.value = if (language.value == l) "" else l; reload() }

    /** Genres and languages the directory offers, loaded the first time they are asked for. */
    val tagOptions = MutableStateFlow<List<NameCount>>(emptyList())
    val languageOptions = MutableStateFlow<List<NameCount>>(emptyList())
    fun loadOptions() {
        viewModelScope.launch {
            if (tagOptions.value.isEmpty()) tagOptions.value = api.names(languages = false)
            if (languageOptions.value.isEmpty()) languageOptions.value = api.names(languages = true)
        }
    }

    /** Countries of the directory with their station counts, loaded the first time the countries page opens. */
    val countryCounts = MutableStateFlow<List<NameCount>>(emptyList())
    fun loadCountries() {
        if (countryCounts.value.isNotEmpty()) return
        viewModelScope.launch { countryCounts.value = api.countryCounts() }
    }

    /** The station with every detail the directory has (a saved favourite may predate some of them). */
    suspend fun details(s: RadioStation): RadioStation = api.byUuid(s.uuid) ?: s
    suspend fun vote(s: RadioStation): Boolean = api.vote(s.uuid)
    private val _list = MutableStateFlow(ListState())
    val list: StateFlow<ListState> = _list
    private var loadJob: Job? = null

    val hidden = HiddenStations(app)
    val updater = Updater(app)

    /** The newer version the listener is being asked about (a dialog over everything), or null. */
    val updateAsk = MutableStateFlow<tr.radyo.core.Updates.Release?>(null)
    private var lookJob: Job? = null
    /** The app came to the front: is there a newer version? */
    fun onForeground() {
        if (lookJob?.isActive == true) return
        lookJob = viewModelScope.launch { updater.look()?.let { updateAsk.value = it } }
    }
    fun updateLater() { updateAsk.value?.let { updater.later(it) }; updateAsk.value = null }

    /** What this version brings, shown once after an update (not after a first install). */
    val whatsNew = MutableStateFlow(
        updater.current.takeIf { v ->
            val seen = Settings.seenVersion(app)
            if (seen != v) Settings.setSeenVersion(app, v)
            seen != v && (seen != null || favorites.items.value.isNotEmpty() || history.stations.value.isNotEmpty())
        }?.let { tr.radyo.player.data.WhatsNew.of(it) }?.takeIf { it.isNotEmpty() },
    )
    val shown: StateFlow<Shown> = combine(list, hidden.manual, hidden.forced, hidden.auto) { l, manual, forced, auto ->
        Dedupe.split(l.stations, manual.map { it.uuid }.toSet(), forced, auto).let { Shown(it.visible, it.duplicates) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Shown())

    /** The home page's trending row (Turkey or the world, see [Countries.home]); asked again when the page opens and there is none yet. */
    val trending = MutableStateFlow<List<RadioStation>>(emptyList())
    private var trendingJob: Job? = null
    private var trendingFor: String? = null

    init {
        updater.cleanUp()
        reload()
        connect()
        loadTrending()
    }

    fun loadTrending() {
        val home = Countries.home()
        if (trendingFor == home && (trending.value.isNotEmpty() || trendingJob?.isActive == true)) return
        // The language changed: the other row's radios don't stay under the new heading.
        if (trendingFor != home) { trendingJob?.cancel(); trending.value = emptyList() }
        trendingFor = home
        trendingJob = viewModelScope.launch {
            api.search(home, "", "", StationOrder.Trending).onSuccess { page ->
                trending.value = Dedupe.split(page, hidden.manual.value.map { it.uuid }.toSet(), hidden.forced.value, true).visible.take(12)
            }
        }
    }

    fun setCountry(code: String) { country.value = code; reload() }
    /** A country picked from the countries page shows all of its radios: what was narrowing the last list doesn't carry over. */
    fun openCountry(code: String) { query.value = ""; tag.value = ""; language.value = ""; setCountry(code) }
    // Choosing a genre ends a search (a search ignores genres).
    fun setTag(t: String) { tag.value = if (tag.value == t && query.value.isBlank()) "" else t; query.value = ""; reload() }
    /** Opens the directory on one genre of the home country (or the world), or on one order of it (from the home page). */
    fun browse(genre: String = "", by: StationOrder = StationOrder.Popular) {
        country.value = Countries.home(); query.value = ""; language.value = ""; tag.value = genre; order.value = by
        reload()
    }
    fun clearFilters() = browse()
    fun setQuery(q: String) { query.value = q; reload(debounce = true) }

    /** The list on the page, as far as it has been read. */
    private var pager: StationPager? = null

    private fun reload(debounce: Boolean = false) {
        loadJob?.cancel()
        LastPlace.setList(getApplication(), country.value, tag.value, query.value, language.value, order.value)
        _list.value = ListState(loading = true)
        loadJob = viewModelScope.launch {
            if (debounce) delay(400)
            // A search looks through every genre of the country: a chosen genre only narrows the list when nothing is typed.
            val list = api.open(country.value, query.value, if (query.value.isBlank()) tag.value else "", order.value, language.value)
            pager = list
            fetch(list, emptyList())
        }
    }

    fun loadMore() {
        val s = _list.value
        if (s.loading || s.endReached || s.error || s.stations.isEmpty()) return
        val list = pager ?: return
        _list.value = s.copy(loading = true)
        loadJob = viewModelScope.launch { fetch(list, s.stations) }
    }

    fun retry() = reload()

    private suspend fun fetch(list: StationPager, old: List<RadioStation>) {
        api.next(list)
            .onSuccess { page -> _list.value = ListState(stations = old + page, endReached = list.ended) }
            .onFailure { _list.value = _list.value.copy(loading = false, error = _list.value.stations.isEmpty()) }
    }

    // ---- Updates ----
    /** The "check for updates" button: looks, and when there is a newer version downloads it and opens the installer. */
    fun checkForUpdate() {
        viewModelScope.launch {
            when (val s = updater.check()) {
                is UpdateState.Available -> installUpdate(s)
                is UpdateState.Ready -> updater.install(s.file)
                else -> Unit
            }
        }
    }

    /** "Güncelle" / "Yükle" on the banner: download if it isn't yet, then open Android's installer. */
    fun installUpdate(state: UpdateState = updater.state.value) {
        viewModelScope.launch {
            val ready = when (state) {
                is UpdateState.Available -> updater.download(state.release)
                is UpdateState.Ready -> state
                else -> return@launch
            }
            if (ready is UpdateState.Ready) updater.install(ready.file)
        }
    }

    /** "Yükle" in the update window: downloads [release] if it isn't here yet, opens Android's installer and tells how that went. */
    fun installRelease(release: tr.radyo.core.Updates.Release, onResult: (Updater.InstallResult) -> Unit) {
        viewModelScope.launch {
            val state = updater.state.value
            val ready = if (state is UpdateState.Ready) state else if (state is UpdateState.Downloading) return@launch else updater.download(release)
            if (ready is UpdateState.Ready) onResult(updater.install(ready.file))
        }
    }

    // ---- Playback (the service does the playing; this only drives it) ----
    private var controller: MediaController? = null
    private val _play = MutableStateFlow(PlayState())
    val play: StateFlow<PlayState> = _play

    /** When the sleep timer will pause the radio (epoch millis), or 0 for none. */
    val sleepAt = MutableStateFlow(0L)

    /** Album covers of the playing song (looked up by its title); on by default. */
    val covers = MutableStateFlow(Settings.covers(app))
    /** Open on the favourites when the app starts. */
    val startFavorites = MutableStateFlow(Settings.startFavorites(app))
    fun setStartFavorites(on: Boolean) { startFavorites.value = on; Settings.setStartFavorites(getApplication(), on) }
    /** A fresh start opens on the favourites when that is chosen; coming back to a running app carries on where it was. */
    private val openOnFavorites: Boolean = !LastPlace.shown && startFavorites.value && favorites.items.value.isNotEmpty()
    fun startPage(favoritesPage: Int): Int = if (openOnFavorites) favoritesPage else last.page
    val startDiscover: Int get() = last.discover
    fun keepPage(page: Int, discover: Int = 0) { LastPlace.shown = true; LastPlace.setPage(getApplication(), page, discover) }

    /** True: the full-screen player; false: the split screen with the cover beside the list. */
    val fullPlayer = MutableStateFlow(Settings.fullPlayer(app))
    fun setFullPlayer(on: Boolean) { fullPlayer.value = on; if (!on) playerOpen.value = false; Settings.setFullPlayer(getApplication(), on) }

    /** The full-screen player is showing. Picking a radio opens it (in that mode). */
    val playerOpen = MutableStateFlow(false)
    fun openPlayer() { if (_play.value.station != null) playerOpen.value = true }
    fun closePlayer() { playerOpen.value = false }

    fun next() { controller?.seekToNext() }
    fun previous() { controller?.seekToPrevious() }

    fun setCovers(on: Boolean) { covers.value = on; Settings.setCovers(getApplication(), on) }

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
            startPlayback(c)
        }, androidx.core.content.ContextCompat.getMainExecutor(ctx))
    }

    private fun publish(p: Player) {
        val title = p.mediaMetadata.title?.toString()
        val item = p.currentMediaItem
        val station = item?.let { stationOf(it) }
        val songNow = title?.takeIf { it.isNotBlank() && it != LIVE && !it.trim().equals(station?.name?.trim(), ignoreCase = true) }
        if (station != null && songNow != null) history.addSong(SongEntry(songNow, station.name, System.currentTimeMillis()))
        updateLyrics(songNow)
        _play.value = PlayState(
            playing = p.isPlaying,
            buffering = p.playbackState == Player.STATE_BUFFERING,
            // Some stations send only their own name as the "song": that is no song information.
            song = title?.takeIf { it.isNotBlank() && it != LIVE && !it.trim().equals(station?.name?.trim(), ignoreCase = true) },
            // Nothing loaded: nothing playing. Otherwise the station of the current item, which may have been
            // started elsewhere (the car's screen, or before the app was closed and opened again).
            station = station,
            cover = p.mediaMetadata.artworkUri?.toString()?.takeIf { it != station?.logo },
        )
    }

    private fun stationOf(item: MediaItem): RadioStation? {
        val id = item.mediaId.takeIf { it.isNotBlank() } ?: return null
        _play.value.station?.takeIf { it.uuid == id }?.let { return it }
        (_list.value.stations + favorites.items.value).firstOrNull { it.uuid == id }?.let { return it }
        val m = item.mediaMetadata
        return RadioStation(
            id, (m.station ?: m.artist ?: "").toString(), item.localConfiguration?.uri?.toString().orEmpty(),
            m.artworkUri?.toString(), "", "", "", 0, 0,
        )
    }

    /**
     * Plays [s] and queues the stations around it in the list it was picked from (the shown list, else favourites), so the
     * remote's next/previous (and fast-forward/rewind) keys, the notification and the car move to the next or previous station.
     */
    fun play(s: RadioStation, from: List<RadioStation>? = null, confirmed: Boolean = false) {
        val c = controller ?: return
        if (!confirmed && warnMobile.value && !mobileOk && updater.onMobileData()) { pendingMobile.value = s to from; return }
        history.addStation(s)
        // The list it was picked from (favourites, when picked there) is what next/previous walk through.
        val queue = from?.takeIf { l -> l.any { it.uuid == s.uuid } }
            ?: listOf(shown.value.visible, favorites.items.value).firstOrNull { l -> l.any { it.uuid == s.uuid } } ?: listOf(s)
        _play.value = PlayState(station = s, buffering = true)
        if (fullPlayer.value) playerOpen.value = true
        c.setMediaItems(queue.map { StationItems.play(it) }, queue.indexOfFirst { it.uuid == s.uuid }.coerceAtLeast(0), C.TIME_UNSET)
        c.prepare()
        c.play()
        api.reportPlay(s.uuid)
    }

    // ---- Mobile data ----
    val warnMobile = MutableStateFlow(Settings.warnMobile(app))
    fun setWarnMobile(on: Boolean) { warnMobile.value = on; Settings.setWarnMobile(getApplication(), on) }
    /** A radio waiting for the listener's say-so because the phone is on mobile data. */
    val pendingMobile = MutableStateFlow<Pair<RadioStation, List<RadioStation>?>?>(null)
    private var mobileOk = false
    fun confirmMobile(never: Boolean) {
        val p = pendingMobile.value ?: return
        pendingMobile.value = null
        mobileOk = true
        if (never) setWarnMobile(false)
        play(p.first, p.second, confirmed = true)
    }
    fun cancelMobile() { pendingMobile.value = null }

    // ---- Start-up ----
    val startPlay = MutableStateFlow(Settings.startPlay(app))
    fun setStartPlay(v: Int) { startPlay.value = v; Settings.setStartPlay(getApplication(), v) }
    val headsetResume = MutableStateFlow(Settings.headsetResume(app))
    fun setHeadsetResume(on: Boolean) { headsetResume.value = on; Settings.setHeadsetResume(getApplication(), on) }

    private fun startPlayback(c: Player) {
        if (c.mediaItemCount > 0) return
        val s = when (startPlay.value) { 1 -> history.stations.value.firstOrNull(); 2 -> favorites.items.value.firstOrNull(); else -> null } ?: return
        play(s, if (startPlay.value == 2) favorites.items.value else null)
    }

    // ---- Lyrics ----
    val lyricsOn = MutableStateFlow(Settings.lyrics(app))
    val lyrics = MutableStateFlow(LyricsUi())
    private var lyricsFor: String? = null
    private var lyricsJob: Job? = null
    private val lyricsCache = HashMap<String, String>()
    fun setLyrics(on: Boolean) { lyricsOn.value = on; Settings.setLyrics(getApplication(), on); lyricsFor = null; updateLyrics(_play.value.song) }

    private fun updateLyrics(song: String?) {
        if (song == lyricsFor) return
        lyricsFor = song
        lyricsJob?.cancel()
        if (song == null || !lyricsOn.value || !tr.radyo.core.Lyrics.lookupable(song)) { lyrics.value = LyricsUi(song); return }
        lyricsCache[song]?.let { lyrics.value = LyricsUi(song, false, it); return }
        lyrics.value = LyricsUi(song, loading = true)
        lyricsJob = viewModelScope.launch {
            val text = api.lyricsFor(song)
            if (text != null) lyricsCache[song] = text
            lyrics.value = LyricsUi(song, false, text)
        }
    }

    // ---- Looks ----
    val countriesByCount = MutableStateFlow(Settings.countriesByCount(app))
    fun setCountriesByCount(on: Boolean) { countriesByCount.value = on; Settings.setCountriesByCount(getApplication(), on) }
    val logoLevel = MutableStateFlow(Settings.logoLevel(app))
    fun setLogoLevel(v: Int) { logoLevel.value = v; Settings.setLogoLevel(getApplication(), v) }
    val logoSearch = MutableStateFlow(Settings.logoSearch(app))
    fun setLogoSearch(on: Boolean) { logoSearch.value = on; Settings.setLogoSearch(getApplication(), on) }
    val theme = MutableStateFlow(Settings.theme(app))
    fun setTheme(v: Int) { theme.value = v; Settings.setTheme(getApplication(), v) }
    val coverColors = MutableStateFlow(Settings.coverColors(app))
    fun setCoverColors(on: Boolean) { coverColors.value = on; Settings.setCoverColors(getApplication(), on) }
    val roundLogos = MutableStateFlow(Settings.roundLogos(app))
    fun setRoundLogos(on: Boolean) { roundLogos.value = on; Settings.setRoundLogos(getApplication(), on) }
    val hail = MutableStateFlow(Settings.hail(app))
    fun setHail(v: String) {
        hail.value = v.replace("\n", "").take(HAIL_MAX)
        Settings.setHail(getApplication(), hail.value)
    }

    val homeGenres = MutableStateFlow(Settings.homeGenres(app))
    /** Puts a genre on the home page, or takes it off. */
    fun toggleHomeGenre(tag: String) {
        homeGenres.value = homeGenres.value.let { if (tag in it) it - tag else it + tag }
        Settings.setHomeGenres(getApplication(), homeGenres.value)
    }
    val compact = MutableStateFlow(Settings.compact(app))
    fun setCompact(on: Boolean) { compact.value = on; Settings.setCompact(getApplication(), on) }
    val grid = MutableStateFlow(Settings.grid(app))
    fun setGrid(on: Boolean) { grid.value = on; Settings.setGrid(getApplication(), on) }

    // ---- Own radios and playlists ----
    /** Adds a radio the listener typed in to the favourites; false for a bad link. */
    fun addCustom(name: String, url: String): Boolean {
        val s = tr.radyo.core.Playlists.customStation(name, url) ?: return false
        if (!favorites.isFavorite(s.uuid)) favorites.toggle(s)
        return true
    }

    /** Adds the radios of an M3U/PLS file to the favourites (those already there are skipped); returns how many were new. */
    fun importPlaylist(text: String): Int {
        var added = 0
        for (e in tr.radyo.core.Playlists.parse(text)) {
            val s = tr.radyo.core.Playlists.customStation(e.name, e.url) ?: continue
            if (!favorites.isFavorite(s.uuid) && favorites.items.value.none { tr.radyo.core.Dedupe.urlKey(it.url) == tr.radyo.core.Dedupe.urlKey(s.url) }) {
                favorites.toggle(s); added++
            }
        }
        return added
    }

    fun exportPlaylist(): String = tr.radyo.core.Playlists.writeM3u(favorites.items.value)

    // ---- Backup ----
    /** A file sent from the phone, either a backup or a playlist; returns what came of it, in words. */
    fun importFile(text: String): String {
        importText(text)?.let { return tr.radyo.core.tx("Geri yüklendi: %1\$s favori, %2\$s gizli, %3\$s geçmiş", it.first, it.second, it.third) }
        val p = tr.radyo.core.Playlists
        if (p.parse(text).none { p.customStation(it.name, it.url) != null }) return tr.radyo.core.tx("Dosya okunamadı")
        return tr.radyo.core.tx("%1\$s radyo favorilere eklendi", importPlaylist(text))
    }

    fun exportText(): String = tr.radyo.core.Backup.write(
        tr.radyo.core.Backup.Data(favorites.items.value, hidden.manual.value, history.stations.value),
    )

    /** Adds what a backup file holds to what is here; returns how many favourites, hidden and history entries it had, or null if it isn't a backup. */
    fun importText(text: String): Triple<Int, Int, Int>? {
        val d = tr.radyo.core.Backup.read(text) ?: return null
        d.favorites.filterNot { favorites.isFavorite(it.uuid) }.forEach { favorites.toggle(it) }
        d.hidden.forEach { hidden.hide(it) }
        d.history.reversed().forEach { history.addStation(it, at = 0) }
        return Triple(d.favorites.size, d.hidden.size, d.history.size)
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying || c.playWhenReady) c.pause() else c.play()
    }

    fun stop() {
        controller?.run { stop(); clearMediaItems() }
        _play.value = PlayState()
        playerOpen.value = false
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

}

/** Longest name the home page greets with. */
private const val HAIL_MAX = 24
