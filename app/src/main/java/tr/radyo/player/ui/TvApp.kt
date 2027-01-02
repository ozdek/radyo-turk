package tr.radyo.player.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import tr.radyo.core.Qr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import androidx.lifecycle.compose.LifecycleStartEffect
import tr.radyo.core.TransferServer
import tr.radyo.core.L10n
import tr.radyo.core.key
import tr.radyo.core.tx
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tr.radyo.core.Countries
import tr.radyo.core.NameCount
import tr.radyo.core.RadioStation
import tr.radyo.core.StationOrder
import tr.radyo.player.MainViewModel
import tr.radyo.player.R
import tr.radyo.player.data.Alarm
import tr.radyo.player.data.UpdateState

/** What the remote's focus looks like: a cream block with dark writing, so that it is seen from the sofa. */
private val FocusInk = Color(0xFF14212B)

@Composable
private fun focusGround(): Color = if (MaterialTheme.colorScheme.onSurface.luminance() > 0.5f) MaterialTheme.colorScheme.onSurface else Brand

/** Puts the focus on [this] as soon as it is on screen (a list may still be loading). */
private suspend fun FocusRequester.grab(): Boolean {
    repeat(40) {
        if (runCatching { requestFocus(FocusDirection.Enter) }.getOrDefault(false)) return true
        delay(100)
    }
    return false
}

