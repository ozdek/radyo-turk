package tr.radyo.player

import tr.radyo.core.tx
import android.app.PendingIntent
import android.content.Intent
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.Tracks
import androidx.media3.extractor.metadata.icy.IcyHeaders
import androidx.media3.extractor.metadata.icy.IcyInfo
import tr.radyo.player.data.StreamDiag
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import androidx.core.net.toUri
import tr.radyo.core.CoverArt
import tr.radyo.player.data.Settings
import tr.radyo.core.RadioStation
import tr.radyo.core.StationCodec
import tr.radyo.player.data.Favorites
import tr.radyo.player.data.HiddenStations
import tr.radyo.player.data.RadioApi
import tr.radyo.core.CarIds
import tr.radyo.core.Countries
import tr.radyo.player.ui.TAGS
import java.util.concurrent.ConcurrentHashMap
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Plays the radio in a foreground media service: it keeps going with the screen off or the app closed, with
 * play/pause in the notification, on the lock screen and on headset buttons. It also owns the sleep timer and
 * reconnects by itself when a stream drops.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaLibraryService() {

    private var session: MediaLibrarySession? = null
    private val api = RadioApi()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Stations that were listed in the car or the app, so picking one needs no second request. */
    private val known = ConcurrentHashMap<String, RadioStation>()
    private val handler = Handler(Looper.getMainLooper())
    private var retries = 0
    private var audioManager: android.media.AudioManager? = null
    private var shownId = ""
    private val sleepNow = Runnable { session?.player?.pause() }

    override fun onCreate() {
        super.onCreate()
        val http = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
        coverHttp = http
        val dataSource = DefaultDataSource.Factory(this, OkHttpDataSource.Factory(http).setUserAgent("DayiRadyo/0.1"))
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                audioSession = audioSessionId
                attachEqualizer(audioSessionId)
                sendBroadcast(
                    Intent(android.media.audiofx.AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
                        .putExtra(android.media.audiofx.AudioEffect.EXTRA_AUDIO_SESSION, audioSessionId)
                        .putExtra(android.media.audiofx.AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                        .putExtra(android.media.audiofx.AudioEffect.EXTRA_CONTENT_TYPE, android.media.audiofx.AudioEffect.CONTENT_TYPE_MUSIC),
                )
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    retries = 0
                    if (equalizer == null) attachEqualizer(player.audioSessionId)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                var h = tx("ICY başlığı yok")
                for (g in tracks.groups) for (i in 0 until g.length) {
                    val md = g.getTrackFormat(i).metadata ?: continue
                    for (k in 0 until md.length()) (md[k] as? IcyHeaders)?.let { h = "metaint=${it.metadataInterval}, ad=${it.name}" }
                }
                StreamDiag.header.value = h
            }

            override fun onMetadata(metadata: Metadata) {
                for (k in 0 until metadata.length()) (metadata[k] as? IcyInfo)?.let { info ->
                    StreamDiag.icy.value = "${info.title}"
                    showSong(player, info.title)
                }
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                StreamDiag.title.value = "${mediaMetadata.title}"
            }

            // Whichever way a station starts (picked, or next/previous), it is the one to resume later.
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (mediaItem == null) return
                retries = 0
                if (mediaItem.mediaId != shownId) { shownId = mediaItem.mediaId; StreamDiag.header.value = "—"; StreamDiag.icy.value = "—" }
                saveLast(mediaItem)
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) api.reportPlay(mediaItem.mediaId)
            }

            // A radio stream that drops is tried again a few times, a little later each time.
            override fun onPlayerError(error: PlaybackException) {
                if (retries >= MAX_RETRIES) return
                retries++
                handler.postDelayed({
                    player.prepare()
                    player.play()
                }, 2000L * retries)
            }
        })
        // A wired or Bluetooth headset connected: carry on with the radio (when the listener asked for that).
        audioManager = getSystemService(android.media.AudioManager::class.java)
        audioManager?.registerAudioDeviceCallback(object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out android.media.AudioDeviceInfo>) {
                if (!Settings.headsetResume(this@PlaybackService)) return
                val headset = addedDevices.any {
                    it.isSink && it.type in listOf(
                        android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET, android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                        android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, android.media.AudioDeviceInfo.TYPE_USB_HEADSET,
                    )
                }
                if (headset && player.mediaItemCount > 0 && !player.isPlaying) { player.prepare(); player.play() }
            }
        }, handler)
        // Tapping the notification (or the lock-screen player) brings the running app back, not a second copy.
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaLibrarySession.Builder(this, StationPlayer(player), Callback()).setSessionActivity(openApp).build().also { s ->
            // Next to play/pause in the notification, on the lock screen and in the car: a Stop button.
            s.setMediaButtonPreferences(
                ImmutableList.of(
                    CommandButton.Builder(CommandButton.ICON_STOP)
                        .setDisplayName(tx("Durdur"))
                        .setSessionCommand(SessionCommand(ACTION_STOP, Bundle.EMPTY))
                        .build(),
                ),
            )
        }
    }

    /** The equalizer sits on the player's audio session; the listener's saved setting is applied to it. */
    private fun attachEqualizer(sessionId: Int) {
        if (sessionId == 0) return
        runCatching {
            equalizer?.release()
            equalizer = android.media.audiofx.Equalizer(0, sessionId).also { eq ->
                val saved = Settings.eqLevels(this)
                val bands = eq.numberOfBands.toInt()
                if (saved.size == bands) for (b in 0 until bands) eq.setBandLevel(b.toShort(), saved[b].toShort())
                eq.enabled = Settings.eqOn(this)
            }
        }.onFailure { equalizer = null }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_ALARM) {
            intent.getStringExtra(KEY_STATION)?.let { StationCodec.decode(it) }?.let { s ->
                session?.player?.run { setMediaItem(StationItems.play(s)); prepare(); play() }
                api.reportPlay(s.uuid)
                setSleep(intent.getIntExtra(KEY_MINUTES, 0))
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    // The app swiped away from the recent apps means "close it": the radio stops and the notification goes
    // (minimising the app, or turning the screen off, still plays on).
    override fun onTaskRemoved(rootIntent: Intent?) {
        stopPlayback()
        pauseAllPlayersAndStopSelf()
    }

    override fun onDestroy() {
        runCatching { equalizer?.release() }
        equalizer = null
        handler.removeCallbacksAndMessages(null)
        scope.cancel()
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    /**
     * The song the stream names becomes the item's title. The player gives the item's own title (the one set when it was
     * built) priority over what the stream sends, so the stream's title has to be written into the item. Same link, so the
     * player updates the item without reloading it.
     */
    private lateinit var coverHttp: OkHttpClient
    /** Song → cover link ("" when none was found), so a song heard again needs no new request. */
    private val covers = ConcurrentHashMap<String, String>()

    private fun showSong(player: Player, song: String?) {
        val title = song?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val item = player.currentMediaItem ?: return
        if (item.mediaMetadata.title?.toString() == title) return
        val wanted = Settings.covers(this) && CoverArt.lookupable(title)
        setItem(player, item, title, if (wanted) covers[title]?.takeIf { it.isNotEmpty() } else null)
        if (wanted && covers[title] == null) scope.launch {
            val art = withContext(Dispatchers.IO) { findCover(title) }
            covers[title] = art.orEmpty()
            // Still this song on the air? Then its cover goes in.
            val now = player.currentMediaItem
            if (art != null && now != null && now.mediaMetadata.title?.toString() == title && Settings.covers(this@PlaybackService)) setItem(player, now, title, art)
        }
    }

    /**
     * The title of the song the stream names goes into the item: the player gives the item's own title priority over what
     * the stream sends, so it has to be written into the item. [art] (or else the station's logo) is the artwork. The link
     * stays the same, so the player updates the item without reloading it.
     */
    private fun setItem(player: Player, item: MediaItem, title: String, art: String?) {
        val m = item.mediaMetadata
        val logo = m.extras?.getString(LOGO)
        val artwork = (art ?: logo)?.toUri()
        player.replaceMediaItem(
            player.currentMediaItemIndex,
            item.buildUpon().setMediaMetadata(m.buildUpon().setTitle(title).setArtworkUri(artwork).build()).build(),
        )
    }

    /** Asks iTunes for the song's cover: only the "Artist - Song" text goes out. Null when nothing fits or it can't be reached. */
    private fun findCover(song: String): String? = runCatching {
        val req = Request.Builder().url(CoverArt.searchUrl(song)).header("User-Agent", "DayiRadyo/0.1").build()
        coverHttp.newCall(req).execute().use { r ->
            if (!r.isSuccessful) null else CoverArt.pick(song, CoverArt.parse(r.body.string()))
        }
    }.getOrNull()

    private val lastPrefs get() = getSharedPreferences("playback", Context.MODE_PRIVATE)

    /** The station being played, kept so the car can resume it after a restart. */
    private fun saveLast(item: MediaItem) {
        val uri = item.localConfiguration?.uri?.toString() ?: return
        val m = item.mediaMetadata
        val s = RadioStation(
            item.mediaId, (m.station ?: m.artist ?: "").toString(), uri, (m.extras?.getString(LOGO) ?: m.artworkUri?.toString()), "", "", "", 0, 0,
            hls = item.localConfiguration?.mimeType == MimeTypes.APPLICATION_M3U8,
        )
        if (s.uuid.isNotBlank() && s.name.isNotBlank()) lastPrefs.edit().putString(LAST, StationCodec.encode(s)).apply()
    }

    private fun loadLast(): RadioStation? = lastPrefs.getString(LAST, null)?.let { StationCodec.decode(it) }

    /** The stations of the list last opened in the car, so picking one there also queues its neighbours for next/previous. */
    @Volatile private var browsed: List<RadioStation> = emptyList()

    private fun remember(s: RadioStation): MediaItem { known[s.uuid] = s; return StationItems.browse(s) }

    private suspend fun topStations(tag: String, country: String = Countries.DEFAULT): List<MediaItem> =
        HiddenStations(this).visible(api.search(country, "", tag).getOrThrow()).also { browsed = it }.map { remember(it) }

    private fun countryFolder(code: String) = StationItems.folder(CarIds.country(code), Countries.name(code))

    /** The folders and stations inside [parentId], or null when there is no such folder. */
    private suspend fun children(parentId: String): List<MediaItem>? = when (val id = CarIds.parse(parentId)) {
        CarIds.Id.Root -> listOf(StationItems.FAVORITES, StationItems.TOP, StationItems.TAGS, StationItems.COUNTRIES)
            .map { StationItems.folder(it, StationItems.folders.getValue(it)) }
        CarIds.Id.Favorites -> Favorites(this).items.value.also { browsed = it }.map { remember(it) }
        CarIds.Id.Top -> topStations("")
        CarIds.Id.Tags -> TAGS.map { StationItems.folder(CarIds.tag(it), it) }
        is CarIds.Id.Tag -> topStations(id.tag)
        // The quick countries first (the car's list is awkward to scroll), then a folder with every country.
        CarIds.Id.Countries -> Countries.QUICK.map { countryFolder(it) } +
            StationItems.folder(StationItems.ALL_COUNTRIES, StationItems.folders.getValue(StationItems.ALL_COUNTRIES))
        CarIds.Id.AllCountries -> Countries.list().map { countryFolder(it.code) }
        is CarIds.Id.Country -> listOf(StationItems.folder(CarIds.countryTags(id.code), tx("Türler"))) + topStations("", id.code)
        is CarIds.Id.CountryTags -> TAGS.map { StationItems.folder(CarIds.countryTag(id.code, it), it) }
        is CarIds.Id.CountryTag -> topStations(id.tag, id.code)
        CarIds.Id.Other -> null
    }

    /** Title of a folder, for "get item" on one; null for ids that are not folders. */
    private fun folderTitle(mediaId: String): String? = StationItems.folders[mediaId] ?: when (val id = CarIds.parse(mediaId)) {
        is CarIds.Id.Tag -> id.tag
        is CarIds.Id.Country -> Countries.name(id.code)
        is CarIds.Id.CountryTags -> tx("Türler")
        is CarIds.Id.CountryTag -> id.tag
        else -> null
    }

    private suspend fun station(uuid: String): RadioStation? =
        known[uuid] ?: Favorites(this).items.value.firstOrNull { it.uuid == uuid } ?: api.byUuid(uuid)?.also { known[uuid] = it }

    /** "Dayı Radyo'da X çal": the most listened station called like that, in Turkey first, then anywhere. */
    private suspend fun firstMatch(query: String): RadioStation? =
        (api.search(Countries.DEFAULT, query, "").getOrNull()?.firstOrNull()
            ?: api.search("", query, "").getOrNull()?.firstOrNull())?.also { known[it.uuid] = it }

    /** Stop: the sound ends, the station is forgotten and the notification goes away. */
    private fun stopPlayback() {
        setSleep(0)
        session?.player?.run {
            stop()
            clearMediaItems()
        }
    }

    private fun setSleep(minutes: Int) {
        handler.removeCallbacks(sleepNow)
        if (minutes > 0) handler.postDelayed(sleepNow, minutes * 60_000L)
    }

    private inner class Callback : MediaLibrarySession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            // Library commands too: without "get library root" Android Auto gets no root and says the app isn't working.
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                .add(SessionCommand(ACTION_SLEEP, Bundle.EMPTY))
                .add(SessionCommand(ACTION_STOP, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.accept(commands, MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS)
        }

        // ---- What Android Auto (and other media browsers) show: Favourites, the most listened, genres ----

        override fun onGetLibraryRoot(
            session: MediaLibrarySession, browser: MediaSession.ControllerInfo, params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> =
            Futures.immediateFuture(LibraryResult.ofItem(StationItems.folder(StationItems.ROOT, StationItems.folders.getValue(StationItems.ROOT)), params))

        override fun onGetChildren(
            session: MediaLibrarySession, browser: MediaSession.ControllerInfo, parentId: String, page: Int, pageSize: Int, params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val result = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            scope.launch {
                val items: List<MediaItem>? = try {
                    children(parentId)?.let { all ->
                        // The car may ask for a page at a time (0-based); a list that fits one page comes whole.
                        if (pageSize in 1 until Int.MAX_VALUE) all.drop(page * pageSize).take(pageSize) else all
                    }
                } catch (e: Exception) {
                    result.set(LibraryResult.ofError(SessionError.ERROR_IO))
                    return@launch
                }
                result.set(
                    if (items == null) LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
                    else LibraryResult.ofItemList(ImmutableList.copyOf(items), params),
                )
            }
            return result
        }

        override fun onGetItem(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, mediaId: String): ListenableFuture<LibraryResult<MediaItem>> {
            folderTitle(mediaId)?.let { return Futures.immediateFuture(LibraryResult.ofItem(StationItems.folder(mediaId, it), null)) }
            val result = SettableFuture.create<LibraryResult<MediaItem>>()
            scope.launch {
                val s = station(mediaId)
                result.set(if (s == null) LibraryResult.ofError(SessionError.ERROR_BAD_VALUE) else LibraryResult.ofItem(StationItems.browse(s), null))
            }
            return result
        }

        // The app hands over a full item (with its link) and it passes through; the car, or a voice command, hands over
        // only an id or a search phrase, which are turned into a station here.
        override fun onAddMediaItems(
            mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            val result = SettableFuture.create<MutableList<MediaItem>>()
            scope.launch {
                try {
                    val out = mutableListOf<MediaItem>()
                    for (item in mediaItems) {
                        if (item.localConfiguration != null) { out += item; continue }
                        val query = item.requestMetadata.searchQuery
                        val s = if (!query.isNullOrBlank()) firstMatch(query) else station(item.mediaId)
                        if (s != null) { api.reportPlay(s.uuid); out += StationItems.play(s) }
                    }
                    result.set(out)
                } catch (e: Exception) {
                    result.setException(e)
                }
            }
            return result
        }

        // Picking one station in a car list queues the whole list, starting at it.
        override fun onSetMediaItems(
            mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val picked = mediaItems.singleOrNull()
            val list = browsed
            val at = if (picked != null && picked.localConfiguration == null && picked.requestMetadata.searchQuery.isNullOrBlank()) list.indexOfFirst { it.uuid == picked.mediaId } else -1
            if (at < 0) return super.onSetMediaItems(mediaSession, controller, mediaItems, startIndex, startPositionMs)
            api.reportPlay(list[at].uuid)
            return Futures.immediateFuture(MediaSession.MediaItemsWithStartPosition(list.map { StationItems.play(it) }, at, C.TIME_UNSET))
        }

        // Android Auto (and the system's media controls) ask to "resume" with nothing loaded: play the last station.
        override fun onPlaybackResumption(
            mediaSession: MediaSession, controller: MediaSession.ControllerInfo, isForPlayback: Boolean,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val last = loadLast() ?: return Futures.immediateFailedFuture(UnsupportedOperationException("nothing played yet"))
            return Futures.immediateFuture(MediaSession.MediaItemsWithStartPosition(listOf(StationItems.play(last)), 0, C.TIME_UNSET))
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_SLEEP) {
                setSleep(args.getInt(KEY_MINUTES, 0))
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            if (customCommand.customAction == ACTION_STOP) {
                stopPlayback()
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    companion object {
        const val ACTION_SLEEP = "tr.radyo.player.SLEEP"
        const val ACTION_STOP = "tr.radyo.player.STOP"
        const val ACTION_ALARM = "tr.radyo.player.ALARM_START"
        const val KEY_STATION = "station"
        /** The player's audio session, for the system equalizer (0 until known). */
        @Volatile var audioSession = 0
        /** The equalizer on that session, once a radio has started. */
        @Volatile var equalizer: android.media.audiofx.Equalizer? = null
        private const val LAST = "last"
        const val KEY_MINUTES = "minutes"
        private const val MAX_RETRIES = 5
    }
}

/**
 * A radio has nothing to wind forward or back, so every "next"/"fast-forward" and "previous"/"rewind" (remote keys, the
 * notification, the car) means the next or previous station in the queue, wrapping round at the ends.
 */
@OptIn(UnstableApi::class)
private class StationPlayer(player: Player) : ForwardingPlayer(player) {
    private val moves = intArrayOf(
        Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
        Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM, Player.COMMAND_SEEK_FORWARD, Player.COMMAND_SEEK_BACK,
    )

    override fun getAvailableCommands(): Player.Commands =
        super.getAvailableCommands().buildUpon().apply { if (mediaItemCount > 1) addAll(*moves) else removeAll(*moves) }.build()

    override fun isCommandAvailable(command: Int) = availableCommands.contains(command)

    private fun step(by: Int) {
        val n = mediaItemCount
        if (n < 2) return
        seekTo((currentMediaItemIndex + by + n) % n, C.TIME_UNSET)
        play()
    }

    override fun seekToNext() = step(1)
    override fun seekToNextMediaItem() = step(1)
    override fun seekForward() = step(1)
    override fun seekToPrevious() = step(-1)
    override fun seekToPreviousMediaItem() = step(-1)
    override fun seekBack() = step(-1)
}
