package tr.radyo.player.ui

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import tr.radyo.core.tx
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tr.radyo.core.Countries
import tr.radyo.core.RadioStation
import tr.radyo.player.MainViewModel
import tr.radyo.player.PlayState
import kotlin.math.roundToInt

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

/** A clickable area that shows a light outline while the remote's focus is on it (touch works as usual). */
@Composable
internal fun FocusClick(onClick: () -> Unit, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(12.dp), focusRequester: FocusRequester? = null, content: @Composable () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .clip(shape)
            .onFocusChanged { focused = it.isFocused }
            .border(if (focused) BorderStroke(4.dp, MaterialTheme.colorScheme.onSurface) else BorderStroke(0.dp, Color.Transparent), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

private val TABS get() = listOf(tx("Kapak"), tx("Bilgi"), tx("Şarkılar"), tx("Sözler"))

/** What the player's parts share: what plays, whose it is and how it looks. */
private class Now(val play: PlayState, val station: RadioStation, val isFav: Boolean, val left: Int) {
    private val parts = splitSong(play.song)
    val title: String = parts?.second ?: play.song ?: station.name
    /** The artist (or the station when the song's name has none); what is going on while there is no song. */
    val under: String = parts?.first ?: if (play.song != null) station.name else liveLine(play, 0)
}

/** "Artist - Song" as most stations send it, in two; null when it has no such form. */
private fun splitSong(song: String?): Pair<String, String>? {
    val i = song?.indexOf(" - ") ?: return null
    if (i <= 0) return null
    val artist = song.take(i).trim(); val title = song.drop(i + 3).trim()
    return if (artist.isEmpty() || title.isEmpty()) null else artist to title
}

private fun liveLine(play: PlayState, left: Int): String =
    (if (play.buffering) tx("Bağlanıyor…") else if (play.playing) tx("Canlı yayın") else tx("Duraklatıldı")) + if (left > 0) tx(" · %1\$s dk sonra kapanır", left) else ""

@Composable
private fun rememberNow(vm: MainViewModel): Now? {
    val play by vm.play.collectAsStateWithLifecycle()
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val left = rememberSleepLeft(vm)
    val station = play.station ?: return null
    return Now(play, station, favs.any { it.uuid == station.uuid }, left)
}

/** The colours of what is playing: its cover's, or the logo's while the song has none. */
@Composable
private fun NowTheme(vm: MainViewModel, now: Now, content: @Composable () -> Unit) {
    val on by vm.coverColors.collectAsStateWithLifecycle()
    PlayerTheme(rememberPlayerTones(now.play.cover ?: rememberLogoUrl(now.station), on), content)
}

/** The full-screen player: big cover, song, station and buttons (phone upright and on its side, TV). */
@Composable
internal fun PlayerScreen(vm: MainViewModel) {
    val now = rememberNow(vm) ?: return
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    DisposableEffect(Unit) {
        PlayerFocus.open = true
        PlayerFocus.has = true
        PlayerFocus.rescue = { runCatching { focus.requestFocus() } }
        onDispose { PlayerFocus.open = false; PlayerFocus.rescue = null }
    }
    val tv = isTvDevice(LocalContext.current)
    var dragY by remember { mutableFloatStateOf(0f) }
    NowTheme(vm, now) {
        Surface(
            Modifier.fillMaxSize().offset { IntOffset(0, dragY.roundToInt()) }.pointerInput(Unit) {
                // Pull the sheet down to close it (touch only; the lists inside take their own drags first).
                detectVerticalDragGestures(
                    onDragEnd = { if (dragY > size.height / 5f) vm.closePlayer(); dragY = 0f },
                    onDragCancel = { dragY = 0f },
                ) { _, d -> dragY = (dragY + d).coerceAtLeast(0f) }
            },
            color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            // A focus group the remote cannot leave: a key with no neighbour in its direction is cancelled here instead of
            // falling through to the old view system, which dropped the focus into the void.
            BoxWithConstraints(Modifier.fillMaxSize().onFocusChanged { PlayerFocus.has = it.hasFocus }.focusProperties { onExit = { FocusRequester.Cancel } }.focusGroup()) {
                when {
                    tv -> TvPlayer(vm, now, focus)
                    maxWidth > maxHeight -> WidePlayer(vm, now, focus)
                    else -> Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 8.dp)) {
                        TopRow(vm, now)
                        Spacer(Modifier.height(12.dp))
                        Tabbed(vm, now, focus, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TopRow(vm: MainViewModel, now: Now) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Tool(Icons.Filled.KeyboardArrowDown, tx("Kapat"), 48.dp, Modifier.background(MaterialTheme.colorScheme.surface, CircleShape)) { vm.closePlayer() }
    Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(now.station.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(liveLine(now.play, now.left), fontSize = 13.sp, color = Quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    MenuTool(vm, now.station, 48.dp)
}

/** The four pages under their names, swiped or tapped: the cover with the buttons, the station, the songs heard, the lyrics. */
@Composable
private fun Tabbed(vm: MainViewModel, now: Now, focus: FocusRequester?, modifier: Modifier = Modifier) {
    val pager = rememberPagerState { TABS.size }
    val scope = rememberCoroutineScope()
    Column(modifier) {
        Segmented(TABS, pager.currentPage) { scope.launch { pager.animateScrollToPage(it) } }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp), pageSpacing = 20.dp) { page ->
            if (page == 0) CoverPage(vm, now, focus)
            else Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) { Page(vm, now, page) }
                NowStrip(vm, now)
            }
        }
    }
}

@Composable
private fun Page(vm: MainViewModel, now: Now, page: Int, tv: Boolean = false, onUp: () -> Unit = {}, onRight: () -> Unit = {}) = when (page) {
    1 -> InfoPage(vm, now, tv, onUp, onRight)
    2 -> SongsPage(vm, now, tv, onUp, onRight)
    else -> LyricsPage(vm, tv, onUp, onRight)
}

@Composable
private fun CoverPage(vm: MainViewModel, now: Now, focus: FocusRequester?, small: Boolean = false) = Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    Cover(now, Modifier.weight(1f).fillMaxWidth(), if (small) 24.dp else 32.dp)
    Spacer(Modifier.height(if (small) 10.dp else 18.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SongTitle(now, Modifier.weight(1f), if (small) 20.sp else 28.sp, if (small) 14.sp else 17.sp)
        EqBars(now.play.playing, Modifier.padding(start = 12.dp), size = if (small) 18.dp else 24.dp)
    }
    Spacer(Modifier.height(if (small) 10.dp else 20.dp))
    Controls(vm, now, if (small) 60.dp else 84.dp, if (small) 48.dp else 60.dp, if (small) 14.dp else 22.dp, focus)
    Spacer(Modifier.height(if (small) 4.dp else 16.dp))
    Tools(vm, now, if (small) 48.dp else 52.dp, Modifier.fillMaxWidth(), menu = false)
}

@Composable
private fun Cover(now: Now, modifier: Modifier, radius: Dp) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
    val side = min(maxWidth, maxHeight)
    if (side > 24.dp) Logo(now.station, side.value.toInt(), now.play.cover, RoundedCornerShape(radius))
}

@Composable
private fun SongTitle(now: Now, modifier: Modifier, size: TextUnit, under: TextUnit, lines: Int = 1) = Column(modifier) {
    Text(
        now.title, Modifier.fillMaxWidth().then(if (lines == 1) Modifier.basicMarquee() else Modifier), fontSize = size, lineHeight = size * 1.1f,
        fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp, maxLines = lines, overflow = TextOverflow.Ellipsis,
    )
    Text(now.under, fontSize = under, color = Quiet, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Controls(vm: MainViewModel, now: Now, main: Dp, side: Dp, gap: Dp, focus: FocusRequester? = null, modifier: Modifier = Modifier) =
    // Previous and next keep their places in right-to-left languages, like the buttons on any player.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            Tool(Icons.Filled.SkipPrevious, tx("Önceki radyo"), side, Modifier.background(MaterialTheme.colorScheme.surface, CircleShape)) { vm.previous() }
            PlayTool(vm, now, main, focus)
            Tool(Icons.Filled.SkipNext, tx("Sonraki radyo"), side, Modifier.background(MaterialTheme.colorScheme.surface, CircleShape)) { vm.next() }
        }
    }

@Composable
private fun PlayTool(vm: MainViewModel, now: Now, size: Dp, focus: FocusRequester? = null) {
    val shape = RoundedCornerShape(size * 0.36f)
    FocusClick(vm::togglePlay, Modifier.size(size).background(Red, shape), shape, focus) {
        val on = MaterialTheme.colorScheme.onPrimary
        if (now.play.buffering) CircularProgressIndicator(Modifier.size(size * 0.42f), color = on, strokeWidth = 3.dp)
        else Icon(if (now.play.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (now.play.playing) tx("Duraklat") else tx("Çal"), Modifier.size(size * 0.5f), tint = on)
    }
}

@Composable
private fun Tool(icon: ImageVector, label: String, size: Dp, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) =
    FocusClick(onClick, Modifier.size(size).then(modifier), CircleShape) { Icon(icon, label, Modifier.size(size * 0.5f), tint = tint) }

@Composable
private fun MenuTool(vm: MainViewModel, s: RadioStation, size: Dp) {
    var open by remember { mutableStateOf(false) }
    Box {
        Tool(Icons.Filled.MoreVert, tx("Menü"), size) { open = true }
        StationMenu(vm, s, canHide = false, expanded = open) { open = false }
    }
}

/** Favourite, sleep timer, equaliser, stop and, where there is no other place for it, the station's menu. */
@Composable
private fun Tools(vm: MainViewModel, now: Now, size: Dp, modifier: Modifier = Modifier, menu: Boolean = true, arrange: Arrangement.Horizontal = Arrangement.SpaceEvenly) {
    var sleepMenu by remember { mutableStateOf(false) }
    var eqOpen by remember { mutableStateOf(false) }
    if (eqOpen) EqualizerDialog { eqOpen = false }
    val ink = MaterialTheme.colorScheme.onSurface
    Row(modifier, horizontalArrangement = arrange, verticalAlignment = Alignment.CenterVertically) {
        Tool(if (now.isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (now.isFav) tx("Favoriden çıkar") else tx("Favorilere ekle"), size, tint = if (now.isFav) Red else ink) { vm.favorites.toggle(now.station) }
        Box {
            Tool(Icons.Filled.Bedtime, tx("Uyku zamanlayıcısı"), size, tint = if (now.left > 0) Red else ink) { sleepMenu = true }
            DropdownMenu(sleepMenu, { sleepMenu = false }) {
                SLEEP_MINUTES.forEach { m -> DropdownMenuItem({ Text(tx("%1\$s dakika", m)) }, { vm.setSleep(m); sleepMenu = false }) }
                if (now.left > 0) DropdownMenuItem({ Text(tx("Kapat")) }, { vm.setSleep(0); sleepMenu = false })
            }
        }
        Tool(Icons.Filled.Equalizer, tx("Ekolayzır"), size) { eqOpen = true }
        Tool(Icons.Filled.Stop, tx("Durdur"), size) { vm.stop() }
        if (menu) MenuTool(vm, now.station, size)
    }
}

/** What is playing, under the pages that do not show it. */
@Composable
private fun NowStrip(vm: MainViewModel, now: Now) = Row(
    Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).padding(8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Logo(now.station, 48, now.play.cover, RoundedCornerShape(14.dp))
    SongTitle(now, Modifier.weight(1f).padding(horizontal = 12.dp), 16.sp, 13.sp)
    PlayTool(vm, now, 48.dp)
}

/** The phone on its side: the cover on the left, the pages and one row of buttons on the right. */
@Composable
private fun WidePlayer(vm: MainViewModel, now: Now, focus: FocusRequester) {
    val pager = rememberPagerState { TABS.size }
    val scope = rememberCoroutineScope()
    Row(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Cover(now, Modifier.weight(0.7f).fillMaxHeight(), 28.dp)
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Segmented(TABS, pager.currentPage, Modifier.weight(1f), height = 40.dp) { scope.launch { pager.animateScrollToPage(it) } }
                Tool(Icons.Filled.KeyboardArrowDown, tx("Kapat"), 48.dp) { vm.closePlayer() }
            }
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), pageSpacing = 16.dp) { page ->
                if (page == 0) Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    SongTitle(now, Modifier.fillMaxWidth(), 28.sp, 17.sp, lines = 2)
                    LiveRow(now, 14.sp, Modifier.padding(top = 8.dp))
                } else Page(vm, now, page)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Controls(vm, now, 60.dp, 48.dp, 6.dp, focus)
                Tools(vm, now, 44.dp, arrange = Arrangement.End)
            }
        }
    }
}

