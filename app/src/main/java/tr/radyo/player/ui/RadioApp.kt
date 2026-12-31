package tr.radyo.player.ui

import tr.radyo.core.L10n
import tr.radyo.core.tx
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List as ListIcon
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import tr.radyo.core.Countries
import tr.radyo.core.LogoSearch
import tr.radyo.core.RadioStation
import tr.radyo.core.StationOrder
import tr.radyo.player.MainViewModel
import tr.radyo.player.R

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
private fun KeepScreenOn(on: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, on) {
        view.keepScreenOn = on
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
fun RadioApp(vm: MainViewModel, tv: Boolean = false) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    val round by vm.roundLogos.collectAsStateWithLifecycle()
    val logoSearch by vm.logoSearch.collectAsStateWithLifecycle()
    val logoLevel by vm.logoLevel.collectAsStateWithLifecycle()
    // Back in front: look for a newer version (the view model limits how often).
    LifecycleStartEffect(Unit) { vm.onForeground(); onStopOrDispose { } }
    RadioTheme(theme) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (L10n.rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalRoundLogos provides round, LocalLogoSearch provides logoSearch, LocalLogoLevel provides logoLevel) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
                Box(Modifier.fillMaxSize()) {
                    val full by vm.fullPlayer.collectAsStateWithLifecycle()
                    val open by vm.playerOpen.collectAsStateWithLifecycle()
                    val playing by vm.play.collectAsStateWithLifecycle()
                    // Full-screen player mode: opens over the lists when a radio is picked (Back or the arrow closes it).
                    // A tablet on its side has the player beside the lists instead.
                    val sheet = open && playing.station != null && if (tv) full else full && !hasSidePlayer()
                    BarIcons(isDark(theme) || sheet)
                    // TV: while the radio plays with the app on screen, no screensaver or sleep (they end the sound),
                    // the way video apps behave. Pausing, the sleep timer or leaving the app lets the TV rest again.
                    if (tv) KeepScreenOn(playing.playing || playing.buffering)
                    if (tv) TvApp(vm) else PhoneApp(vm, theme)
                    if (sheet) BackHandler { vm.closePlayer() }
                    androidx.compose.animation.AnimatedVisibility(
                        sheet,
                        enter = androidx.compose.animation.slideInVertically { it },
                        exit = androidx.compose.animation.slideOutVertically { it },
                    ) { PlayerScreen(vm) }
                    MobileDataDialog(vm)
                    UpdateWindows(vm, tv)
                }
            }
        }
    }
}

@Composable
private fun MobileDataDialog(vm: MainViewModel) {
    val pending by vm.pendingMobile.collectAsStateWithLifecycle()
    if (pending != null) AlertDialog(
        onDismissRequest = vm::cancelMobile,
        title = { Text(tx("Mobil veri kullanılıyor")) },
        text = { Text(tx("Radyo yayını mobil veri harcar. Yine de çalınsın mı?")) },
        confirmButton = { TextButton({ vm.confirmMobile(false) }) { Text(tx("Çal"), color = Red) } },
        dismissButton = {
            Column {
                TextButton({ vm.confirmMobile(true) }) { Text(tx("Çal, bir daha sorma")) }
                TextButton(vm::cancelMobile) { Text(tx("Vazgeç")) }
            }
        },
    )
}

/** Wide enough for the lists and the whole player side by side: a tablet on its side. */
@Composable
private fun hasSidePlayer(): Boolean = LocalConfiguration.current.run { smallestScreenWidthDp >= 600 && screenWidthDp >= 840 }

private val PLACES get() = listOf(tx("Ana sayfa") to Icons.Filled.Home, tx("Keşfet") to Icons.Filled.Explore, tx("Favoriler") to Icons.Filled.Favorite, tx("Ayarlar") to Icons.Filled.Settings)
private const val HISTORY = 4

