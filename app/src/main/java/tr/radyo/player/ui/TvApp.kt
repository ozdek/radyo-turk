package tr.radyo.player.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tr.radyo.core.Countries
import tr.radyo.core.NameCount
import tr.radyo.core.RadioStation
import tr.radyo.core.StationOrder
import tr.radyo.player.MainViewModel
import tr.radyo.player.data.UpdateState

private val SLEEP_STEPS = listOf(0, 15, 30, 60, 90)
private val Muted = Color(0xFFB0BEC5)

/** A focusable box for the remote: a clear orange outline when selected, OK/Enter clicks it. */
@Composable
private fun TvButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    focusRequester: FocusRequester? = null,
    content: @Composable () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .background(
                when {
                    focused -> MaterialTheme.colorScheme.surfaceVariant
                    selected -> MaterialTheme.colorScheme.surface
                    else -> Color.Transparent
                },
                shape,
            )
            .border(if (focused) BorderStroke(3.dp, Red) else BorderStroke(0.dp, Color.Transparent), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) { content() }
}

@Composable
fun TvApp(vm: MainViewModel) {
    val state by vm.list.collectAsStateWithLifecycle()
    val country by vm.country.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val tag by vm.tag.collectAsStateWithLifecycle()
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val vmShown by vm.shown.collectAsStateWithLifecycle()
    val manual by vm.hidden.manual.collectAsStateWithLifecycle()
    var showFavorites by remember { mutableStateOf(vm.openOnFavorites) }
    var editFavs by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showCountries by remember { mutableStateOf(false) }
    val inDirectory = !showFavorites && !showHidden && !showAbout && !showSettings && !showHistory && !showCountries
    var searching by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val first = remember { FocusRequester() }
    var focusedOnce by remember { mutableStateOf(false) }
    val playNow by vm.play.collectAsStateWithLifecycle()
    val fullNow by vm.fullPlayer.collectAsStateWithLifecycle()
    val sleepAtNow by vm.sleepAt.collectAsStateWithLifecycle()
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sleepAtNow) { while (sleepAtNow > System.currentTimeMillis()) { clock = System.currentTimeMillis(); delay(1000) } }
    val sleepLeft = if (sleepAtNow > clock) ((sleepAtNow - clock) / 60_000 + 1).toInt() else 0

    val rows = if (showFavorites) favs else vmShown.visible
    val grid by vm.grid.collectAsStateWithLifecycle()
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()

    // The first time stations arrive the list gets the focus, so OK starts a station straight away.
    LaunchedEffect(rows.isNotEmpty()) {
        if (rows.isNotEmpty() && !focusedOnce) {
            focusedOnce = true
            runCatching { first.requestFocus() }
        }
    }
    LaunchedEffect(listState, vmShown.visible.size, state.stations.size, showFavorites, showHidden, showAbout, showSettings, showHistory, showCountries) {
        if (!inDirectory) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (last >= vmShown.visible.size - 6) vm.loadMore() }
    }

    LaunchedEffect(gridState, vmShown.visible.size, state.stations.size, grid, inDirectory) {
        if (!inDirectory || !grid) return@LaunchedEffect
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (last >= vmShown.visible.size - 6) vm.loadMore() }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.weight(1f).fillMaxWidth().padding(start = 32.dp, top = 24.dp, end = 32.dp)) {
            // ---- Menu on the left ----
            LazyColumn(Modifier.width(190.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item { Text("Dayı Radyo", fontSize = 24.sp, modifier = Modifier.padding(bottom = 12.dp)) }
                item {
                    var open by remember { mutableStateOf(false) }
                    Box(Modifier.fillMaxWidth()) {
                        TvButton({ open = true }, Modifier.fillMaxWidth(), selected = inDirectory) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(Countries.name(country), fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Icon(Icons.Filled.ArrowDropDown, "Ülke seç", modifier = Modifier.size(28.dp))
                            }
                        }
                        CountryMenu(open, { open = false }, country) { showFavorites = false; showHidden = false; showAbout = false; showSettings = false; showHistory = false; showCountries = false; vm.setCountry(it) }
                    }
                }
                item {
                    TvButton({ showFavorites = true; showHidden = false; showAbout = false; showSettings = false; showHistory = false; showCountries = false }, Modifier.fillMaxWidth(), selected = showFavorites) {
                        Text("Favoriler (${favs.size})", fontSize = 18.sp)
                    }
                }
                item {
                    TvButton({ showHidden = true; showAbout = false; showSettings = false; showHistory = false; showCountries = false; showFavorites = false; searching = false }, Modifier.fillMaxWidth(), selected = showHidden) {
                        Text("Gizlenenler (${manual.size + vmShown.duplicates.size})", fontSize = 18.sp)
                    }
                }
                item {
                    TvButton({ showCountries = true; showHistory = false; showSettings = false; showAbout = false; showHidden = false; showFavorites = false; searching = false }, Modifier.fillMaxWidth(), selected = showCountries) {
                        Text("Ülkeler", fontSize = 18.sp)
                    }
                }
                item {
                    TvButton({ showHistory = true; showCountries = false; showSettings = false; showAbout = false; showHidden = false; showFavorites = false; searching = false }, Modifier.fillMaxWidth(), selected = showHistory) {
                        Text("Geçmiş", fontSize = 18.sp)
                    }
                }
                item {
                    TvButton({ showSettings = true; showHistory = false; showCountries = false; showAbout = false; showHidden = false; showFavorites = false; searching = false }, Modifier.fillMaxWidth(), selected = showSettings) {
                        Text("Ayarlar", fontSize = 18.sp)
                    }
                }
                item {
                    TvButton({ showAbout = true; showSettings = false; showHistory = false; showCountries = false; showHidden = false; showFavorites = false; searching = false }, Modifier.fillMaxWidth(), selected = showAbout) {
                        Text("Hakkında", fontSize = 18.sp)
                    }
                }
                item {
                    TvButton({ vm.setGrid(!grid) }, Modifier.fillMaxWidth()) { Text("Görünüm: " + if (grid) "Izgara" else "Liste", fontSize = 18.sp) }
                }
                item {
                    val order by vm.order.collectAsStateWithLifecycle()
                    TvButton({ vm.setOrder(StationOrder.entries[(order.ordinal + 1) % StationOrder.entries.size]); showFavorites = false; showHidden = false; showAbout = false; showSettings = false; showHistory = false; showCountries = false }, Modifier.fillMaxWidth()) {
                        Text("Sıra: " + orderLabel(order), fontSize = 18.sp)
                    }
                }
                item {
                    TvButton({ showFavorites = false; showHidden = false; showAbout = false; showSettings = false; showHistory = false; showCountries = false; searching = !searching }, Modifier.fillMaxWidth(), selected = searching || query.isNotEmpty()) {
                        Text(if (query.isNotEmpty()) "Ara: $query" else "Ara", fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (searching) item {
                    OutlinedTextField(
                        value = query, onValueChange = vm::setQuery, singleLine = true,
                        placeholder = { Text("İstasyon adı") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item { Text("Türler", color = Muted, modifier = Modifier.padding(top = 12.dp, start = 16.dp)) }
                items(TAGS) { t ->
                    TvButton({ showFavorites = false; showHidden = false; showAbout = false; showSettings = false; showHistory = false; showCountries = false; vm.setTag(t) }, Modifier.fillMaxWidth(), selected = inDirectory && tag == t && query.isBlank()) {
                        Text(t, fontSize = 18.sp)
                    }
                }
            }
            Spacer(Modifier.width(16.dp))

            // ---- Stations ----
            if (showCountries) TvCountries(vm, Modifier.weight(1f).fillMaxHeight()) { showCountries = false } else if (showHistory) TvHistory(vm, Modifier.weight(1f).fillMaxHeight()) else if (showSettings) TvSettings(vm, Modifier.weight(1f).fillMaxHeight()) else if (showAbout) TvAbout(vm, Modifier.weight(1f).fillMaxHeight()) else if (showHidden) TvHidden(vm, Modifier.weight(1f).fillMaxHeight()) else Box(Modifier.weight(1f).fillMaxHeight()) {
                if (grid && !(showFavorites && editFavs)) androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                    androidx.compose.foundation.lazy.grid.GridCells.Adaptive(150.dp), state = gridState, contentPadding = PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    gridItems(rows, key = { it.uuid }) { s ->
                        TvButton(
                            { vm.play(s, if (showFavorites) favs else null) }, Modifier.fillMaxWidth(),
                            focusRequester = if (s.uuid == rows.first().uuid) first else null,
                        ) {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Logo(s, 64)
                                Spacer(Modifier.size(4.dp))
                                Text(s.name, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                } else LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (showFavorites && favs.size > 1) item(key = "arrange") {
                        TvButton({ editFavs = !editFavs }, Modifier.fillMaxWidth()) {
                            Text("Sırala: " + if (editFavs) "Açık (bitirmek için OK)" else "Kapalı", fontSize = 18.sp, color = Red)
                        }
                    }
                    items(rows, key = { it.uuid }) { s ->
                        if (showFavorites && editFavs) TvFavoriteEditRow(vm, s, first = s.uuid == favs.first().uuid, last = s.uuid == favs.last().uuid)
                        else TvStationRow(
                            vm, s, isFav = favs.any { it.uuid == s.uuid }, canHide = inDirectory,
                            requester = if (s.uuid == rows.first().uuid) first else null, queue = if (showFavorites) favs else null,
                        )
                    }
                    if (inDirectory && state.loading && state.stations.isNotEmpty()) {
                        item { Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) { CircularProgressIndicator(Modifier.size(32.dp)) } }
                    }
                }
                when {
                    showFavorites && favs.isEmpty() ->
                        Text("Henüz favori yok. Bir istasyonun yanındaki kalbe gelip OK'a basın.", Modifier.align(Alignment.Center), fontSize = 20.sp)
                    inDirectory && state.loading && state.stations.isEmpty() ->
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    inDirectory && state.error && state.stations.isEmpty() -> TvButton(vm::retry, Modifier.align(Alignment.Center)) {
                        Text("İstasyonlar alınamadı. Tekrar denemek için OK'a basın.", fontSize = 20.sp)
                    }
                    inDirectory && !state.loading && !state.error && vmShown.visible.isEmpty() ->
                        Text(if (state.stations.isEmpty()) "İstasyon bulunamadı." else "Bu listedeki her istasyon gizli. Soldaki Gizlenenler'den geri getirebilirsiniz.", Modifier.align(Alignment.Center), fontSize = 20.sp)
                }
            }
            // ---- What is playing: the big cover, on the right ----
            if (playNow.station != null && !fullNow) {
                Spacer(Modifier.width(24.dp))
                CoverPanel(vm, Modifier.weight(0.6f).fillMaxHeight().padding(bottom = 12.dp), sleepLeft, 24.sp) { TvControls(vm, sleepLeft) }
            }
        }
        TvUpdateBanner(vm)
        TvNowPlaying(vm)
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
                    Text(s.name, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Clip, color = if (current) Red else Color.Unspecified, modifier = Modifier.basicMarquee(initialDelayMillis = 1500))
                    Text(
                        stationSubtitle(s),
                        fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee(initialDelayMillis = 1500),
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        TvButton({ vm.favorites.toggle(s) }) {
            Icon(
                if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (isFav) "Favoriden çıkar" else "Favoriye ekle",
                tint = if (isFav) Red else Muted, modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        var menu by remember { mutableStateOf(false) }
        Box {
            TvButton({ menu = true }) {
                Icon(Icons.Filled.MoreVert, "Menü", tint = Muted, modifier = Modifier.size(24.dp))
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
        if (!first) TvButton({ vm.favorites.move(s.uuid, -1) }) { Icon(Icons.Filled.KeyboardArrowUp, "Yukarı al", modifier = Modifier.size(28.dp)) }
        else Spacer(Modifier.width(60.dp))
        Spacer(Modifier.width(8.dp))
        if (!last) TvButton({ vm.favorites.move(s.uuid, 1) }) { Icon(Icons.Filled.KeyboardArrowDown, "Aşağı al", modifier = Modifier.size(28.dp)) }
        else Spacer(Modifier.width(60.dp))
        Spacer(Modifier.width(8.dp))
        TvButton({ vm.favorites.toggle(s) }) { Icon(Icons.Filled.Favorite, "Favoriden çıkar", tint = Red, modifier = Modifier.size(28.dp)) }
    }
}

/** The hidden stations on the TV: the automatic switch, those hidden by hand and the copies, each with "Göster". */
@Composable
private fun TvHidden(vm: MainViewModel, modifier: Modifier) {
    val manual by vm.hidden.manual.collectAsStateWithLifecycle()
    val auto by vm.hidden.auto.collectAsStateWithLifecycle()
    val shown by vm.shown.collectAsStateWithLifecycle()
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            TvButton({ vm.hidden.setAuto(!auto) }, Modifier.fillMaxWidth()) {
                Text("Aynı radyoyu iki kez gösterme: " + if (auto) "Açık" else "Kapalı", fontSize = 20.sp)
            }
        }
        item { Text("Gizlediklerim (${manual.size})", color = Red, fontSize = 20.sp, modifier = Modifier.padding(start = 16.dp, top = 12.dp)) }
        if (manual.isEmpty()) item { Text("Henüz gizlediğiniz bir radyo yok. Listede bir radyonun yanındaki göz simgesine OK ile basın.", color = Muted, fontSize = 16.sp, modifier = Modifier.padding(start = 16.dp)) }
        items(manual, key = { "m:" + it.uuid }) { s -> TvHiddenRow(vm, s) { vm.hidden.unhide(s.uuid) } }
        item { Text("Otomatik gizlenen kopyalar (${shown.duplicates.size})", color = Red, fontSize = 20.sp, modifier = Modifier.padding(start = 16.dp, top = 12.dp)) }
        item { Text(if (auto) "Şu anki listede ikinci kez geçen radyolar." else "Otomatik gizleme kapalı.", color = Muted, fontSize = 16.sp, modifier = Modifier.padding(start = 16.dp)) }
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
        TvButton(onShow) { Text("Göster", fontSize = 18.sp) }
    }
}

/** The line at the bottom while nothing plays; once something does, the cover panel on the right takes over. */
@Composable
private fun TvNowPlaying(vm: MainViewModel) {
    val play by vm.play.collectAsStateWithLifecycle()
    val full by vm.fullPlayer.collectAsStateWithLifecycle()
    if (play.station != null) { if (full) MiniBar(vm); return }
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 32.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Bir istasyon seçip OK'a basın.", fontSize = 18.sp, color = Muted, modifier = Modifier.weight(1f))
    }
}

/** Play/pause, stop and the sleep timer (OK cycles it: off, 15, 30, 60, 90 minutes) for the remote. */
@Composable
private fun TvControls(vm: MainViewModel, left: Int) {
    val play by vm.play.collectAsStateWithLifecycle()
    var step by remember { mutableStateOf(0) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        TvButton(vm::togglePlay) {
            if (play.buffering) CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp)
            else Icon(if (play.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (play.playing) "Duraklat" else "Çal", modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.width(8.dp))
        TvButton(vm::stop) { Icon(Icons.Filled.Stop, "Durdur", modifier = Modifier.size(32.dp)) }
        Spacer(Modifier.width(8.dp))
        TvButton({
            step = (step + 1) % SLEEP_STEPS.size
            vm.setSleep(SLEEP_STEPS[step])
        }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bedtime, "Uyku zamanlayıcısı", tint = if (left > 0) Red else Color.White, modifier = Modifier.size(32.dp))
                if (left > 0) {
                    Spacer(Modifier.width(8.dp))
                    Text("$left dk", fontSize = 18.sp)
                }
            }
        }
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
        Text(updateText(state, vm.updater.current), fontSize = 18.sp, modifier = Modifier.weight(1f), color = Color.White)
        if (state !is UpdateState.Downloading) TvButton({ vm.installUpdate() }) { Text(updateAction(state), fontSize = 18.sp, color = Color.White) }
    }
}

/** About, with the Telegram link and the update controls, for the remote. */
@Composable
private fun TvAbout(vm: MainViewModel, modifier: Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.padding(start = 16.dp)) { AboutHeader(vm.updater.current) }
        Text(ABOUT_SUMMARY, fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp, top = 6.dp))
        Text(ABOUT_SUMMARY_EN, fontSize = 15.sp, color = Muted, modifier = Modifier.padding(start = 16.dp))
        Text("Teşekkürler", fontSize = 20.sp, color = Red, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
        Text(THANKS, fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp))
        TvButton({ openWithChooser(ctx, TELEGRAM_URL) }, Modifier.fillMaxWidth()) {
            Column { Text("Telegram kanalı", fontSize = 14.sp, color = Muted); Text("t.me/firetvturk", fontSize = 20.sp, color = Red) }
        }
        TvButton({ openWithChooser(ctx, GITHUB_URL) }, Modifier.fillMaxWidth()) {
            Column { Text("Kaynak kodu (GPL-3.0)", fontSize = 14.sp, color = Muted); Text("github.com/ozdek/radyo-turk", fontSize = 20.sp, color = Red) }
        }
        Text("Tanılama (çalan radyo)", fontSize = 20.sp, color = Red, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
        Box(Modifier.padding(start = 16.dp)) { StreamDiagnostics(16.sp) }
    }
}

/** Settings for the remote: the switches and the update controls. */
@Composable
private fun TvSettings(vm: MainViewModel, modifier: Modifier) {
    val state by vm.updater.state.collectAsStateWithLifecycle()
    val auto by vm.updater.auto.collectAsStateWithLifecycle()
    val covers by vm.covers.collectAsStateWithLifecycle()
    val fullPlayer by vm.fullPlayer.collectAsStateWithLifecycle()
    val startFav by vm.startFavorites.collectAsStateWithLifecycle()
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Ayarlar", fontSize = 24.sp, color = Red, modifier = Modifier.padding(start = 16.dp))
        Text("Güncelleme", fontSize = 20.sp, color = Red, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
        Text(updateText(state, vm.updater.current), fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp))
        TvButton(
            { if (state is UpdateState.Ready || state is UpdateState.Available) vm.installUpdate() else if (!updateBusy(state)) vm.checkForUpdate() },
            Modifier.fillMaxWidth(),
        ) { Text(updateAction(state), fontSize = 20.sp) }
        TvButton({ vm.setStartFavorites(!startFav) }, Modifier.fillMaxWidth()) {
            Text("Açılışta favorilerden başla: " + if (startFav) "Açık" else "Kapalı", fontSize = 20.sp)
        }
        TvButton({ vm.setFullPlayer(!fullPlayer) }, Modifier.fillMaxWidth()) {
            Text("Oynatıcı: " + if (fullPlayer) "Tam ekran" else "Bölünmüş ekran", fontSize = 20.sp)
        }
        TvButton({ vm.setCovers(!covers) }, Modifier.fillMaxWidth()) {
            Text("Albüm kapakları: " + if (covers) "Açık" else "Kapalı", fontSize = 20.sp)
        }
        TvButton({ vm.updater.setAuto(!auto) }, Modifier.fillMaxWidth()) {
            Text("Otomatik güncelleme: " + if (auto) "Açık" else "Kapalı", fontSize = 20.sp)
        }
    }
}

/** The radios played lately and the songs heard, for the remote. */
@Composable
private fun TvHistory(vm: MainViewModel, modifier: Modifier) {
    val stations by vm.history.stations.collectAsStateWithLifecycle()
    val songs by vm.history.songs.collectAsStateWithLifecycle()
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item { Text("Son dinlenen radyolar", fontSize = 22.sp, color = Red, modifier = Modifier.padding(start = 16.dp)) }
        if (stations.isEmpty()) item { Text("Henüz radyo dinlenmedi.", fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp)) }
        items(stations, key = { "s:" + it.uuid }) { s ->
            TvStationRow(vm, s, isFav = vm.favorites.isFavorite(s.uuid), canHide = false, requester = null, queue = stations)
        }
        item { Text("Son şarkılar", fontSize = 22.sp, color = Red, modifier = Modifier.padding(start = 16.dp, top = 12.dp)) }
        if (songs.isEmpty()) item { Text("Henüz şarkı bilgisi yok.", fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp)) }
        items(songs.take(30)) { e ->
            Box(Modifier.padding(start = 16.dp)) { SongRow(e) }
        }
    }
}

