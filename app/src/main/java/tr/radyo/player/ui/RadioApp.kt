package tr.radyo.player.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.automirrored.filled.List as ListIcon
import androidx.compose.material.icons.filled.GridView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import tr.radyo.core.Countries
import tr.radyo.core.LogoSearch
import tr.radyo.core.RadioStation
import tr.radyo.core.StationOrder
import tr.radyo.player.MainViewModel

internal val Red = Color(0xFFE9702E)

internal val Scheme = darkColorScheme(
    primary = Red,
    onPrimary = Color.White,
    background = Color(0xFF14212B),
    surface = Color(0xFF1D2F3D),
    surfaceVariant = Color(0xFF27404F),
    onSurface = Color(0xFFEDEDED),
)

/** Black background for OLED screens. */
internal val Amoled = Scheme.copy(background = Color.Black, surface = Color(0xFF0D0D0D), surfaceVariant = Color(0xFF1C1C1C))

internal val LocalRoundLogos = androidx.compose.runtime.compositionLocalOf { false }
internal val LocalLogoSearch = androidx.compose.runtime.compositionLocalOf { true }

internal val LocalLogoLevel = androidx.compose.runtime.compositionLocalOf { 2 }

/** The logo to show: one the listener chose, else the station's own, else one found on the internet (null while none is known). */
@Composable
internal fun rememberLogoUrl(s: RadioStation): String? {
    val ctx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val custom = tr.radyo.player.data.CustomLogos.version.let { tr.radyo.player.data.CustomLogos.get(ctx, s.uuid) }
    if (custom != null) return custom
    if (s.logo != null) return s.logo
    val on = LocalLogoSearch.current
    val level = LocalLogoLevel.current
    val reset = tr.radyo.player.data.LogoFinder.version
    val found by androidx.compose.runtime.produceState<String?>(
        tr.radyo.player.data.LogoFinder.cached(ctx, s.uuid, level)?.ifEmpty { null }, s.uuid, on, level, reset,
    ) {
        value = tr.radyo.player.data.LogoFinder.cached(ctx, s.uuid, level)?.ifEmpty { null }
        if (on && value == null) value = tr.radyo.player.data.LogoFinder.find(ctx, s, level)
    }
    return found
}

internal val TAGS = listOf("pop", "haber", "türkü", "arabesk", "rock", "klasik", "slow", "dini", "spor", "jazz")
internal val SLEEP_MINUTES = listOf(15, 30, 45, 60, 90)

@Composable
fun RadioApp(vm: MainViewModel, tv: Boolean = false) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    val round by vm.roundLogos.collectAsStateWithLifecycle()
    val logoSearch by vm.logoSearch.collectAsStateWithLifecycle()
    val logoLevel by vm.logoLevel.collectAsStateWithLifecycle()
    MaterialTheme(colorScheme = if (theme == 1) Amoled else Scheme) {
      androidx.compose.runtime.CompositionLocalProvider(LocalRoundLogos provides round, LocalLogoSearch provides logoSearch, LocalLogoLevel provides logoLevel) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize()) {
                if (tv) TvApp(vm) else PhoneApp(vm)
                // Full-screen player mode: opens over the lists when a radio is picked (Back or the arrow closes it).
                val full by vm.fullPlayer.collectAsStateWithLifecycle()
                val open by vm.playerOpen.collectAsStateWithLifecycle()
                val playing by vm.play.collectAsStateWithLifecycle()
                val pending by vm.pendingMobile.collectAsStateWithLifecycle()
                if (pending != null) androidx.compose.material3.AlertDialog(
                    onDismissRequest = vm::cancelMobile,
                    title = { Text("Mobil veri kullanılıyor") },
                    text = { Text("Radyo yayını mobil veri harcar. Yine de çalınsın mı?") },
                    confirmButton = { TextButton({ vm.confirmMobile(false) }) { Text("Çal", color = Red) } },
                    dismissButton = {
                        Column {
                            TextButton({ vm.confirmMobile(true) }) { Text("Çal, bir daha sorma") }
                            TextButton(vm::cancelMobile) { Text("Vazgeç") }
                        }
                    },
                )
                val sheet = full && open && playing.station != null
                if (sheet) BackHandler { vm.closePlayer() }
                androidx.compose.animation.AnimatedVisibility(
                    sheet,
                    enter = androidx.compose.animation.slideInVertically { it },
                    exit = androidx.compose.animation.slideOutVertically { it },
                ) { PlayerScreen(vm) }
            }
        }
      }
    }
}

