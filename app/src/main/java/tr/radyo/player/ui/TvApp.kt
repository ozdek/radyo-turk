package tr.radyo.player.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tr.radyo.core.Countries
import tr.radyo.core.RadioStation
import tr.radyo.player.MainViewModel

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
    var showFavorites by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }
    val inDirectory = !showFavorites && !showHidden
    var searching by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val first = remember { FocusRequester() }
    var focusedOnce by remember { mutableStateOf(false) }

    val rows = if (showFavorites) favs else vmShown.visible

    // The first time stations arrive the list gets the focus, so OK starts a station straight away.
    LaunchedEffect(rows.isNotEmpty()) {
        if (rows.isNotEmpty() && !focusedOnce) {
            focusedOnce = true
            runCatching { first.requestFocus() }
        }
    }
    LaunchedEffect(listState, vmShown.visible.size, state.stations.size, showFavorites, showHidden) {
        if (!inDirectory) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (last >= vmShown.visible.size - 6) vm.loadMore() }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.weight(1f).fillMaxWidth().padding(start = 32.dp, top = 24.dp, end = 32.dp)) {
            // ---- Menu on the left ----
            LazyColumn(Modifier.width(260.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item { Text("Dayı Radyo", fontSize = 28.sp, modifier = Modifier.padding(bottom = 12.dp)) }
                item {
                    var open by remember { mutableStateOf(false) }
                    Box(Modifier.fillMaxWidth()) {
                        TvButton({ open = true }, Modifier.fillMaxWidth(), selected = inDirectory) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(Countries.name(country), fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Icon(Icons.Filled.ArrowDropDown, "Ülke seç", modifier = Modifier.size(28.dp))
                            }
                        }
                        CountryMenu(open, { open = false }, country) { showFavorites = false; showHidden = false; vm.setCountry(it) }
                    }
                }
                item {
                    TvButton({ showFavorites = true; showHidden = false }, Modifier.fillMaxWidth(), selected = showFavorites) {
                        Text("Favoriler (${favs.size})", fontSize = 20.sp)
                    }
                }
                item {
                    TvButton({ showHidden = true; showFavorites = false; searching = false }, Modifier.fillMaxWidth(), selected = showHidden) {
                        Text("Gizlenenler (${manual.size + vmShown.duplicates.size})", fontSize = 20.sp)
                    }
                }
                item {
                    TvButton({ showFavorites = false; showHidden = false; searching = !searching }, Modifier.fillMaxWidth(), selected = searching || query.isNotEmpty()) {
                        Text(if (query.isNotEmpty()) "Ara: $query" else "Ara", fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    TvButton({ showFavorites = false; showHidden = false; vm.setTag(t) }, Modifier.fillMaxWidth(), selected = inDirectory && tag == t) {
                        Text(t, fontSize = 18.sp)
                    }
                }
            }
            Spacer(Modifier.width(24.dp))

            // ---- Stations ----
            if (showHidden) TvHidden(vm, Modifier.weight(1f).fillMaxHeight()) else Box(Modifier.weight(1f).fillMaxHeight()) {
                LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(rows, key = { it.uuid }) { s ->
                        TvStationRow(vm, s, isFav = favs.any { it.uuid == s.uuid }, canHide = inDirectory, requester = if (s.uuid == rows.first().uuid) first else null)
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
        }
        TvNowPlaying(vm)
    }
}

@Composable
private fun TvStationRow(vm: MainViewModel, s: RadioStation, isFav: Boolean, canHide: Boolean, requester: FocusRequester?) {
    val play by vm.play.collectAsStateWithLifecycle()
    val current = play.station?.uuid == s.uuid
    Row(verticalAlignment = Alignment.CenterVertically) {
        TvButton({ vm.play(s) }, Modifier.weight(1f), focusRequester = requester) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Logo(s, 56)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(s.name, fontSize = 22.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (current) Red else Color.Unspecified)
                    Text(
                        listOf(s.codec.takeIf { it.isNotBlank() }, s.bitrate.takeIf { it > 0 }?.let { "$it kbps" }, s.tags.split(',').firstOrNull()?.takeIf { it.isNotBlank() })
                            .filterNotNull().joinToString(" · "),
                        fontSize = 15.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        TvButton({ vm.favorites.toggle(s) }) {
            Icon(
                if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (isFav) "Favoriden çıkar" else "Favoriye ekle",
                tint = if (isFav) Red else Muted, modifier = Modifier.size(28.dp),
            )
        }
        if (canHide) {
            Spacer(Modifier.width(8.dp))
            TvButton({ vm.hidden.hide(s) }) {
                Icon(Icons.Filled.VisibilityOff, "Bu radyoyu gizle", tint = Muted, modifier = Modifier.size(28.dp))
            }
        }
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

@Composable
private fun TvNowPlaying(vm: MainViewModel) {
    val play by vm.play.collectAsStateWithLifecycle()
    val sleepAt by vm.sleepAt.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sleepAt) { while (sleepAt > System.currentTimeMillis()) { now = System.currentTimeMillis(); delay(1000) } }
    val left = if (sleepAt > now) ((sleepAt - now) / 60_000 + 1).toInt() else 0
    val station = play.station
    var step by remember { mutableStateOf(0) }

    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 32.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (station == null) {
            Text("Bir istasyon seçip OK'a basın.", fontSize = 18.sp, color = Muted, modifier = Modifier.weight(1f))
            return@Row
        }
        Logo(station, 56)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(play.song ?: station.name, fontSize = 22.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    play.buffering -> "Bağlanıyor…"
                    play.song != null -> station.name
                    play.playing -> "Canlı yayın"
                    else -> "Duraklatıldı"
                } + if (left > 0) " · $left dk sonra kapanır" else "",
                fontSize = 15.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        TvButton(vm::togglePlay) {
            if (play.buffering) CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp)
            else Icon(if (play.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (play.playing) "Duraklat" else "Çal", modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.width(8.dp))
        TvButton(vm::stop) { Icon(Icons.Filled.Stop, "Durdur", modifier = Modifier.size(32.dp)) }
        Spacer(Modifier.width(8.dp))
        // OK cycles the sleep timer: off, 15, 30, 60, 90 minutes.
        TvButton({
            step = (step + 1) % SLEEP_STEPS.size
            vm.setSleep(SLEEP_STEPS[step])
        }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bedtime, "Uyku zamanlayıcısı", tint = if (left > 0) Red else Color.White, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (left > 0) "$left dk" else "Uyku", fontSize = 18.sp)
            }
        }
    }
}