@Composable
private fun PhoneApp(vm: MainViewModel, theme: Int) {
    var page by rememberSaveable { mutableIntStateOf(vm.startPage(2)) }
    var discover by rememberSaveable { mutableIntStateOf(vm.startDiscover) }
    LaunchedEffect(page, discover) { vm.keepPage(page, discover) }
    var focusSearch by remember { mutableStateOf(false) }
    val play by vm.play.collectAsStateWithLifecycle()
    val full by vm.fullPlayer.collectAsStateWithLifecycle()
    val cfg = LocalConfiguration.current
    val rail = cfg.screenWidthDp >= 600
    val side = hasSidePlayer()
    val short = cfg.screenHeightDp < 480
    val on = play.station != null
    val nav = when { !isDark(theme) -> LightTones.nav; theme == 1 -> BlackTones.nav; else -> DarkTones.nav }
    val pages = rememberSaveableStateHolder()

    BackHandler(page != 0) { if (page == 1 && discover == 1) discover = 0 else page = 0 }
    val go = { i: Int -> if (i == page && i == 1) discover = 0; page = i }
    Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        if (rail) Rail(page, nav, short, go)
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Box(Modifier.weight(1f).fillMaxWidth().statusBarsPadding()) {
                pages.SaveableStateProvider(page) {
                    when (page) {
                        0 -> HomeScreen(
                            vm, wide = rail, onHistory = { page = HISTORY }, onSearch = { discover = 0; focusSearch = true; page = 1 },
                            onFavorites = { page = 2 }, onBrowse = { discover = 0; page = 1 },
                        )
                        1 -> DiscoverScreen(vm, discover, { discover = it }, short, focusSearch) { focusSearch = false }
                        2 -> FavoritesScreen(vm)
                        3 -> SettingsScreen(vm)
                        else -> HistoryScreen(vm)
                    }
                }
            }
            if (on && !full && !rail) SplitPanel(vm)
            UpdateBanner(vm)
            if (on && full && !side) { Spacer(Modifier.height(6.dp)); MiniBar(vm) }
            if (rail) Spacer(Modifier.navigationBarsPadding()) else BottomNav(page, nav, go)
        }
        if (on && rail && (side || !full)) PlayerPanel(
            vm, Modifier.width(if (side) 392.dp else 330.dp).fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                .padding(if (side) 14.dp else 8.dp),
        )
    }
}

@Composable
private fun BottomNav(page: Int, nav: Color, go: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth().background(nav).navigationBarsPadding().heightIn(min = 72.dp), verticalAlignment = Alignment.CenterVertically) {
        PLACES.forEachIndexed { i, (label, icon) -> NavItem(label, icon, page == i, Modifier.weight(1f)) { go(i) } }
    }

@Composable
private fun Rail(page: Int, nav: Color, short: Boolean, go: (Int) -> Unit) = Column(
    Modifier.width(96.dp).fillMaxHeight().background(nav).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
        .verticalScroll(rememberScrollState()).padding(vertical = if (short) 4.dp else 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (short) 2.dp else 16.dp),
) {
    if (!short) Image(painterResource(R.drawable.logo_round), "Dayı Radyo", Modifier.padding(bottom = 8.dp).size(56.dp).clip(CircleShape))
    PLACES.forEachIndexed { i, (label, icon) -> NavItem(label, icon, page == i, Modifier.fillMaxWidth()) { go(i) } }
}

@Composable
private fun NavItem(label: String, icon: ImageVector, on: Boolean, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier.selectable(on, interactionSource = null, indication = null, role = Role.Tab, onClick = onClick).padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    val bg by androidx.compose.animation.animateColorAsState(if (on) Red else Color.Transparent, label = "nav")
    Box(Modifier.size(60.dp, 32.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(24.dp), tint = if (on) MaterialTheme.colorScheme.onPrimary else Quiet)
    }
    Text(
        label, Modifier.padding(top = 4.dp), fontSize = 12.sp, maxLines = 1, color = if (on) MaterialTheme.colorScheme.onSurface else Quiet,
        fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
    )
}

/** A station in a list. [onClick] replaces playing it; [trailing] goes after its own buttons. */
@Composable
internal fun StationRow(
    vm: MainViewModel, s: RadioStation, canHide: Boolean = false, queue: List<RadioStation>? = null,
    onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {},
) {
    val play by vm.play.collectAsStateWithLifecycle()
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val isFav = favs.any { it.uuid == s.uuid }
    val current = play.station?.uuid == s.uuid
    val compact by vm.compact.collectAsStateWithLifecycle()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp).clip(RoundedCornerShape(18.dp))
            .background(if (current) MaterialTheme.colorScheme.surface else Color.Transparent)
            .clickable { if (onClick != null) onClick() else vm.play(s, queue) }
            .padding(start = 8.dp, top = if (compact) 2.dp else 7.dp, bottom = if (compact) 2.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Logo(s, if (compact) 36 else 50)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = if (compact) 15.sp else 16.sp, fontWeight = FontWeight.Bold, color = if (current) Red else MaterialTheme.colorScheme.onSurface)
            Text(stationSubtitle(s), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, color = Quiet)
        }
        if (current) EqBars(play.playing, Modifier.padding(horizontal = 6.dp))
        IconButton({ vm.favorites.toggle(s) }) {
            Icon(if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (isFav) tx("Favoriden çıkar") else tx("Favoriye ekle"), Modifier.size(22.dp), tint = if (isFav) Red else Quiet)
        }
        var menu by remember { mutableStateOf(false) }
        Box {
            IconButton({ menu = true }, Modifier.width(40.dp)) { Icon(Icons.Filled.MoreVert, tx("Menü"), Modifier.size(20.dp), tint = Quiet) }
            StationMenu(vm, s, canHide, menu) { menu = false }
        }
        trailing()
    }
}