/** A button for the remote: filled while the focus is on it; OK/Enter clicks it, a long OK or the menu key calls [onLong]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean = false, focusRequester: FocusRequester? = null, onLong: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(16.dp), padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 11.dp), content: @Composable () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val ink = when { focused -> FocusInk; selected -> MaterialTheme.colorScheme.onPrimary; else -> MaterialTheme.colorScheme.onSurface }
    Box(
        modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(when { focused -> focusGround(); selected -> Red; else -> MaterialTheme.colorScheme.surface })
            .menuKey(onLong)
            .combinedClickable(interactionSource = null, indication = null, onLongClick = onLong, onClick = onClick)
            .padding(padding),
        contentAlignment = Alignment.CenterStart,
    ) {
        // The quiet and orange writing on the button turns dark with the rest of it while the focus is there.
        val s = MaterialTheme.colorScheme
        MaterialTheme(if (focused) s.copy(primary = FocusInk, onSurfaceVariant = Color(0xFF3E4C56)) else s, typography = MaterialTheme.typography) {
            CompositionLocalProvider(LocalContentColor provides ink, content = content)
        }
    }
}

private fun Modifier.menuKey(open: (() -> Unit)?): Modifier = if (open == null) this else onKeyEvent { e ->
    if (e.key != Key.Menu) false else { if (e.type == KeyEventType.KeyUp) open(); true }
}

@Composable
private fun TvTitle(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.padding(bottom = 6.dp).semantics { heading() }, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, maxLines = 1)

@Composable
private fun TvHead(text: String, modifier: Modifier = Modifier) = Text(text, modifier.semantics { heading() }, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

/** A station as a card: grows and turns cream under the focus. A long OK (or the menu key) opens its menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvCard(
    vm: MainViewModel, s: RadioStation, queue: List<RadioStation>?, modifier: Modifier = Modifier, wide: Boolean = false, canHide: Boolean = false,
    requester: FocusRequester? = null, onFocus: (RadioStation) -> Unit = {},
) {
    val play by vm.play.collectAsStateWithLifecycle()
    val current = play.station?.uuid == s.uuid
    var focused by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.08f else 1f, label = "card")
    val shape = RoundedCornerShape(if (wide) 22.dp else 24.dp)
    val ink = if (focused) FocusInk else if (current) Red else MaterialTheme.colorScheme.onSurface
    Box(
        modifier.zIndex(if (focused) 1f else 0f)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (focused) Modifier.shadow(20.dp, shape, ambientColor = Brand, spotColor = Brand) else Modifier)
            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocus(s) }
            .clip(shape).background(if (focused) focusGround() else MaterialTheme.colorScheme.surface)
            .menuKey { menu = true }
            .combinedClickable(interactionSource = null, indication = null, onLongClick = { menu = true }, onLongClickLabel = tx("Menü")) { vm.play(s, queue) },
    ) {
        if (wide) Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(s, 56)
            Text(s.name, Modifier.weight(1f).padding(start = 14.dp), color = ink, fontSize = 18.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (current) EqBars(play.playing, color = ink)
        } else Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Logo(s, 84)
                if (current) Box(Modifier.clip(CircleShape).background(Brand).padding(5.dp)) { EqBars(play.playing, color = FocusInk, size = 16.dp) }
            }
            Text(
                s.name, Modifier.padding(top = 10.dp).then(if (focused) Modifier.basicMarquee(initialDelayMillis = 1000) else Modifier),
                color = ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        StationMenu(vm, s, canHide, menu) { menu = false }
    }
}

private enum class Place(val label: String, val icon: ImageVector) {
    Home(key("Ana sayfa"), Icons.Filled.Home), Discover(key("Keşfet"), Icons.Filled.Explore), Favorites(key("Favoriler"), Icons.Filled.Favorite),
    History(key("Geçmiş"), Icons.Filled.History), Settings(key("Ayarlar"), Icons.Filled.Settings),
}
private enum class Sub { None, Countries, Hidden, About, Transfer }

@Composable
fun TvApp(vm: MainViewModel) = TvCanvas {
    val play by vm.play.collectAsStateWithLifecycle()
    val full by vm.fullPlayer.collectAsStateWithLifecycle()
    val open by vm.playerOpen.collectAsStateWithLifecycle()
    var place by rememberSaveable { mutableStateOf(Place.entries.getOrElse(vm.startPage(Place.Favorites.ordinal)) { Place.Home }) }
    LaunchedEffect(place) { vm.keepPage(place.ordinal) }
    var sub by rememberSaveable { mutableStateOf(Sub.None) }
    val rail = remember { Place.entries.map { FocusRequester() } }
    val first = remember { FocusRequester() }
    val all = remember { FocusRequester() }
    // Raised when a page opens from inside another one (or at the start): its first item takes the focus.
    var enter by remember { mutableIntStateOf(1) }
    LaunchedEffect(enter) { if (!first.grab()) rail[place.ordinal].grab() }
    val go = { p: Place, s: Sub -> place = p; sub = s; enter++ }

    // The player covered the lists: the focus goes back to where it was when it opened.
    var covered by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) covered = true
        else if (covered) { covered = false; delay(80); if (!all.grab()) rail[place.ordinal].grab() }
    }
    BackHandler(!open && (place != Place.Home || sub != Sub.None)) {
        go(if (sub != Sub.None) place else Place.Home, Sub.None)
    }

    Row(Modifier.fillMaxSize().focusRequester(all).focusRestorer().focusGroup()) {
        TvRail(place, rail) { place = it; sub = Sub.None }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val page = Modifier.fillMaxSize().padding(start = 36.dp, end = 48.dp, top = 28.dp)
                when (sub) {
                    Sub.Countries -> TvCountries(vm, page, first) { go(Place.Discover, Sub.None) }
                    Sub.Hidden -> TvHidden(vm, page, first)
                    Sub.About -> TvAbout(vm, page, first)
                    Sub.Transfer -> TvTransfer(vm, page, first) { go(Place.Settings, Sub.None) }
                    Sub.None -> when (place) {
                        Place.Home -> TvHome(vm, first) { go(Place.Discover, Sub.None) }
                        Place.Discover -> TvDiscover(vm, first) { go(Place.Discover, Sub.Countries) }
                        Place.Favorites -> TvFavorites(vm, first)
                        Place.History -> TvHistory(vm, page, first)
                        Place.Settings -> TvSettings(vm, page, first) { go(Place.Settings, it) }
                    }
                }
            }
            TvUpdateBanner(vm)
            if (play.station != null && full) TvNowBar(vm)
        }
        if (play.station != null && !full) TvPanel(vm, Modifier.width(400.dp).fillMaxHeight().padding(top = 20.dp, end = 24.dp, bottom = 20.dp))
    }
}

@Composable
private fun TvRail(place: Place, focus: List<FocusRequester>, onPick: (Place) -> Unit) = Column(
    Modifier.width(124.dp).fillMaxHeight().background(railGround())
        // From the page the focus lands on the open page's own item, not on whichever is level with it.
        .focusProperties { onEnter = { focus[place.ordinal].requestFocus() } }.focusGroup().padding(top = 26.dp),
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp),
) {
    Image(painterResource(R.drawable.logo_round), "Dayı Radyo", Modifier.padding(bottom = 10.dp).size(56.dp).clip(CircleShape))
    Place.entries.forEach { p ->
        var focused by remember { mutableStateOf(false) }
        val on = p == place
        val ground = MaterialTheme.colorScheme
        Column(
            Modifier.fillMaxWidth().focusRequester(focus[p.ordinal]).onFocusChanged { focused = it.isFocused }
                .selectable(on, interactionSource = null, indication = null, role = Role.Tab) { onPick(p) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(68.dp, 46.dp).clip(CircleShape).background(when { focused -> focusGround(); on -> Red; else -> Color.Transparent }),
                contentAlignment = Alignment.Center,
            ) { Icon(p.icon, null, Modifier.size(26.dp), tint = when { focused -> FocusInk; on -> ground.onPrimary; else -> Quiet }) }
            Text(tx(p.label), Modifier.padding(top = 5.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (on || focused) ground.onSurface else Quiet, maxLines = 1)
        }
    }
}

@Composable
private fun railGround(): Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f).compositeOver(MaterialTheme.colorScheme.background)

/** The first page: a big card of the station under the focus (else the last one heard), then the favourites, the trend and the kinds. */
@Composable
private fun TvHome(vm: MainViewModel, first: FocusRequester, onDiscover: () -> Unit) {
    val carry = rememberCarry(vm)
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val trending by vm.trending.collectAsStateWithLifecycle()
    val chosen by vm.homeGenres.collectAsStateWithLifecycle()
    val genres = GENRES.filter { it.first in chosen }
    LaunchedEffect(Unit) { vm.loadTrending() }
    var seen by remember { mutableStateOf<RadioStation?>(null) }
    val scroll = rememberScrollState()
    val pad = PaddingValues(start = 36.dp, end = 48.dp, top = 10.dp, bottom = 10.dp)
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(top = 28.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TvTitle(greetingLine(vm), Modifier.padding(start = 36.dp, end = 48.dp))
        // Back up at the big card the page goes all the way to the top, so that the greeting shows again.
        val scope = rememberCoroutineScope()
        Box(Modifier.onFocusChanged { if (it.hasFocus) scope.launch { scroll.animateScrollTo(0) } }) {
            TvHero(vm, seen ?: carry?.station ?: trending.firstOrNull(), carry, first, onDiscover)
        }
        Spacer(Modifier.height(2.dp))
        if (favs.isNotEmpty()) {
            TvHead(tx("Favorilerin"), Modifier.padding(start = 36.dp))
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(favs, key = { it.uuid }) { s -> TvCard(vm, s, favs, Modifier.width(168.dp)) { seen = it } }
            }
        }
        if (trending.isNotEmpty()) {
            TvHead(trendingTitle(), Modifier.padding(start = 36.dp))
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(trending, key = { it.uuid }) { s -> TvCard(vm, s, trending, Modifier.width(248.dp), wide = true) { seen = it } }
            }
        }
        if (genres.isNotEmpty()) {
            TvHead(tx("Türler"), Modifier.padding(start = 36.dp))
            LazyRow(contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(genres) { (tag, name, color) -> TvGenre(name, color) { vm.browse(tag); onDiscover() } }
            }
        }
    }
}