@Composable
private fun PhoneApp(vm: MainViewModel) {
    run {
        run {
            var tab by remember { mutableStateOf(if (vm.openOnFavorites) 2 else 0) }
            val play by vm.play.collectAsStateWithLifecycle()
            val full by vm.fullPlayer.collectAsStateWithLifecycle()
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    Column {
                        UpdateBanner(vm)
                        if (full && play.station != null) MiniBar(vm)
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            listOf(
                                Triple("İstasyonlar", Icons.Filled.Radio, 0), Triple("Ülkeler", Icons.Filled.Public, 1),
                                Triple("Favoriler", Icons.Filled.Favorite, 2), Triple("Geçmiş", Icons.Filled.History, 3),
                                Triple("Ayarlar", Icons.Filled.Settings, 4),
                            ).forEach { (label, icon, i) ->
                                NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(icon, null) }, label = { Text(label, maxLines = 1, fontSize = 11.sp) })
                            }
                        }
                    }
                },
            ) { pad ->
                val cfg = LocalConfiguration.current
                // Wide (tablet, phone on its side): list on the left, cover on the right. Upright: list above, cover below.
                val wide = cfg.screenWidthDp >= 600 || cfg.orientation == Configuration.ORIENTATION_LANDSCAPE
                val sleepAt by vm.sleepAt.collectAsStateWithLifecycle()
                var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(sleepAt) { while (sleepAt > System.currentTimeMillis()) { now = System.currentTimeMillis(); delay(1000) } }
                val left = if (sleepAt > now) ((sleepAt - now) / 60_000 + 1).toInt() else 0
                val list: @Composable (Modifier) -> Unit = { m ->
                    Box(m) { when (tab) { 0 -> Directory(vm); 1 -> CountriesScreen(vm) { tab = 0 }; 2 -> Favorites(vm); 3 -> HistoryScreen(vm); else -> SettingsScreen(vm) } }
                }
                val panel: @Composable (Modifier) -> Unit = { m -> CoverPanel(vm, m, left) { PhoneControls(vm, left) } }
                val playing = play.station != null && !full
                if (!playing) list(Modifier.padding(pad).fillMaxSize())
                else if (wide) Row(Modifier.padding(pad).fillMaxSize()) {
                    list(Modifier.weight(1f).fillMaxHeight())
                    panel(Modifier.weight(1f).fillMaxHeight().padding(8.dp))
                } else Column(Modifier.padding(pad).fillMaxSize()) {
                    list(Modifier.weight(1.2f).fillMaxWidth())
                    panel(Modifier.weight(1f).fillMaxWidth().padding(8.dp))
                }
            }
        }
    }
}

