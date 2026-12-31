package tr.radyo.player.ui

import tr.radyo.core.tx
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import tr.radyo.core.Countries
import tr.radyo.core.StationOrder
import tr.radyo.player.MainViewModel
import androidx.compose.foundation.lazy.grid.items as gridItems

/** A rounded search field. */
@Composable
internal fun SearchPill(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, focus: FocusRequester? = null) {
    val fm = LocalFocusManager.current
    Row(
        modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surface).heightIn(min = 54.dp).padding(start = 18.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Rounded.Search, null, Modifier.size(22.dp), tint = Quiet)
        BasicTextField(
            value, onChange, (if (focus != null) Modifier.focusRequester(focus) else Modifier).weight(1f).onPreviewKeyEvent { e ->
                // A remote's arrows leave the field: up and down always, the sides when there is nothing to move over.
                val way = when (e.key) {
                    Key.DirectionUp -> FocusDirection.Up
                    Key.DirectionDown -> FocusDirection.Down
                    Key.DirectionLeft -> FocusDirection.Left.takeIf { value.isEmpty() }
                    Key.DirectionRight -> FocusDirection.Right.takeIf { value.isEmpty() }
                    else -> null
                }
                way != null && (e.type != KeyEventType.KeyDown || fm.moveFocus(way) || true)
            }, singleLine = true,
            textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontFamily = Figtree), cursorBrush = SolidColor(Red),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { fm.clearFocus() }),
            decorationBox = { field -> Box(contentAlignment = Alignment.CenterStart) { if (value.isEmpty()) Text(hint, color = Quiet, fontSize = 16.sp, maxLines = 1); field() } },
        )
        if (value.isNotEmpty()) IconDot(Icons.Rounded.Close, tx("Temizle"), size = 46.dp, iconSize = 20.dp, tint = Quiet) { onChange("") }
    }
}

/** The directory: search, filters and the stations; its second page lists the countries. */
@Composable
internal fun DiscoverScreen(vm: MainViewModel, page: Int, onPage: (Int) -> Unit, short: Boolean, focusSearch: Boolean, onFocused: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        // On a phone on its side every line counts: no title there.
        if (!short) PageTitle(tx("Keşfet")) { if (page == 0) GridToggle(vm) }
        Segmented(listOf(tx("Radyolar"), tx("Ülkeler")), page, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), onPick = onPage)
        if (page == 0) Stations(vm, focusSearch, onFocused) else CountriesScreen(vm) { onPage(0) }
    }
}

@Composable
private fun Stations(vm: MainViewModel, focusSearch: Boolean, onFocused: () -> Unit) {
    val state by vm.list.collectAsStateWithLifecycle()
    val shown by vm.shown.collectAsStateWithLifecycle()
    val country by vm.country.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val tag by vm.tag.collectAsStateWithLifecycle()
    val order by vm.order.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val grid by vm.grid.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val focus = remember { FocusRequester() }
    var filters by remember { mutableStateOf(false) }
    LaunchedEffect(focusSearch) { if (focusSearch) { runCatching { focus.requestFocus() }; onFocused() } }
    // A different list starts at its top.
    val what = listOf(country, query, tag, order, language)
    var last by remember { mutableStateOf(what) }
    LaunchedEffect(what) { if (last != what) { last = what; listState.scrollToItem(0); gridState.scrollToItem(0) } }
    // Near the bottom of the list: the next page.
    LaunchedEffect(grid, shown.visible.size, state.stations.size) {
        snapshotFlow { (if (grid) gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index else listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index) ?: 0 }
            .collect { if (it >= shown.visible.size - 6) vm.loadMore() }
    }
    SearchPill(query, vm::setQuery, tx("Radyo, şehir veya tür ara"), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), focus)
    LazyRow(Modifier.padding(vertical = 6.dp), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Pill(tx("Filtre"), true, icon = Icons.Rounded.Tune) { filters = true } }
        // What the list is narrowed to; a tap takes it off (the order opens the filters: there always is one).
        item { Pill(Countries.name(country), false, after = if (country.isEmpty()) null else Icons.Rounded.Close, afterLabel = tx("Ülkeyi kaldır")) { if (country.isEmpty()) filters = true else vm.setCountry("") } }
        item { Pill(orderLabel(order), false) { filters = true } }
        if (tag.isNotEmpty() && query.isBlank()) item { Pill(titled(tag), false, after = Icons.Rounded.Close, afterLabel = tx("Türü kaldır")) { vm.setTag(tag) } }
        if (language.isNotEmpty()) item { Pill(titled(language), false, after = Icons.Rounded.Close, afterLabel = tx("Dili kaldır")) { vm.setLanguage(language) } }
    }
    if (filters) FilterSheet(vm) { filters = false }
    Box(Modifier.fillMaxSize()) {
        if (grid) LazyVerticalGrid(GridCells.Adaptive(104.dp), state = gridState, contentPadding = PaddingValues(8.dp)) {
            gridItems(shown.visible, key = { it.uuid }) { s -> StationTile(vm, s, canHide = true) }
        } else LazyColumn(state = listState, contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp)) {
            items(shown.visible, key = { it.uuid }) { s -> StationRow(vm, s, canHide = true) }
            if (state.loading && state.stations.isNotEmpty()) item { Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp)) } }
        }
        when {
            state.loading && state.stations.isEmpty() -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            state.error && state.stations.isEmpty() -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(tx("Radyolar alınamadı. İnternet bağlantını kontrol et."), textAlign = TextAlign.Center)
                Spacer(Modifier.size(12.dp))
                Button(vm::retry) { Text(tx("Tekrar dene")) }
            }
            !state.loading && !state.error && shown.visible.isEmpty() -> Text(
                if (state.stations.isEmpty()) tx("Radyo bulunamadı. Filtreleri azaltmayı dene.") else tx("Bu listedeki her radyo gizli. Ayarlar'daki Gizlenenler'den geri getirebilirsin."),
                Modifier.align(Alignment.Center).padding(24.dp), color = Quiet, textAlign = TextAlign.Center,
            )
        }
    }
}