@Composable
private fun TvGenre(name: String, color: Color, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.width(190.dp).height(68.dp).onFocusChanged { focused = it.isFocused }.clip(RoundedCornerShape(20.dp)).background(if (focused) focusGround() else color)
            .clickable(interactionSource = null, indication = null, onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart,
    ) { Text(name, color = if (focused) FocusInk else Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1) }
}

@Composable
private fun TvHero(vm: MainViewModel, s: RadioStation?, carry: Carry?, focus: FocusRequester, onDiscover: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val full by vm.fullPlayer.collectAsStateWithLifecycle()
    val shape = RoundedCornerShape(30.dp)
    val own = carry?.takeIf { it.station.uuid == s?.uuid }
    val line = when {
        s == null -> tx("Radyoları görmek için OK")
        own?.current == true -> own.label + " · " + own.detail
        own != null -> own.label + tx(" · Çalmak için OK")
        else -> listOfNotNull(genreOf(s), s.bitrate.takeIf { it > 0 }?.let { tx("%1\$s kbps", it) }, tx("Çalmak için OK")).joinToString(" · ")
    }
    Box(
        Modifier.padding(start = 36.dp, end = 48.dp).fillMaxWidth().height(164.dp)
            .border(5.dp, if (focused) MaterialTheme.colorScheme.onSurface else Color.Transparent, RoundedCornerShape(36.dp)).padding(8.dp)
            .focusRequester(focus).onFocusChanged { focused = it.isFocused }
            .clip(shape).sunRays()
            .clickable(interactionSource = null, indication = null) {
                when { s == null -> onDiscover(); own?.current == true -> if (full) vm.openPlayer() else vm.togglePlay(); else -> vm.play(s) }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(horizontal = 26.dp), verticalAlignment = Alignment.CenterVertically) {
            if (s != null) Logo(s, 104) else Image(painterResource(R.drawable.logo_round), null, Modifier.size(104.dp).clip(CircleShape))
            Column(Modifier.weight(1f).padding(start = 26.dp)) {
                Text(s?.name ?: "Dayı Radyo", color = OnBrand, fontSize = 42.sp, lineHeight = 46.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(line, Modifier.padding(top = 4.dp), color = OnBrand, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (own?.current == true) EqBars(own.playing, color = OnBrand, size = 34.dp)
        }
    }
}

/** The directory: search and filters on top, the stations below. */
@Composable
private fun TvDiscover(vm: MainViewModel, first: FocusRequester, onCountries: () -> Unit) {
    val state by vm.list.collectAsStateWithLifecycle()
    val shown by vm.shown.collectAsStateWithLifecycle()
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val grid by vm.grid.collectAsStateWithLifecycle()
    val order by vm.order.collectAsStateWithLifecycle()
    val tag by vm.tag.collectAsStateWithLifecycle()
    val country by vm.country.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val tagOptions by vm.tagOptions.collectAsStateWithLifecycle()
    val languageOptions by vm.languageOptions.collectAsStateWithLifecycle()
    var picker by remember { mutableIntStateOf(0) } // 1 genres, 2 languages
    var searching by remember { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    val chips = remember { FocusRequester() }
    LaunchedEffect(searching) { if (searching) field.grab() }
    val rows = shown.visible
    val chip = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    Column(Modifier.fillMaxSize().padding(top = 28.dp)) {
        Row(Modifier.padding(start = 36.dp, end = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TvTitle(tx("Keşfet"))
                if (!searching) Text(tx("Favori ve diğer seçenekler için radyoda OK'a basılı tut"), fontSize = 16.sp, color = Quiet, maxLines = 1)
            }
            if (searching) SearchPill(query, vm::setQuery, tx("Radyo adı"), Modifier.width(420.dp).padding(end = 12.dp), field)
            TvButton({ if (searching) vm.setQuery(""); searching = !searching }, selected = query.isNotEmpty(), shape = CircleShape, padding = chip) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Search, null, Modifier.size(22.dp))
                    Text(if (searching) tx("Aramayı kapat") else tx("Ara"), Modifier.padding(start = 10.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        LazyRow(Modifier.focusRequester(chips).focusRestorer().focusGroup().padding(top = 14.dp), contentPadding = PaddingValues(start = 36.dp, end = 48.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            item { TvChip(tx("Sıra: ") + orderLabel(order), false) { vm.setOrder(StationOrder.entries[(order.ordinal + 1) % StationOrder.entries.size]) } }
            item { TvChip(tx("Tür: ") + if (tag.isEmpty()) tx("Hepsi") else titled(tag), tag.isNotEmpty()) { vm.loadOptions(); picker = 1 } }
            item { TvChip(tx("Ülke: ") + Countries.name(country), false, onClick = onCountries) }
            item { TvChip(tx("Dil: ") + if (language.isEmpty()) tx("Hepsi") else titled(language), language.isNotEmpty()) { vm.loadOptions(); picker = 2 } }
            item { TvChip(if (grid) tx("Görünüm: Izgara") else tx("Görünüm: Liste"), false) { vm.setGrid(!grid) } }
        }
        // Up from any station goes to the filters, also from the columns on the right, which have none above them.
        Box(Modifier.weight(1f).fillMaxWidth().focusProperties { onExit = { if (requestedFocusDirection == FocusDirection.Up) chips.requestFocus() } }.focusGroup()) {
            TvStations(vm, rows, null, grid, favs, canHide = true, first = first, loading = state.loading && state.stations.isNotEmpty(), more = vm::loadMore)
            when {
                state.loading && state.stations.isEmpty() -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.error && state.stations.isEmpty() -> TvButton(vm::retry, Modifier.align(Alignment.Center), focusRequester = first) { Text(tx("İstasyonlar alınamadı. Tekrar denemek için OK'a basın."), fontSize = 20.sp) }
                !state.loading && rows.isEmpty() -> Text(
                    if (state.stations.isEmpty()) tx("İstasyon bulunamadı.") else tx("Bu listedeki her istasyon gizli. Ayarlar'daki Gizlenenler'den geri getirebilirsiniz."),
                    Modifier.align(Alignment.Center), fontSize = 20.sp, color = Quiet,
                )
            }
        }
    }
    if (picker == 1) TvPicker(tx("Türler"), tx("Hepsi"), (TAGS + tagOptions.map { it.name }).distinct(), tag, { if (it != tag) vm.setTag(it.ifEmpty { tag }) }) { picker = 0 }
    if (picker == 2) TvPicker(tx("Diller"), tx("Tüm diller"), languageOptions.map { it.name }, language, { if (it != language) vm.setLanguage(it.ifEmpty { language }) }) { picker = 0 }
}

@Composable
private fun TvChip(text: String, on: Boolean, onClick: () -> Unit) =
    TvButton(onClick, selected = on, shape = CircleShape, padding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) { Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1) }

/** A list to choose one from; the first line takes the choice back ([onPick] with ""). */
@Composable
private fun TvPicker(title: String, none: String, options: List<String>, chosen: String, onPick: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onClose, title = { Text(title) }, confirmButton = {},
        text = {
            LazyColumn(Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item { TvButton({ onPick(""); onClose() }, Modifier.fillMaxWidth(), selected = chosen.isEmpty(), focusRequester = focus) { Text(none) } }
                items(options) { o -> TvButton({ onPick(o); onClose() }, Modifier.fillMaxWidth(), selected = chosen == o) { Text(titled(o), maxLines = 1, overflow = TextOverflow.Ellipsis) } }
            }
        },
    )
    LaunchedEffect(Unit) { focus.grab() }
}

/** Stations as cards or as lines; [more] is asked for the next page near the end. */
@Composable
private fun TvStations(
    vm: MainViewModel, rows: List<RadioStation>, queue: List<RadioStation>?, grid: Boolean, favs: List<RadioStation>, canHide: Boolean, first: FocusRequester,
    loading: Boolean = false, more: () -> Unit = {},
) {
    val pad = PaddingValues(start = 36.dp, end = 48.dp, top = 20.dp, bottom = 24.dp)
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    LaunchedEffect(grid, rows.size, loading) {
        snapshotFlow { (if (grid) gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index else listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index) ?: -1 }
            .collect { last -> if (last >= 0 && last >= rows.size - 6) more() }
    }
    if (grid) LazyVerticalGrid(
        GridCells.Adaptive(170.dp), Modifier.fillMaxSize(), gridState, contentPadding = pad,
        horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        gridItems(rows, key = { it.uuid }) { s -> TvCard(vm, s, queue, canHide = canHide, requester = if (s.uuid == rows.first().uuid) first else null) }
    } else LazyColumn(Modifier.fillMaxSize(), listState, contentPadding = pad, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(rows, key = { it.uuid }) { s ->
            TvStationRow(vm, s, isFav = favs.any { it.uuid == s.uuid }, canHide = canHide, requester = if (s.uuid == rows.first().uuid) first else null, queue = queue)
        }
        if (loading) item { Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) { CircularProgressIndicator(Modifier.size(32.dp)) } }
    }
}

@Composable
private fun TvFavorites(vm: MainViewModel, first: FocusRequester) {
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val grid by vm.grid.collectAsStateWithLifecycle()
    var arrange by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(top = 28.dp)) {
        Row(Modifier.padding(start = 36.dp, end = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            TvTitle(tx("Favoriler"), Modifier.weight(1f))
            if (favs.size > 1) TvChip(if (arrange) tx("Bitti") else tx("Sırala"), arrange) { arrange = !arrange }
        }
        if (favs.isEmpty()) Box(Modifier.fillMaxSize(), Alignment.Center) { Text(tx("Henüz favori yok. Bir radyoda OK'a basılı tutup \"Favoriye ekle\"yi seçin."), fontSize = 20.sp, color = Quiet) }
        else if (arrange) LazyColumn(contentPadding = PaddingValues(start = 36.dp, end = 48.dp, top = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(favs, key = { it.uuid }) { s -> TvFavoriteEditRow(vm, s, first = s.uuid == favs.first().uuid, last = s.uuid == favs.last().uuid) }
        } else TvStations(vm, favs, favs, grid, favs, canHide = false, first = first)
    }
}

/** What is playing, at the bottom of the lists; OK opens the player. */
@Composable
private fun TvNowBar(vm: MainViewModel) {
    val play by vm.play.collectAsStateWithLifecycle()
    val s = play.station ?: return
    TvButton(
        vm::openPlayer, Modifier.padding(start = 36.dp, end = 48.dp, top = 6.dp, bottom = 20.dp).fillMaxWidth(),
        shape = RoundedCornerShape(24.dp), padding = PaddingValues(start = 10.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(s, 56, play.cover, RoundedCornerShape(16.dp))
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(play.song ?: s.name, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (play.song != null) s.name else if (play.buffering) tx("Bağlanıyor…") else tx("Canlı yayın"), fontSize = 16.sp, color = Quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            EqBars(play.playing, size = 24.dp)
        }
    }
}

/** Settings for the remote: OK switches each of them. */
@Composable
private fun TvSettings(vm: MainViewModel, modifier: Modifier, first: FocusRequester, open: (Sub) -> Unit) {
    val state by vm.updater.state.collectAsStateWithLifecycle()
    val auto by vm.updater.auto.collectAsStateWithLifecycle()
    val covers by vm.covers.collectAsStateWithLifecycle()
    val lyrics by vm.lyricsOn.collectAsStateWithLifecycle()
    val colors by vm.coverColors.collectAsStateWithLifecycle()
    val full by vm.fullPlayer.collectAsStateWithLifecycle()
    val startFav by vm.startFavorites.collectAsStateWithLifecycle()
    val startPlay by vm.startPlay.collectAsStateWithLifecycle()
    val round by vm.roundLogos.collectAsStateWithLifecycle()
    val logos by vm.logoSearch.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val genres by vm.homeGenres.collectAsStateWithLifecycle()
    var pickGenres by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }
    var pickingLanguage by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val nameRow = remember { FocusRequester() }
    val nameField = remember { FocusRequester() }
    BackHandler(naming) { naming = false; runCatching { nameRow.requestFocus() } }
    val hailed = greetingLine(vm)
    if (pickGenres) TvHomeGenres(vm, genres) { pickGenres = false }
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TvTitle(tx("Ayarlar"))
        TvLine(tx("Tema"), listOf(tx("Koyu"), tx("Siyah"), tx("Açık|tema"), tx("Sistem"))[theme], first) { vm.setTheme((theme + 1) % 4) }
        TvLine(languageTitle(), languageName(ctx)) { pickingLanguage = true }
        if (pickingLanguage) TvDialog(languageTitle(), { pickingLanguage = false }) { focus ->
            languageChoices().forEach { (code, name) -> TvItem(name, focus.takeIf { code == "" }) { pickingLanguage = false; pickLanguage(ctx, code) } }
        }
        TvLine(tx("Selamlama hitabı"), tx("Örnek: %1\$s", hailed), nameRow) { naming = !naming }
        if (naming) {
            // The field sits in the page rather than in a dialog; the keyboard's "done" closes it again.
            HailField(vm, ground = MaterialTheme.colorScheme.surface, focus = nameField) { naming = false; runCatching { nameRow.requestFocus() } }
            LaunchedEffect(Unit) { runCatching { nameField.requestFocus() } }
        }
        TvLine(tx("Kapak renkleri"), onOff(colors)) { vm.setCoverColors(!colors) }
        TvLine(tx("Oynatıcı"), if (full) tx("Tam ekran") else tx("Bölünmüş ekran")) { vm.setFullPlayer(!full) }
        TvLine(tx("Ana sayfa türleri"), tx("%1\$s tür açık", genres.size)) { pickGenres = true }
        TvLine(tx("Açılışta favorilerden başla"), onOff(startFav)) { vm.setStartFavorites(!startFav) }
        TvLine(tx("Açılışta çal"), listOf(tx("Hiçbiri"), tx("Son radyo"), tx("İlk favori"))[startPlay]) { vm.setStartPlay((startPlay + 1) % 3) }
        TvLine(tx("Albüm kapakları"), onOff(covers)) { vm.setCovers(!covers) }
        TvLine(tx("Şarkı sözleri"), onOff(lyrics)) { vm.setLyrics(!lyrics) }
        TvLine(tx("Yuvarlak logolar"), onOff(round)) { vm.setRoundLogos(!round) }
        TvLine(tx("Eksik logoları internetten ara"), onOff(logos)) { vm.setLogoSearch(!logos) }
        TvHead(tx("Güncelleme"), Modifier.padding(top = 12.dp))
        TvLine(updateAction(state), updateText(state, vm.updater.current)) {
            if (state is UpdateState.Ready || state is UpdateState.Available) vm.installUpdate() else if (!updateBusy(state)) vm.checkForUpdate()
        }
        TvLine(tx("Otomatik güncelleme"), onOff(auto)) { vm.updater.setAuto(!auto) }
        TvHead(tx("Diğer"), Modifier.padding(top = 12.dp))
        TvLine(tx("Radyolarım ve yedek"), tx("Telefondan aktar")) { open(Sub.Transfer) }
        TvLine(tx("Gizlenenler"), tx("Elle gizlenenler ve kopyalar")) { open(Sub.Hidden) }
        TvLine(tx("Hakkında"), tx("Sürüm ") + vm.updater.current) { open(Sub.About) }
    }
}

/**
 * Backup and favourites over the home network: a TV has no file picker, so the phone's browser does the saving and
 * choosing. The page is served only while this screen is in front.
 */
@Composable
private fun TvTransfer(vm: MainViewModel, modifier: Modifier, first: FocusRequester, back: () -> Unit) {
    var address by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf("") }
    val code = remember { "%06d".format(java.util.Locale.ROOT, java.security.SecureRandom().nextInt(1_000_000)) }
    LifecycleStartEffect(Unit) {
        val host = TransferServer.lanAddress()
        val server = host?.let {
            runCatching {
                TransferServer(code, backup = vm::exportText, playlist = vm::exportPlaylist, receive = { text ->
                    runBlocking(Dispatchers.Main) { vm.importFile(text).also { result = it } }
                })
            }.getOrNull()
        }
        address = server?.let { "http://$host:${it.port}" }
        onStopOrDispose { server?.close() }
    }
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TvTitle(tx("Radyolarım ve yedek"))
        val at = address
        if (at == null) Text(tx("Ev ağına bağlantı bulunamadı."), fontSize = 20.sp)
        else {
            Text(tx("Telefonu TV ile aynı ağa bağlayın. Kamerasıyla kare kodu okutun ya da tarayıcıda bu adresi açıp kodu yazın."), fontSize = 20.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                QrImage("$at/$code", Modifier.size(200.dp))
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(at, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Red)
                    Text(tx("Kod: %1\$s", code), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    Text(tx("Bu ekran açık kaldığı sürece çalışır."), fontSize = 16.sp, color = Quiet)
                }
            }
        }
        if (result.isNotEmpty()) Text(result, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        TvButton(back, focusRequester = first) { Text(tx("Geri"), fontSize = 20.sp, fontWeight = FontWeight.Bold) }
    }
}

/** Black on white whatever the theme, with the quiet margin cameras look for. */
@Composable
private fun QrImage(text: String, modifier: Modifier) {
    val squares = remember(text) { Qr.squares(text) }
    Canvas(modifier.background(Color.White)) {
        val cell = size.width / (squares.size + 8)
        squares.forEachIndexed { y, row ->
            row.forEachIndexed { x, dark ->
                // A hair larger than the cell, so no light seams show between neighbours.
                if (dark) drawRect(Color.Black, Offset((x + 4) * cell, (y + 4) * cell), Size(cell + 0.5f, cell + 0.5f))
            }
        }
    }
}

/** Which genres the home page shows: OK switches one, Back or "Tamam" closes. */
@Composable
private fun TvHomeGenres(vm: MainViewModel, chosen: Set<String>, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onClose, title = { Text(tx("Ana sayfa türleri")) }, confirmButton = {},
        text = {
            LazyColumn(Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(GENRES) { (tag, name) -> TvLine(name, onOff(tag in chosen), focus.takeIf { tag == GENRES.first().first }) { vm.toggleHomeGenre(tag) } }
                item { TvButton(onClose, Modifier.fillMaxWidth()) { Text(tx("Tamam"), fontSize = 20.sp, fontWeight = FontWeight.Bold) } }
            }
        },
    )
    LaunchedEffect(Unit) { focus.grab() }
}

/**
 * The menu of a station for the remote: only what a television can do. No sharing, website, copying (nothing takes them
 * there), alarm (it does not wake a sleeping set) or typing a logo's address.
 */
@Composable
internal fun TvStationMenu(vm: MainViewModel, s: RadioStation, isFav: Boolean, canHide: Boolean, expanded: Boolean, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var details by remember { mutableStateOf(false) }
    if (expanded) TvDialog(s.name, onDismiss) { focus ->
        TvItem(if (isFav) tx("Favoriden çıkar") else tx("Favoriye ekle"), focus) {
            onDismiss(); vm.favorites.toggle(s); toast(ctx, if (isFav) tx("Favorilerden çıkarıldı") else tx("Favorilere eklendi"))
        }
        TvItem(tx("Ayrıntılar")) { onDismiss(); details = true }
        if (canHide) TvItem(tx("Bu radyoyu gizle")) { onDismiss(); vm.hidden.hide(s); toast(ctx, tx("Gizlendi. Ayarlar > Gizlenenler'den geri alınır")) }
        // Set with an earlier version, which offered it here: there has to be a way to turn it off.
        val alarm = remember { Alarm.get(ctx) }
        if (alarm.enabled) TvItem(tx("Alarmı kapat")) { onDismiss(); Alarm.set(ctx, alarm.copy(enabled = false)); toast(ctx, tx("Alarm kapatıldı")) }
        TvItem(tx("Kapat"), onClick = onDismiss)
    }
    if (details) TvStationDetails(vm, s) { details = false }
}

@Composable
private fun TvStationDetails(vm: MainViewModel, saved: RadioStation, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var s by remember { mutableStateOf(saved) }
    LaunchedEffect(saved.uuid) { s = vm.details(saved) }
    TvDialog(s.name, onClose) { focus ->
        listOf(
            tx("Ülke") to if (s.country.isBlank()) "" else Countries.name(s.country),
            tx("Dil") to s.language,
            tx("Biçim") to listOf(s.codec, if (s.bitrate > 0) "${s.bitrate} kbps" else "").filter { it.isNotBlank() }.joinToString(" · "),
            tx("Türler") to s.tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", "),
            tx("Web sitesi") to s.homepage,
            tx("Oy") to if (s.votes > 0) s.votes.toString() else "",
            tx("Dinlenme") to if (s.clicks > 0) s.clicks.toString() else "",
        ).filter { it.second.isNotBlank() }.forEach { (k, v) ->
            Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                Text(k, Modifier.width(120.dp), fontSize = 17.sp, color = Quiet)
                Text(v, Modifier.weight(1f), fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(8.dp))
        TvItem(tx("Kapat"), focus, onClose)
        TvItem(tx("Oy ver")) { scope.launch { toast(ctx, if (vm.vote(s)) tx("Oyunuz alındı") else tx("Oy verilemedi (günde bir kez verilebilir)")) } }
    }
}

/** A window for the remote. The OK that is still held from opening it does nothing here, until it is pressed anew. */
@Composable
private fun TvDialog(title: String, onClose: () -> Unit, content: @Composable ColumnScope.(FocusRequester) -> Unit) {
    val focus = remember { FocusRequester() }
    var pressed by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose, confirmButton = {},
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                Modifier.onPreviewKeyEvent { e ->
                    if (e.key !in OK_KEYS) return@onPreviewKeyEvent false
                    if (e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0) pressed = true
                    !pressed
                }.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) { content(focus) }
        },
    )
    LaunchedEffect(Unit) { focus.grab() }
}