@Composable
private fun LiveRow(now: Now, size: TextUnit, modifier: Modifier = Modifier) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    EqBars(now.play.playing, Modifier.padding(end = 10.dp), size = (size.value * 1.2f).dp)
    Text(now.station.name + " · " + liveLine(now.play, now.left), fontSize = size, color = Quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** The TV player: like the phone on its side, with every way in and out of its parts fixed for the remote. */
@Composable
private fun TvPlayer(vm: MainViewModel, now: Now, focus: FocusRequester) = TvCanvas {
    var page by remember { mutableIntStateOf(0) }
    val tabFocus = remember { List(TABS.size) { FocusRequester() } }
    val toTabs = { runCatching { tabFocus[page].requestFocus() }; Unit }
    val toControls = { runCatching { focus.requestFocus() }; Unit }
    Row(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 44.dp), horizontalArrangement = Arrangement.spacedBy(52.dp)) {
        Cover(now, Modifier.weight(0.8f).fillMaxHeight(), 40.dp)
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TABS.forEachIndexed { i, label ->
                    FocusClick(
                        { page = i },
                        Modifier.onKeyEvent { e ->
                            // First tab: nothing on the left. Last tab: right goes to the controls.
                            if (e.type != KeyEventType.KeyDown) false
                            else when {
                                e.key == Key.DirectionLeft && i == 0 -> true
                                e.key == Key.DirectionRight && i == TABS.lastIndex -> { toControls(); true }
                                e.key == Key.DirectionUp -> true
                                e.key == Key.DirectionDown && page == 0 -> { toControls(); true }
                                else -> false
                            }
                        }.background(if (page == i) Red else MaterialTheme.colorScheme.surface, CircleShape),
                        CircleShape, tabFocus[i],
                    ) {
                        Text(
                            label, Modifier.padding(horizontal = 24.dp, vertical = 13.dp), color = if (page == i) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontSize = 19.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 20.dp)) {
                if (page == 0) Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    SongTitle(now, Modifier.fillMaxWidth(), 54.sp, 26.sp, lines = 3)
                    LiveRow(now, 20.sp, Modifier.padding(top = 18.dp))
                } else Page(vm, now, page, true, toTabs, toControls)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Controls(vm, now, 88.dp, 66.dp, 12.dp, focus)
                Spacer(Modifier.weight(1f))
                Tools(vm, now, 60.dp, arrange = Arrangement.spacedBy(2.dp))
            }
        }
    }
}