@Composable
private fun Directory(vm: MainViewModel) {
    val state by vm.list.collectAsStateWithLifecycle()
    val shown by vm.shown.collectAsStateWithLifecycle()
    val country by vm.country.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val tag by vm.tag.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val grid by vm.grid.collectAsStateWithLifecycle()
    LaunchedEffect(gridState, shown.visible.size, state.stations.size) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (grid && last >= shown.visible.size - 6) vm.loadMore() }
    }

    // Near the bottom of the list: the next page.
    LaunchedEffect(listState, shown.visible.size, state.stations.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last -> if (last >= shown.visible.size - 6) vm.loadMore() }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Dayı Radyo", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            GridToggle(vm)
        }
        OutlinedTextField(
            value = query, onValueChange = vm::setQuery, singleLine = true,
            placeholder = { Text("İstasyon ara") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = { if (query.isNotEmpty()) IconButton({ vm.setQuery("") }) { Icon(Icons.Filled.Close, "Temizle") } },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        val order by vm.order.collectAsStateWithLifecycle()
        val language by vm.language.collectAsStateWithLifecycle()
        val tagOptions by vm.tagOptions.collectAsStateWithLifecycle()
        val languageOptions by vm.languageOptions.collectAsStateWithLifecycle()
        var picker by remember { mutableStateOf(0) } // 0 none, 1 genres, 2 languages
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(StationOrder.entries) { o -> FilterChip(order == o, { vm.setOrder(o) }, label = { Text(orderLabel(o)) }) }
            item { FilterChip(tag.isNotEmpty() && tag !in TAGS, { vm.loadOptions(); picker = 1 }, label = { Text("Türler") }) }
            item { FilterChip(language.isNotEmpty(), { vm.loadOptions(); picker = 2 }, label = { Text(if (language.isEmpty()) "Diller" else "Dil: $language") }) }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { CountryDropdown(country, vm::setCountry) }
            items(TAGS) { t -> FilterChip(tag == t && query.isBlank(), { vm.setTag(t) }, label = { Text(t) }) }
        }
        if (picker == 1) OptionPicker("Türler", tagOptions, { vm.setTag(it) }, { picker = 0 })
        if (picker == 2) OptionPicker("Diller", languageOptions, { vm.setLanguage(it) }, { picker = 0 })
        Box(Modifier.fillMaxSize()) {
            if (grid) androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                androidx.compose.foundation.lazy.grid.GridCells.Adaptive(104.dp), state = gridState, contentPadding = PaddingValues(8.dp),
            ) {
                gridItems(shown.visible, key = { it.uuid }) { s -> StationTile(vm, s, canHide = true) }
            } else LazyColumn(state = listState, contentPadding = PaddingValues(vertical = 8.dp)) {
                items(shown.visible, key = { it.uuid }) { s -> StationRow(vm, s, canHide = true) }
                if (state.loading && state.stations.isNotEmpty()) {
                    item { Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp)) } }
                }
            }
            when {
                state.loading && state.stations.isEmpty() ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.error && state.stations.isEmpty() -> Column(
                    Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("İstasyonlar alınamadı. İnternet bağlantınızı kontrol edin.")
                    Spacer(Modifier.size(12.dp))
                    Button(vm::retry) { Text("Tekrar dene") }
                }
                !state.loading && !state.error && shown.visible.isEmpty() ->
                    Text(if (state.stations.isEmpty()) "İstasyon bulunamadı." else "Bu listedeki her istasyon gizli. Gizlenenler sekmesinden geri getirebilirsiniz.", Modifier.align(Alignment.Center).padding(24.dp))
            }
        }
    }
}

@Composable
private fun Favorites(vm: MainViewModel) {
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    var edit by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Favoriler", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            var add by remember { mutableStateOf(false) }
            if (add) AddStationDialog(vm) { add = false }
            IconButton({ add = true }) { Icon(Icons.Filled.Add, "Kendi radyonu ekle") }
            GridToggle(vm)
            if (favs.size > 1) TextButton({ edit = !edit }) { Text(if (edit) "Bitti" else "Sırala", color = Red) }
        }
        if (favs.isEmpty()) {
            Text("Henüz favori yok. Bir istasyonun yanındaki kalbe dokunun.", Modifier.padding(horizontal = 16.dp))
        } else {
            val grid by vm.grid.collectAsStateWithLifecycle()
            if (grid && !edit) androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                androidx.compose.foundation.lazy.grid.GridCells.Adaptive(104.dp), contentPadding = PaddingValues(8.dp),
            ) {
                gridItems(favs, key = { it.uuid }) { s -> StationTile(vm, s, canHide = false, queue = favs) }
            } else LazyColumn {
                itemsIndexed(favs, key = { _, s -> s.uuid }) { i, s ->
                    if (edit) FavoriteEditRow(vm, s, first = i == 0, last = i == favs.lastIndex) else StationRow(vm, s, queue = favs)
                }
            }
        }
    }
}

