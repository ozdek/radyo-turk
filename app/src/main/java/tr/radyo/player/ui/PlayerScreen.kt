package tr.radyo.player.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.focusable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import tr.radyo.player.LyricsUi
import tr.radyo.player.MainViewModel
import tr.radyo.player.SongEntry

/** Minutes left on the sleep timer (0 when off), counting down once a second. */
@Composable
internal fun rememberSleepLeft(vm: MainViewModel): Int {
    val sleepAt by vm.sleepAt.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sleepAt) { while (sleepAt > System.currentTimeMillis()) { now = System.currentTimeMillis(); delay(1000) } }
    return if (sleepAt > now) ((sleepAt - now) / 60_000 + 1).toInt() else 0
}

/** Lets the activity rescue a remote whose focus fell out of the full-screen player (see MainActivity.dispatchKeyEvent). */
object PlayerFocus {
    @Volatile var open = false
    @Volatile var has = false
    @Volatile var rescue: (() -> Unit)? = null
}

/** A clickable area that shows an orange outline while the remote's focus is on it (touch works as usual). */
@Composable
internal fun FocusClick(onClick: () -> Unit, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(12.dp), focusRequester: FocusRequester? = null, content: @Composable () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .clip(shape)
            .onFocusChanged { focused = it.isFocused }
            .border(if (focused) BorderStroke(3.dp, Red) else BorderStroke(0.dp, Color.Transparent), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun RoundButton(onClick: () -> Unit, size: Dp = 56.dp, focusRequester: FocusRequester? = null, content: @Composable () -> Unit) =
    FocusClick(onClick, Modifier.size(size), CircleShape, focusRequester, content)

/** The full-screen player: big cover, song, station and buttons (phone upright, tablet, TV and on its side). */
@Composable
internal fun PlayerScreen(vm: MainViewModel) {
    val play by vm.play.collectAsStateWithLifecycle()
    val station = play.station ?: return
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val isFav = favs.any { it.uuid == station.uuid }
    val left = rememberSleepLeft(vm)
    val art = play.cover ?: rememberLogoUrl(station)
    var sleepMenu by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    androidx.compose.runtime.DisposableEffect(Unit) {
        PlayerFocus.open = true
        PlayerFocus.has = true
        PlayerFocus.rescue = { runCatching { focus.requestFocus() } }
        onDispose { PlayerFocus.open = false; PlayerFocus.rescue = null }
    }

    val tv = isTvDevice(LocalContext.current)
    var eqOpen by remember { mutableStateOf(false) }
    if (eqOpen) EqualizerDialog { eqOpen = false }
    var dragY by remember { mutableFloatStateOf(0f) }
    val songs by vm.history.songs.collectAsStateWithLifecycle()
    val lyrics by vm.lyrics.collectAsStateWithLifecycle()
    val lyricsOn by vm.lyricsOn.collectAsStateWithLifecycle()
    Surface(
        Modifier.fillMaxSize().offset { IntOffset(0, dragY.roundToInt()) }.pointerInput(Unit) {
            // Pull the sheet down to close it (touch only; the lists inside take their own drags first).
            detectVerticalDragGestures(
                onDragEnd = { if (dragY > size.height / 5f) vm.closePlayer(); dragY = 0f },
                onDragCancel = { dragY = 0f },
            ) { _, d -> dragY = (dragY + d).coerceAtLeast(0f) }
        },
        color = MaterialTheme.colorScheme.background,
    ) {
        // A focus group the remote cannot leave: a key with no neighbour in its direction is cancelled here instead of
        // falling through to the old view system, which dropped the focus into the void.
        BoxWithConstraints(Modifier.fillMaxSize().onFocusChanged { PlayerFocus.has = it.hasFocus }.focusProperties { onExit = { FocusRequester.Cancel } }.focusGroup()) {
            if (art != null) AsyncImage(art, null, Modifier.fillMaxSize().blur(64.dp).alpha(0.75f), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color(0xAA000000)))
            val landscape = maxWidth > maxHeight

            val coverImage: @Composable (Modifier) -> Unit = { m ->
                BoxWithConstraints(m, contentAlignment = Alignment.Center) {
                    val side = min(maxWidth, maxHeight)
                    Box(Modifier.size(side).clip(RoundedCornerShape(20.dp)).background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Radio, null, tint = Color(0xFF999999), modifier = Modifier.size(side / 3))
                        if (art != null) AsyncImage(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                }
            }
            // On touch screens the cover area is three pages: cover, station details, songs heard.
            val cover: @Composable (Modifier) -> Unit = { m ->
                if (tv) {
                    // The remote cannot swipe: three buttons pick the page instead.
                    var page by remember { mutableStateOf(0) }
                    val tabFocus = remember { List(4) { FocusRequester() } }
                    val toTabs = { runCatching { tabFocus[page].requestFocus() }; Unit }
                    val toControls = { runCatching { focus.requestFocus() }; Unit }
                    Column(m) {
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Kapak", "Bilgi", "Şarkılar", "Sözler").forEachIndexed { i, label ->
                                FocusClick(
                                    { page = i },
                                    Modifier.onKeyEvent { e ->
                                        // First tab: nothing on the left. Last tab: right goes to the controls.
                                        if (e.type != KeyEventType.KeyDown) false
                                        else when {
                                            e.key == Key.DirectionLeft && i == 0 -> true
                                            e.key == Key.DirectionRight && i == 3 -> { toControls(); true }
                                            else -> false
                                        }
                                    }.background(if (page == i) Red else Color(0x33FFFFFF), RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
                                    focusRequester = tabFocus[i],
                                ) {
                                    Text(label, fontSize = 16.sp)
                                }
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when (page) { 0 -> coverImage(Modifier.fillMaxSize()); 1 -> StationInfoPage(station, true, toTabs, toControls); 2 -> SongsPage(songs, true, toTabs, toControls); else -> LyricsPage(lyrics, lyricsOn, true, toTabs, toControls) }
                        }
                    }
                } else {
                    val pager = rememberPagerState { 4 }
                    Column(m) {
                        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
                            when (page) {
                                0 -> coverImage(Modifier.fillMaxSize())
                                1 -> StationInfoPage(station, false)
                                2 -> SongsPage(songs, false)
                                else -> LyricsPage(lyrics, lyricsOn, false)
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
                            repeat(4) { i ->
                                Box(Modifier.padding(horizontal = 4.dp).size(8.dp).clip(CircleShape).background(if (pager.currentPage == i) Red else Color(0x66FFFFFF)))
                            }
                        }
                    }
                }
            }
            val info: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    Text(play.song ?: station.name, fontSize = 26.sp, maxLines = 1, modifier = Modifier.fillMaxWidth().basicMarquee())
                    Spacer(Modifier.height(4.dp))
                    Text(statusLine(play, left), fontSize = 16.sp, color = Color(0xFFCCCCCC), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        RoundButton({ vm.favorites.toggle(station) }, 48.dp) {
                            Icon(if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (isFav) "Favoriden çıkar" else "Favorilere ekle", tint = if (isFav) Red else Color.White)
                        }
                        Box {
                            RoundButton({ sleepMenu = true }, 48.dp) {
                                Icon(Icons.Filled.Bedtime, "Uyku zamanlayıcısı", tint = if (left > 0) Red else Color.White)
                            }
                            DropdownMenu(sleepMenu, { sleepMenu = false }) {
                                SLEEP_MINUTES.forEach { m -> DropdownMenuItem({ Text("$m dakika") }, { vm.setSleep(m); sleepMenu = false }) }
                                if (left > 0) DropdownMenuItem({ Text("Kapat") }, { vm.setSleep(0); sleepMenu = false })
                            }
                        }
                        RoundButton({ eqOpen = true }, 48.dp) { Icon(Icons.Filled.Equalizer, "Ekolayzır") }
                        RoundButton({ vm.stop() }, 48.dp) { Icon(Icons.Filled.Stop, "Durdur") }
                    }
                    Spacer(Modifier.height(20.dp))
                    // A radio has no timeline: a "live" line instead of the progress bar.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(Red))
                        Spacer(Modifier.width(8.dp))
                        Text("CANLI", fontSize = 13.sp, color = Color(0xFFCCCCCC))
                        Spacer(Modifier.width(12.dp))
                        Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Red))
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        RoundButton({ vm.previous() }, 56.dp) { Icon(Icons.Filled.SkipPrevious, "Önceki radyo", modifier = Modifier.size(36.dp)) }
                        RoundButton(vm::togglePlay, 72.dp, focus) {
                            if (play.buffering) CircularProgressIndicator(Modifier.size(36.dp), strokeWidth = 3.dp)
                            else Icon(if (play.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (play.playing) "Duraklat" else "Çal", modifier = Modifier.size(52.dp))
                        }
                        RoundButton({ vm.next() }, 56.dp) { Icon(Icons.Filled.SkipNext, "Sonraki radyo", modifier = Modifier.size(36.dp)) }
                    }
                }
            }
            val top: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RoundButton({ vm.closePlayer() }, 48.dp) { Icon(Icons.Filled.KeyboardArrowDown, "Kapat", modifier = Modifier.size(32.dp)) }
                    Text("Şimdi çalıyor", fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(48.dp))
                }
            }
            if (landscape) {
                Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 12.dp)) {
                    top()
                    Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        cover(Modifier.weight(1f).fillMaxHeight().padding(8.dp))
                        Spacer(Modifier.width(24.dp))
                        info(Modifier.weight(1.1f))
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 12.dp)) {
                    top()
                    cover(Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp))
                    info(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/**
 * Lets the remote's up/down keys scroll a page, with fixed exits instead of a geometric focus search (which, on the wide
 * landscape layout, jumped to the buttons far on the right once the page ended and looked like a lost focus):
 * up at the top goes to [onUp] (the page buttons), right goes to [onRight] (the controls), down at the end and left stay put.
 */
@Composable
private fun Modifier.remoteScroll(enabled: Boolean, onUp: () -> Unit, onRight: () -> Unit, canUp: () -> Boolean, canDown: () -> Boolean, scrollBy: suspend (Float) -> Unit): Modifier {
    if (!enabled) return this
    val scope = rememberCoroutineScope()
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    return this
        .onFocusChanged { focused = it.isFocused }
        .border(if (focused) BorderStroke(3.dp, Red) else BorderStroke(0.dp, Color.Transparent), shape)
        .onKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (e.key) {
                Key.DirectionDown -> { if (canDown()) scope.launch { scrollBy(160f) }; true }
                Key.DirectionUp -> { if (canUp()) scope.launch { scrollBy(-160f) } else onUp(); true }
                Key.DirectionRight -> { onRight(); true }
                Key.DirectionLeft -> true
                else -> false
            }
        }
        .focusable()
}