/**
 * Lets the remote's up/down keys scroll a page, with fixed exits instead of a geometric focus search (which, on the wide
 * landscape layout, jumped to the buttons far on the right once the page ended and looked like a lost focus):
 * up at the top goes to [onUp] (the page buttons), right and down at the end go to [onRight] (the controls), left stays put.
 */
@Composable
private fun Modifier.remoteScroll(enabled: Boolean, onUp: () -> Unit, onRight: () -> Unit, canUp: () -> Boolean, canDown: () -> Boolean, scrollBy: suspend (Float) -> Unit): Modifier {
    if (!enabled) return this
    val scope = rememberCoroutineScope()
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)
    return this
        .onFocusChanged { focused = it.isFocused }
        .border(if (focused) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else BorderStroke(0.dp, Color.Transparent), shape)
        .onKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (e.key) {
                Key.DirectionDown -> { if (canDown()) scope.launch { scrollBy(200f) } else onRight(); true }
                Key.DirectionUp -> { if (canUp()) scope.launch { scrollBy(-200f) } else onUp(); true }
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
private fun InfoPage(vm: MainViewModel, now: Now, tv: Boolean, onUp: () -> Unit, onRight: () -> Unit) {
    val scroll = rememberScrollState()
    val ctx = LocalContext.current
    // What the lists leave out (language, website) comes from the directory.
    val s by produceState(now.station, now.station.uuid) { value = vm.details(now.station) }
    val big = if (tv) 1.25f else 1f
    Column(Modifier.fillMaxSize().remoteScroll(tv, scroll, onUp, onRight).verticalScroll(scroll).padding(if (tv) 14.dp else 0.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(now.station, 72)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(now.station.name, fontSize = (24 * big).sp, lineHeight = (28 * big).sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (now.isFav) Text(tx("Favorilerinde"), fontSize = (14 * big).sp, color = Red, fontWeight = FontWeight.SemiBold)
            }
        }
        val lines = listOf(
            tx("Ülke") to Countries.name(s.country).takeIf { s.country.isNotBlank() }.orEmpty(),
            tx("Dil") to s.language.split(',').joinToString(", ") { titled(it.trim()) },
            tx("Tür") to s.tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(6).joinToString(", ") { titled(it) },
            tx("Yayın") to listOf(s.codec, if (s.bitrate > 0) "${s.bitrate} kbps" else "").filter { it.isNotBlank() }.joinToString(" · "),
            tx("Dinlenme") to if (s.clicks > 0) tx("Son 24 saatte %1\$s", s.clicks) else "",
        ).filter { it.second.isNotBlank() }
        Column(Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 18.dp)) {
            lines.forEachIndexed { i, (k, v) ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Row(Modifier.heightIn(min = (if (tv) 58 else 50).dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(k, fontSize = (14 * big).sp, color = Quiet)
                    Text(v, Modifier.weight(1f).padding(start = 16.dp), fontSize = (15 * big).sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (!tv && s.homepage.isNotBlank()) Pill(tx("Web sitesi"), false, Modifier.padding(top = 14.dp), icon = Icons.Filled.Language, height = 48.dp) { openWithChooser(ctx, s.homepage) }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun LyricsPage(vm: MainViewModel, tv: Boolean, onUp: () -> Unit, onRight: () -> Unit) {
    val l by vm.lyrics.collectAsStateWithLifecycle()
    val enabled by vm.lyricsOn.collectAsStateWithLifecycle()
    val msg = when {
        !enabled -> tx("Şarkı sözleri kapalı. Ayarlar'dan açabilirsiniz.")
        l.song == null -> tx("Radyo şarkı adı gönderince sözler burada görünür.")
        l.loading -> tx("Sözler aranıyor…")
        l.text == null -> tx("Bu şarkının sözü bulunamadı.")
        else -> null
    }
    val scroll = rememberScrollState()
    LaunchedEffect(l.song) { scroll.scrollTo(0) }
    // The remote's focus stays on this page while the text comes and goes with the songs.
    Box(Modifier.fillMaxSize().remoteScroll(tv, scroll, onUp, onRight).padding(if (tv) 14.dp else 0.dp)) {
        if (msg != null) Text(msg, Modifier.align(Alignment.Center), fontSize = if (tv) 20.sp else 15.sp, color = Quiet, textAlign = TextAlign.Center)
        else Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Text(l.text.orEmpty(), fontSize = if (tv) 28.sp else 22.sp, lineHeight = if (tv) 40.sp else 32.sp, fontWeight = FontWeight.Bold)
            Text(l.song.orEmpty(), Modifier.padding(vertical = 16.dp), fontSize = if (tv) 17.sp else 13.sp, color = Quiet)
        }
    }
}

@Composable
private fun SongsPage(vm: MainViewModel, now: Now, tv: Boolean, onUp: () -> Unit, onRight: () -> Unit) {
    val songs by vm.history.songs.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    Box(Modifier.fillMaxSize().remoteScroll(tv, list, onUp, onRight).padding(if (tv) 14.dp else 0.dp)) {
        if (songs.isEmpty()) Text(tx("Henüz şarkı bilgisi yok."), Modifier.align(Alignment.Center), fontSize = if (tv) 20.sp else 15.sp, color = Quiet)
        else LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 8.dp)) {
            itemsIndexed(songs) { i, s -> SongRow(s, now = i == 0 && now.play.song == s.title, open = !tv, big = tv) }
        }
    }
}

/** The player beside the lists: on tablets, and on phones on their side while the screen is split. Short ones leave the pages out. */
@Composable
internal fun PlayerPanel(vm: MainViewModel, modifier: Modifier = Modifier) {
    val now = rememberNow(vm) ?: return
    NowTheme(vm, now) {
        Surface(modifier, shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                if (maxHeight < 560.dp) Box(Modifier.padding(14.dp)) { CoverPage(vm, now, null, small = true) }
                else Column(Modifier.fillMaxSize().padding(22.dp)) {
                    Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        LiveRow(now, 14.sp, Modifier.weight(1f))
                        MenuTool(vm, now.station, 44.dp)
                    }
                    Tabbed(vm, now, null, Modifier.weight(1f))
                }
            }
        }
    }
}

/** The TV's side panel while the screen is split. */
@Composable
internal fun TvPanel(vm: MainViewModel, modifier: Modifier = Modifier) {
    val now = rememberNow(vm) ?: return
    NowTheme(vm, now) {
        Surface(modifier, shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
            Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Cover(now, Modifier.weight(1f).fillMaxWidth(), 28.dp)
                SongTitle(now, Modifier.fillMaxWidth().padding(top = 16.dp), 26.sp, 18.sp, lines = 2)
                LiveRow(now, 16.sp, Modifier.fillMaxWidth().padding(vertical = 10.dp))
                Controls(vm, now, 72.dp, 58.dp, 14.dp)
                Tools(vm, now, 54.dp, Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
    }
}

/** The lower part of the phone's screen while it is split: the same pages in little. */
@Composable
internal fun SplitPanel(vm: MainViewModel) {
    val now = rememberNow(vm) ?: return
    val pager = rememberPagerState { TABS.size }
    val scope = rememberCoroutineScope()
    NowTheme(vm, now) {
        Surface(shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)) {
                Segmented(TABS, pager.currentPage, height = 36.dp, fontSize = 13.sp) { scope.launch { pager.animateScrollToPage(it) } }
                HorizontalPager(pager, Modifier.fillMaxWidth().height(196.dp).padding(top = 12.dp), pageSpacing = 16.dp) { page ->
                    if (page == 0) Column(Modifier.fillMaxSize()) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Logo(now.station, 128, now.play.cover, RoundedCornerShape(24.dp))
                            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                                SongTitle(now, Modifier.fillMaxWidth(), 20.sp, 14.sp)
                                Controls(vm, now, 56.dp, 48.dp, 8.dp, modifier = Modifier.padding(top = 12.dp))
                            }
                        }
                        Tools(vm, now, 48.dp, Modifier.fillMaxWidth())
                    } else Page(vm, now, page)
                }
            }
        }
    }
}