/** A favourite while the list is being arranged: up, down and remove. */
@Composable
private fun FavoriteEditRow(vm: MainViewModel, s: RadioStation, first: Boolean, last: Boolean) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Logo(s, 40)
        Spacer(Modifier.width(12.dp))
        Text(s.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        IconButton({ vm.favorites.move(s.uuid, -1) }, enabled = !first) { Icon(Icons.Filled.KeyboardArrowUp, "Yukarı al") }
        IconButton({ vm.favorites.move(s.uuid, 1) }, enabled = !last) { Icon(Icons.Filled.KeyboardArrowDown, "Aşağı al") }
        IconButton({ vm.favorites.toggle(s) }) { Icon(Icons.Filled.Favorite, "Favoriden çıkar", tint = Red) }
    }
}

@Composable
internal fun StationRow(vm: MainViewModel, s: RadioStation, canHide: Boolean = false, queue: List<RadioStation>? = null) {
    val play by vm.play.collectAsStateWithLifecycle()
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val isFav = favs.any { it.uuid == s.uuid }
    val current = play.station?.uuid == s.uuid
    val compact by vm.compact.collectAsStateWithLifecycle()
    Row(
        Modifier.fillMaxWidth().clickable { vm.play(s, queue) }.padding(horizontal = 16.dp, vertical = if (compact) 2.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Logo(s, if (compact) 36 else 48)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                s.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (current) Red else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stationSubtitle(s),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA),
            )
        }
        IconButton({ vm.favorites.toggle(s) }) {
            Icon(if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (isFav) "Favoriden çıkar" else "Favoriye ekle", tint = if (isFav) Red else Color(0xFFAAAAAA))
        }
        var menu by remember { mutableStateOf(false) }
        Box {
            IconButton({ menu = true }) { Icon(Icons.Filled.MoreVert, "Menü", tint = Color(0xFFAAAAAA)) }
            StationMenu(vm, s, canHide, menu) { menu = false }
        }
    }
}

/** The hidden stations: those hidden by hand and the copies hidden automatically, each with a way to bring it back. */
@Composable
internal fun HiddenScreen(vm: MainViewModel) {
    val manual by vm.hidden.manual.collectAsStateWithLifecycle()
    val auto by vm.hidden.auto.collectAsStateWithLifecycle()
    val shown by vm.shown.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { Text("Gizlenenler", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(16.dp)) }
        item {
            Row(
                Modifier.fillMaxWidth().clickable { vm.hidden.setAuto(!auto) }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Aynı radyoyu iki kez gösterme")
                    Text(
                        "Aynı ada ya da aynı yayın adresine sahip kopyalar otomatik gizlenir.",
                        style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA),
                    )
                }
                Switch(auto, { vm.hidden.setAuto(it) })
            }
        }
        item { SectionTitle("Gizlediklerim (${manual.size})") }
        if (manual.isEmpty()) item { Hint("Henüz gizlediğiniz bir radyo yok. Listede bir radyonun yanındaki göz simgesine dokunun.") }
        items(manual, key = { "m:" + it.uuid }) { s -> HiddenRow(vm, s, "Göster") { vm.hidden.unhide(s.uuid) } }
        item { SectionTitle("Otomatik gizlenen kopyalar (${shown.duplicates.size})") }
        item { Hint(if (auto) "Şu anki listede ikinci kez geçen radyolar. Bir kopyayı geri getirmek için Göster'e dokunun." else "Otomatik gizleme kapalı.") }
        items(shown.duplicates, key = { "d:" + it.uuid }) { s -> HiddenRow(vm, s, "Göster") { vm.hidden.forceShow(s.uuid) } }
    }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, color = Red, modifier = Modifier.padding(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 4.dp))

@Composable
private fun Hint(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

@Composable
private fun HiddenRow(vm: MainViewModel, s: RadioStation, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { vm.play(s) }.padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Logo(s, 40)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(s.codec.takeIf { it.isNotBlank() }, s.bitrate.takeIf { it > 0 }?.let { "$it kbps" }).filterNotNull().joinToString(" · "),
                maxLines = 1, style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA),
            )
        }
        TextButton(onAction) { Text(action) }
    }
}