/** Order, genre, country and language in one place. Each choice takes effect at once; the button only closes. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(vm: MainViewModel, onClose: () -> Unit) {
    val order by vm.order.collectAsStateWithLifecycle()
    val tag by vm.tag.collectAsStateWithLifecycle()
    val country by vm.country.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val tagOptions by vm.tagOptions.collectAsStateWithLifecycle()
    val languageOptions by vm.languageOptions.collectAsStateWithLifecycle()
    var picker by remember { mutableStateOf(0) } // 0 none, 1 genres, 2 languages, 3 countries
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { sheet.hide() }.invokeOnCompletion { onClose() } }
    val idle = MaterialTheme.colorScheme.surfaceVariant
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tx("Filtre"), Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                IconDot(Icons.Rounded.Close, tx("Kapat"), onClick = close)
            }
            FilterGroup(tx("Sıralama")) { StationOrder.entries.forEach { o -> Pill(orderLabel(o), order == o, idle = idle) { if (order != o) vm.setOrder(o) } } }
            FilterGroup(tx("Tür")) {
                Pill(tx("Hepsi"), tag.isEmpty(), idle = idle) { if (tag.isNotEmpty()) vm.setTag(tag) }
                TAGS.forEach { t -> Pill(titled(t), tag == t, idle = idle) { vm.setTag(t) } }
                Pill(if (tag.isNotEmpty() && tag !in TAGS) titled(tag) else tx("Tüm türler"), tag.isNotEmpty() && tag !in TAGS, after = Icons.Rounded.KeyboardArrowDown, idle = idle) { vm.loadOptions(); picker = 1 }
            }
            FilterGroup(tx("Ülke ve dil")) {
                Box {
                    Pill(Countries.name(country), country.isNotEmpty(), after = Icons.Rounded.KeyboardArrowDown, idle = idle) { picker = 3 }
                    CountryMenu(picker == 3, { picker = 0 }, country, vm::setCountry)
                }
                Pill(if (language.isEmpty()) tx("Tüm diller") else titled(language), language.isNotEmpty(), after = Icons.Rounded.KeyboardArrowDown, idle = idle) { vm.loadOptions(); picker = 2 }
            }
            Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Pill(tx("Temizle"), false, Modifier.weight(1f), height = 54.dp, idle = idle) { vm.clearFilters() }
                Pill(tx("Radyoları göster"), true, Modifier.weight(1.7f), height = 54.dp, onClick = close)
            }
        }
        if (picker == 1) OptionPicker(tx("Türler"), tagOptions, { if (it != tag) vm.setTag(it) }, { picker = 0 })
        if (picker == 2) OptionPicker(tx("Diller"), languageOptions, { vm.setLanguage(it) }, { picker = 0 })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterGroup(name: String, content: @Composable () -> Unit) {
    Text(name, Modifier.padding(top = 18.dp, bottom = 10.dp), color = Quiet, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}