/** The small bar at the bottom of the lists (full-screen player mode): the song and play/pause; tapping it opens the player. */
@Composable
internal fun MiniBar(vm: MainViewModel) {
    val now = rememberNow(vm) ?: return
    var pulled by remember { mutableFloatStateOf(0f) }
    Row(
        Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .pointerInput(Unit) {
                // Swipe up on the bar to open the player.
                detectVerticalDragGestures(
                    onDragEnd = { if (pulled < -40f) vm.openPlayer(); pulled = 0f },
                    onDragCancel = { pulled = 0f },
                ) { _, d -> pulled += d }
            }.clickable { vm.openPlayer() }.padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Logo(now.station, 48, now.play.cover, RoundedCornerShape(14.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(now.play.song ?: now.station.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(statusLine(now.play, now.left), fontSize = 13.sp, color = Quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Tool(if (now.isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (now.isFav) tx("Favoriden çıkar") else tx("Favorilere ekle"), 48.dp, tint = if (now.isFav) Red else Quiet) { vm.favorites.toggle(now.station) }
        PlayTool(vm, now, 48.dp)
    }
}

/** The line under the song: the station, or what is going on with it. */
internal fun statusLine(play: PlayState, sleepLeft: Int): String =
    when {
        play.buffering -> tx("Bağlanıyor…")
        play.song != null -> play.station?.name.orEmpty()
        play.playing -> tx("Canlı yayın")
        else -> tx("Duraklatıldı")
    } + if (sleepLeft > 0) tx(" · %1\$s dk sonra kapanır", sleepLeft) else ""