@Composable
internal fun Logo(s: RadioStation, size: Int, cover: String? = null) {
    val shape = if (LocalRoundLogos.current) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(8.dp)
    val url = cover ?: rememberLogoUrl(s)
    var loaded by remember(url) { mutableStateOf(false) }
    Box(Modifier.size(size.dp).clip(shape), contentAlignment = Alignment.Center) {
        // No logo (or it did not load): a tile with the station's initials in a colour taken from its name.
        if (!loaded) Box(Modifier.fillMaxSize().background(Color(LogoSearch.color(s.name))), contentAlignment = Alignment.Center) {
            Text(LogoSearch.initials(s.name), color = Color.White, fontSize = (size * 0.38f).sp, maxLines = 1)
        }
        url?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, onSuccess = { loaded = true }) }
    }
}

/** Sleep timer, play/pause and stop of the playing radio. */
@Composable
private fun PhoneControls(vm: MainViewModel, left: Int) {
    val play by vm.play.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Box {
            IconButton({ menu = true }) { Icon(Icons.Filled.Bedtime, "Uyku zamanlayıcısı", tint = if (left > 0) Red else Color.White) }
            DropdownMenu(menu, { menu = false }) {
                SLEEP_MINUTES.forEach { m -> DropdownMenuItem({ Text("$m dakika") }, { vm.setSleep(m); menu = false }) }
                if (left > 0) DropdownMenuItem({ Text("Kapat") }, { vm.setSleep(0); menu = false })
            }
        }
        IconButton(vm::togglePlay) {
            if (play.buffering) CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
            else Icon(if (play.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (play.playing) "Duraklat" else "Çal", modifier = Modifier.size(36.dp))
        }
        IconButton(vm::stop) { Icon(Icons.Filled.Stop, "Durdur") }
    }
}

/** The country list as a menu (every country, Turkey, then the rest alphabetically); the pick is [selected]. */
@Composable
internal fun CountryMenu(expanded: Boolean, onDismiss: () -> Unit, selected: String, onPick: (String) -> Unit) {
    val menu = remember { Countries.menu() }
    DropdownMenu(expanded, onDismiss, modifier = Modifier.heightIn(max = 420.dp)) {
        menu.forEach { c ->
            DropdownMenuItem(
                text = { Text(c.name, color = if (c.code == selected) Red else Color.Unspecified) },
                onClick = { onPick(c.code); onDismiss() },
            )
        }
    }
}

@Composable
private fun CountryDropdown(country: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = country.isNotEmpty(), onClick = { open = true },
            label = { Text(Countries.name(country)) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, "Ülke seç") },
        )
        CountryMenu(open, { open = false }, country, onPick)
    }
}

/** Switches the station lists between rows and a grid of logos. */
@Composable
internal fun GridToggle(vm: MainViewModel) {
    val grid by vm.grid.collectAsStateWithLifecycle()
    IconButton({ vm.setGrid(!grid) }) {
        Icon(if (grid) Icons.AutoMirrored.Filled.ListIcon else Icons.Filled.GridView, if (grid) "Liste görünümü" else "Izgara görünümü")
    }
}

/** A station as a tile in the grid: logo and name; a long press opens its menu. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun StationTile(vm: MainViewModel, s: RadioStation, canHide: Boolean, queue: List<RadioStation>? = null) {
    val play by vm.play.collectAsStateWithLifecycle()
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val current = play.station?.uuid == s.uuid
    var menu by remember { mutableStateOf(false) }
    Box(
        Modifier.padding(4.dp).clip(RoundedCornerShape(12.dp))
            .androidx_combined({ vm.play(s, queue) }, { menu = true }).padding(8.dp),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Logo(s, 72)
            Spacer(Modifier.size(6.dp))
            Text(
                (if (favs.any { it.uuid == s.uuid }) "♥ " else "") + s.name, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall, color = if (current) Red else MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        StationMenu(vm, s, canHide, menu) { menu = false }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.androidx_combined(onClick: () -> Unit, onLong: () -> Unit): Modifier =
    this.then(Modifier.combinedClickable(onClick = onClick, onLongClick = onLong))