@Composable
private fun Modifier.remoteScroll(enabled: Boolean, state: ScrollState, onUp: () -> Unit, onRight: () -> Unit): Modifier =
    remoteScroll(enabled, onUp, onRight, { state.canScrollBackward }, { state.canScrollForward }, { state.animateScrollBy(it) })

@Composable
private fun Modifier.remoteScroll(enabled: Boolean, state: LazyListState, onUp: () -> Unit, onRight: () -> Unit): Modifier =
    remoteScroll(enabled, onUp, onRight, { state.canScrollBackward }, { state.canScrollForward }, { state.animateScrollBy(it) })

@Composable
private fun StationInfoPage(station: tr.radyo.core.RadioStation, tv: Boolean, onUp: () -> Unit = {}, onRight: () -> Unit = {}) {
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().remoteScroll(tv, scroll, onUp, onRight).verticalScroll(scroll).padding(8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(station.name, fontSize = 22.sp)
        InfoLine("Ülke", station.country)
        InfoLine("Biçim", listOf(station.codec, if (station.bitrate > 0) "${station.bitrate} kbps" else "").filter { it.isNotBlank() }.joinToString(" · "))
        InfoLine("Türler", station.tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", "))
        InfoLine("Dinlenme", if (station.clicks > 0) station.clicks.toString() else "")
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    if (value.isBlank()) return
    Column {
        Text(label, fontSize = 13.sp, color = Color(0xFFAAAAAA))
        Text(value, fontSize = 17.sp)
    }
}