/** Every country with its flag and number of stations; OK on one lists its radios. */
@Composable
private fun TvCountries(vm: MainViewModel, modifier: Modifier, onPicked: () -> Unit) {
    val counts by vm.countryCounts.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.loadCountries() }
    val byCount by vm.countriesByCount.collectAsStateWithLifecycle()
    val all = remember(counts, byCount) { Countries.page(counts, byCount) }
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item { Text("Ülkeler", fontSize = 22.sp, color = Red, modifier = Modifier.padding(start = 16.dp)) }
        item { TvButton({ vm.setCountriesByCount(!byCount) }, Modifier.fillMaxWidth()) { Text("Sıra: " + if (byCount) "İstasyon sayısı" else "A-Z", fontSize = 18.sp) } }
        if (counts.isEmpty()) item { Text("Yükleniyor…", fontSize = 18.sp, modifier = Modifier.padding(start = 16.dp)) }
        items(all, key = { it.name }) { c ->
            val (flag, name, n) = countryLine(c)
            TvButton({ vm.setCountry(c.name); onPicked() }, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(flag, fontSize = 24.sp)
                    Spacer(Modifier.width(14.dp))
                    Text(name, fontSize = 18.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("$n istasyon", fontSize = 14.sp, color = Muted)
                }
            }
        }
    }
}