private val OK_KEYS = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

@Composable
private fun TvItem(label: String, focus: FocusRequester? = null, onClick: () -> Unit) =
    TvButton(onClick, Modifier.fillMaxWidth(), focusRequester = focus) { Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold) }

private fun onOff(on: Boolean) = if (on) tx("Açık") else tx("Kapalı")

@Composable
private fun TvLine(title: String, value: String, focus: FocusRequester? = null, onClick: () -> Unit) =
    TvButton(onClick, Modifier.fillMaxWidth(), focusRequester = focus, padding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(value, Modifier.padding(start = 16.dp), fontSize = 18.sp, color = Red, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

@Composable
private fun TvStationRow(vm: MainViewModel, s: RadioStation, isFav: Boolean, canHide: Boolean, requester: FocusRequester?, queue: List<RadioStation>? = null) {
    val play by vm.play.collectAsStateWithLifecycle()
    val current = play.station?.uuid == s.uuid
    Row(verticalAlignment = Alignment.CenterVertically) {
        TvButton({ vm.play(s, queue) }, Modifier.weight(1f), focusRequester = requester) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Logo(s, 44)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    // A name that does not fit scrolls by itself.
                    Text(s.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Clip, color = if (current) Red else Color.Unspecified, modifier = Modifier.basicMarquee(initialDelayMillis = 1500))
                    Text(
                        stationSubtitle(s),
                        fontSize = 13.sp, color = Quiet, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee(initialDelayMillis = 1500),
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        TvButton({ vm.favorites.toggle(s) }) {
            Icon(
                if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (isFav) tx("Favoriden çıkar") else tx("Favoriye ekle"),
                tint = if (isFav) Red else Quiet, modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        var menu by remember { mutableStateOf(false) }
        Box {
            TvButton({ menu = true }) {
                Icon(Icons.Filled.MoreVert, tx("Menü"), tint = Quiet, modifier = Modifier.size(24.dp))
            }
            StationMenu(vm, s, canHide, menu) { menu = false }
        }
    }
}

/** A favourite while the list is being arranged: its name, then up, down and remove. */
@Composable
private fun TvFavoriteEditRow(vm: MainViewModel, s: RadioStation, first: Boolean, last: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(s, 44)
            Spacer(Modifier.width(16.dp))
            Text(s.name, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!first) TvButton({ vm.favorites.move(s.uuid, -1) }) { Icon(Icons.Filled.KeyboardArrowUp, tx("Yukarı al"), modifier = Modifier.size(28.dp)) }
        else Spacer(Modifier.width(60.dp))
        Spacer(Modifier.width(8.dp))
        if (!last) TvButton({ vm.favorites.move(s.uuid, 1) }) { Icon(Icons.Filled.KeyboardArrowDown, tx("Aşağı al"), modifier = Modifier.size(28.dp)) }
        else Spacer(Modifier.width(60.dp))
        Spacer(Modifier.width(8.dp))
        TvButton({ vm.favorites.toggle(s) }) { Icon(Icons.Filled.Favorite, tx("Favoriden çıkar"), tint = Red, modifier = Modifier.size(28.dp)) }
    }
}

/** The hidden stations on the TV: the automatic switch, those hidden by hand and the copies, each with "Göster". */
@Composable
private fun TvHidden(vm: MainViewModel, modifier: Modifier, first: FocusRequester) {
    val manual by vm.hidden.manual.collectAsStateWithLifecycle()
    val auto by vm.hidden.auto.collectAsStateWithLifecycle()
    val shown by vm.shown.collectAsStateWithLifecycle()
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            TvButton({ vm.hidden.setAuto(!auto) }, Modifier.fillMaxWidth(), focusRequester = first) {
                Text(tx("Aynı radyoyu iki kez gösterme: ") + if (auto) tx("Açık") else tx("Kapalı"), fontSize = 20.sp)
            }
        }
        item { Text(tx("Gizlediklerim (%1\$s)", manual.size), color = Red, fontSize = 20.sp, modifier = Modifier.padding(start = 16.dp, top = 12.dp)) }
        if (manual.isEmpty()) item { Text(tx("Henüz gizlediğiniz bir radyo yok. Bir radyoda OK'a basılı tutup Gizle'yi seçin."), color = Quiet, fontSize = 16.sp, modifier = Modifier.padding(start = 16.dp)) }
        items(manual, key = { "m:" + it.uuid }) { s -> TvHiddenRow(vm, s) { vm.hidden.unhide(s.uuid) } }
        item { Text(tx("Otomatik gizlenen kopyalar (%1\$s)", shown.duplicates.size), color = Red, fontSize = 20.sp, modifier = Modifier.padding(start = 16.dp, top = 12.dp)) }
        item { Text(if (auto) tx("Şu anki listede ikinci kez geçen radyolar.") else tx("Otomatik gizleme kapalı."), color = Quiet, fontSize = 16.sp, modifier = Modifier.padding(start = 16.dp)) }
        items(shown.duplicates, key = { "d:" + it.uuid }) { s -> TvHiddenRow(vm, s) { vm.hidden.forceShow(s.uuid) } }
    }
}

@Composable
private fun TvHiddenRow(vm: MainViewModel, s: RadioStation, onShow: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TvButton({ vm.play(s) }, Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Logo(s, 44)
                Spacer(Modifier.width(16.dp))
                Text(s.name, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        TvButton(onShow) { Text(tx("Göster"), fontSize = 18.sp) }
    }
}

/** A strip above the player when a newer version is there to get or install. */
@Composable
private fun TvUpdateBanner(vm: MainViewModel) {
    val state by vm.updater.state.collectAsStateWithLifecycle()
    if (!(state is UpdateState.Available || state is UpdateState.Ready || state is UpdateState.Downloading)) return
    Row(
        Modifier.fillMaxWidth().background(Red).padding(horizontal = 32.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(updateText(state, vm.updater.current), fontSize = 18.sp, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onPrimary)
        if (state !is UpdateState.Downloading) TvButton({ vm.installUpdate() }) { Text(updateAction(state), fontSize = 18.sp) }
    }
}

/** About, with the Telegram link and the update controls, for the remote. */
@Composable
private fun TvAbout(vm: MainViewModel, modifier: Modifier, first: FocusRequester) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.padding(start = 16.dp)) { AboutHeader(vm.updater.current) }
        Text(ABOUT_SUMMARY, fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp, top = 6.dp))
        if (L10n.code == "tr") Text(ABOUT_SUMMARY_EN, fontSize = 15.sp, color = Quiet, modifier = Modifier.padding(start = 16.dp))
        Text(tx("Teşekkürler"), fontSize = 20.sp, color = Red, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
        Text(THANKS, fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp))
        TvButton({ openWithChooser(ctx, TELEGRAM_URL) }, Modifier.fillMaxWidth(), focusRequester = first) {
            Column { Text(tx("Telegram kanalı"), fontSize = 14.sp, color = Quiet); Text("t.me/firetvturk", fontSize = 20.sp, color = Red) }
        }
        TvButton({ openWithChooser(ctx, GITHUB_URL) }, Modifier.fillMaxWidth()) {
            Column { Text(tx("Kaynak kodu (GPL-3.0)"), fontSize = 14.sp, color = Quiet); Text("github.com/ozdek/radyo-turk", fontSize = 20.sp, color = Red) }
        }
        Text(tx("Tanılama (çalan radyo)"), fontSize = 20.sp, color = Red, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
        Box(Modifier.padding(start = 16.dp)) { StreamDiagnostics(16.sp) }
    }
}

/** The radios played lately and the songs heard, for the remote. */
@Composable
private fun TvHistory(vm: MainViewModel, modifier: Modifier, first: FocusRequester) {
    val stations by vm.history.stations.collectAsStateWithLifecycle()
    val songs by vm.history.songs.collectAsStateWithLifecycle()
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item { TvTitle(tx("Geçmiş")) }
        if (stations.isEmpty()) item { Text(tx("Henüz radyo dinlenmedi."), fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp)) }
        items(stations, key = { "s:" + it.uuid }) { s ->
            TvStationRow(vm, s, isFav = vm.favorites.isFavorite(s.uuid), canHide = false, requester = if (s.uuid == stations.first().uuid) first else null, queue = stations)
        }
        if (stations.isNotEmpty() || songs.isNotEmpty()) item { TvButton({ vm.history.clear() }) { Text(tx("Geçmişi temizle"), fontSize = 18.sp) } }
        item { Text(tx("Son şarkılar"), fontSize = 22.sp, color = Red, modifier = Modifier.padding(start = 16.dp, top = 12.dp)) }
        if (songs.isEmpty()) item { Text(tx("Henüz şarkı bilgisi yok."), fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp)) }
        items(songs.take(30)) { e ->
            Box(Modifier.padding(start = 16.dp)) { SongRow(e) }
        }
    }
}

/** Every country with its flag and number of stations; OK on one lists its radios. */
@Composable
private fun TvCountries(vm: MainViewModel, modifier: Modifier, first: FocusRequester, onPicked: () -> Unit) {
    val counts by vm.countryCounts.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.loadCountries() }
    val byCount by vm.countriesByCount.collectAsStateWithLifecycle()
    val all = remember(counts, byCount) { Countries.page(counts, byCount) }
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item { TvTitle(tx("Ülkeler")) }
        item { TvButton({ vm.setCountriesByCount(!byCount) }, Modifier.fillMaxWidth(), focusRequester = first) { Text(tx("Sıra: ") + if (byCount) tx("İstasyon sayısı") else "A-Z", fontSize = 18.sp) } }
        if (counts.isEmpty()) item { Text(tx("Yükleniyor…"), fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp)) }
        items(all, key = { it.name }) { c ->
            val (flag, name, n) = countryLine(c)
            TvButton({ vm.openCountry(c.name); onPicked() }, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(flag, fontSize = 24.sp)
                    Spacer(Modifier.width(14.dp))
                    Text(name, fontSize = 18.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(tx("%1\$s istasyon", n), fontSize = 14.sp, color = Quiet)
                }
            }
        }
    }
}