@Composable
private fun LyricsPage(l: LyricsUi, enabled: Boolean, tv: Boolean, onUp: () -> Unit = {}, onRight: () -> Unit = {}) {
    val msg = when {
        !enabled -> "Şarkı sözleri kapalı. Ayarlar'dan açabilirsiniz."
        l.song == null -> "Radyo şarkı adı gönderince sözler burada görünür."
        l.loading -> "Sözler aranıyor…"
        l.text == null -> "Bu şarkının sözü bulunamadı."
        else -> null
    }
    if (msg != null) {
        Box(Modifier.fillMaxSize(), Alignment.Center) { Text(msg, color = Color(0xFFAAAAAA), textAlign = TextAlign.Center) }
        return
    }
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().remoteScroll(tv, scroll, onUp, onRight).verticalScroll(scroll).padding(8.dp)) {
        Text(l.song.orEmpty(), fontSize = 14.sp, color = Color(0xFFAAAAAA))
        Spacer(Modifier.height(8.dp))
        Text(l.text.orEmpty(), fontSize = 18.sp, lineHeight = 26.sp)
    }
}

@Composable
private fun SongsPage(songs: List<SongEntry>, tv: Boolean, onUp: () -> Unit = {}, onRight: () -> Unit = {}) {
    if (songs.isEmpty()) {
        Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Henüz şarkı bilgisi yok.", color = Color(0xFFAAAAAA)) }
        return
    }
    val list = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize().remoteScroll(tv, list, onUp, onRight), state = list, contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
        items(songs) { s -> SongRow(s) }
    }
}

/** The small bar at the bottom of the lists (full-screen player mode): the song and play/pause; tapping it opens the player. */
@Composable
internal fun MiniBar(vm: MainViewModel) {
    val play by vm.play.collectAsStateWithLifecycle()
    val station = play.station ?: return
    val left = rememberSleepLeft(vm)
    var pulled by remember { mutableFloatStateOf(0f) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
            // Swipe up on the bar to open the player.
            detectVerticalDragGestures(
                onDragEnd = { if (pulled < -40f) vm.openPlayer(); pulled = 0f },
                onDragCancel = { pulled = 0f },
            ) { _, d -> pulled += d }
        },
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            FocusClick({ vm.openPlayer() }, Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Logo(station, 44, play.cover)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(play.song ?: station.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(statusLine(play, left), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, color = Color(0xFFAAAAAA))
                    }
                }
            }
            RoundButton(vm::togglePlay, 48.dp) {
                if (play.buffering) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                else Icon(if (play.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (play.playing) "Duraklat" else "Çal")
            }
            RoundButton(vm::stop, 48.dp) { Icon(Icons.Filled.Stop, "Durdur") }
        }
    }
}