/** The hidden stations: those hidden by hand and the copies hidden automatically, each with a way to bring it back. */
@Composable
internal fun HiddenScreen(vm: MainViewModel) {
    val manual by vm.hidden.manual.collectAsStateWithLifecycle()
    val auto by vm.hidden.auto.collectAsStateWithLifecycle()
    val shown by vm.shown.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { PageTitle(tx("Gizlenenler")) }
        item {
            Row(
                Modifier.fillMaxWidth().clickable { vm.hidden.setAuto(!auto) }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(tx("Aynı radyoyu iki kez gösterme"))
                    Text(
                        tx("Aynı ada ya da aynı yayın adresine sahip kopyalar otomatik gizlenir."),
                        style = MaterialTheme.typography.bodySmall, color = Quiet,
                    )
                }
                Switch(auto, { vm.hidden.setAuto(it) })
            }
        }
        item { SectionTitle(tx("Gizlediklerim (%1\$s)", manual.size)) }
        if (manual.isEmpty()) item { Hint(tx("Henüz gizlediğiniz bir radyo yok. Listede bir radyonun ⋮ menüsünden Gizle'yi seçin.")) }
        items(manual, key = { "m:" + it.uuid }) { s -> HiddenRow(vm, s, tx("Göster")) { vm.hidden.unhide(s.uuid) } }
        item { SectionTitle(tx("Otomatik gizlenen kopyalar (%1\$s)", shown.duplicates.size)) }
        item { Hint(if (auto) tx("Şu anki listede ikinci kez geçen radyolar. Bir kopyayı geri getirmek için Göster'e dokunun.") else tx("Otomatik gizleme kapalı.")) }
        items(shown.duplicates, key = { "d:" + it.uuid }) { s -> HiddenRow(vm, s, tx("Göster")) { vm.hidden.forceShow(s.uuid) } }
    }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, color = Red, modifier = Modifier.padding(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 4.dp))

@Composable
private fun Hint(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = Quiet, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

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
                listOf(s.codec.takeIf { it.isNotBlank() }, s.bitrate.takeIf { it > 0 }?.let { tx("%1\$s kbps", it) }).filterNotNull().joinToString(" · "),
                maxLines = 1, style = MaterialTheme.typography.bodySmall, color = Quiet,
            )
        }
        TextButton(onAction) { Text(action) }
    }
}

@Composable
internal fun Logo(s: RadioStation, size: Int, cover: String? = null, shape: Shape? = null) {
    val clip = shape ?: if (LocalRoundLogos.current) CircleShape else RoundedCornerShape((size / 3.5f).dp)
    val url = cover ?: rememberLogoUrl(s)
    var loaded by remember(url) { mutableStateOf(false) }
    Box(Modifier.size(size.dp).clip(clip), contentAlignment = Alignment.Center) {
        // No logo (or it did not load): a tile with the station's initials in a colour taken from its name.
        if (!loaded) Box(Modifier.fillMaxSize().background(Color(LogoSearch.color(s.name))), contentAlignment = Alignment.Center) {
            Text(LogoSearch.initials(s.name), color = Color.White, fontSize = (size * 0.38f).sp, maxLines = 1)
        }
        url?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, onSuccess = { loaded = true }) }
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

/** Switches the station lists between rows and a grid of logos. */
@Composable
internal fun GridToggle(vm: MainViewModel) {
    val grid by vm.grid.collectAsStateWithLifecycle()
    IconButton({ vm.setGrid(!grid) }) {
        Icon(if (grid) Icons.AutoMirrored.Filled.ListIcon else Icons.Filled.GridView, if (grid) tx("Liste görünümü") else tx("Izgara görünümü"))
    }
}

/**
 * A station as a tile in the grid: logo and name; a long press opens its menu.
 * With [menuOpen] the caller watches for long presses (the favourites also drag with them) and opens the menu itself.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun StationTile(vm: MainViewModel, s: RadioStation, canHide: Boolean, queue: List<RadioStation>? = null, menuOpen: MutableState<Boolean>? = null, onClick: () -> Unit = { vm.play(s, queue) }) {
    val play by vm.play.collectAsStateWithLifecycle()
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val current = play.station?.uuid == s.uuid
    val own = remember { mutableStateOf(false) }
    var menu by menuOpen ?: own
    Box(
        Modifier.padding(4.dp).clip(RoundedCornerShape(20.dp)).background(if (current) MaterialTheme.colorScheme.surface else Color.Transparent)
            .androidx_combined(onClick, if (menuOpen == null) ({ menu = true }) else null).padding(8.dp),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Logo(s, 76)
            Spacer(Modifier.size(6.dp))
            Text(
                (if (favs.any { it.uuid == s.uuid }) "♥ " else "") + s.name, maxLines = 2, overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = if (current) Red else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
        StationMenu(vm, s, canHide, menu) { menu = false }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.androidx_combined(onClick: () -> Unit, onLong: (() -> Unit)?): Modifier =
    this.then(Modifier.combinedClickable(onClick = onClick, onLongClick = onLong))
