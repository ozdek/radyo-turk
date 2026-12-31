package tr.radyo.player.ui

import tr.radyo.core.tx
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import androidx.compose.foundation.background
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tr.radyo.core.RadioStation
import tr.radyo.player.MainViewModel
import androidx.compose.foundation.lazy.grid.items as gridItems

/** Dragging a row of a list to another place: the row follows the finger, the others make room. */
private class Dragging(private val list: LazyListState) {
    var order by mutableStateOf(emptyList<RadioStation>())
    var key by mutableStateOf<String?>(null)
    private var top by mutableFloatStateOf(0f)

    private fun item(k: Any?) = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == k }
    fun shift(k: String): Float = if (k == key) item(k)?.let { top - it.offset } ?: 0f else 0f

    fun start(k: String) { item(k)?.let { top = it.offset.toFloat(); key = k } }
    fun by(dy: Float) { top += dy; swap() }

    fun swap() {
        val me = item(key) ?: return
        val middle = top + me.size / 2
        val to = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key != me.key && middle >= it.offset && middle < it.offset + it.size } ?: return
        val a = order.indexOfFirst { it.uuid == me.key }
        val b = order.indexOfFirst { it.uuid == to.key }
        // Between a move and the next layout the places on screen are old: wait, or the row would go back.
        if (a < 0 || b < 0 || to.index - me.index != b - a) return
        // The list holds on to its first row when rows change places; hold on to the place instead, or it would jump.
        if (me.index == list.firstVisibleItemIndex || to.index == list.firstVisibleItemIndex) list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        order = order.toMutableList().apply { add(b, removeAt(a)) }
    }

    /** How far the list should move by itself this frame: the row is held at one of its ends. */
    fun edge(step: Float): Float {
        val me = item(key) ?: return 0f
        val info = list.layoutInfo
        return when {
            top < info.viewportStartOffset + me.size / 3 -> -step
            top + me.size > info.viewportEndOffset - me.size / 3 -> step
            else -> 0f
        }
    }
}

/** The same for the tiles of a grid, which go sideways too. */
private class TileDragging(private val grid: LazyGridState, private val slop: Float) {
    var order by mutableStateOf(emptyList<RadioStation>())
    var key by mutableStateOf<String?>(null)
    /** Whether the held tile has been dragged (more than a finger trembles); a tile held and let go where it was opens its menu instead. */
    var moved = false
        private set
    private var at by mutableStateOf(Offset.Zero)
    private var from = Offset.Zero

    private fun item(k: Any?) = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == k }
    fun shift(k: String): Offset = if (k == key) item(k)?.let { at - it.offset.toOffset() } ?: Offset.Zero else Offset.Zero

    fun start(k: String) { item(k)?.let { at = it.offset.toOffset(); from = at; moved = false; key = k } }
    fun by(d: Offset) { at += d; if ((at - from).getDistance() > slop) moved = true; if (moved) swap() }

    fun swap() {
        val me = item(key) ?: return
        val middle = at + me.size.center.toOffset()
        val to = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key != me.key && Rect(it.offset.toOffset(), it.size.toSize()).contains(middle) } ?: return
        val a = order.indexOfFirst { it.uuid == me.key }
        val b = order.indexOfFirst { it.uuid == to.key }
        if (a < 0 || b < 0 || to.index - me.index != b - a) return
        if (me.index == grid.firstVisibleItemIndex || to.index == grid.firstVisibleItemIndex) grid.requestScrollToItem(grid.firstVisibleItemIndex, grid.firstVisibleItemScrollOffset)
        order = order.toMutableList().apply { add(b, removeAt(a)) }
    }

    /** How far the grid should move by itself this frame: the tile is held at its top or bottom. */
    fun edge(step: Float): Float {
        val me = item(key) ?: return 0f
        val info = grid.layoutInfo
        return when {
            !moved -> 0f
            at.y < info.viewportStartOffset + me.size.height / 4 -> -step
            at.y + me.size.height > info.viewportEndOffset - me.size.height / 4 -> step
            else -> 0f
        }
    }
}

@Composable
internal fun FavoritesScreen(vm: MainViewModel) {
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val grid by vm.grid.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    if (add) AddStationDialog(vm) { add = false }
    Column(Modifier.fillMaxSize()) {
        PageTitle(tx("Favoriler")) {
            IconDot(Icons.Rounded.Add, tx("Kendi radyonu ekle"), iconSize = 26.dp) { add = true }
            GridToggle(vm)
        }
        when {
            favs.isEmpty() -> Text(tx("Henüz favori yok. Bir radyonun yanındaki kalbe dokun, burada dursun."), Modifier.padding(16.dp), color = Quiet)
            grid -> SortableTiles(vm, favs)
            else -> SortableFavorites(vm, favs)
        }
    }
}

@Composable
private fun SortableFavorites(vm: MainViewModel, favs: List<RadioStation>) {
    val list = rememberLazyListState()
    val drag = remember(list) { Dragging(list).apply { order = favs } }
    LaunchedEffect(favs) { if (drag.key == null) drag.order = favs }
    val step = with(LocalDensity.current) { 7.dp.toPx() }
    LaunchedEffect(drag.key) {
        while (drag.key != null) {
            withFrameNanos { }
            val d = drag.edge(step)
            if (d != 0f && list.scrollBy(d) != 0f) drag.swap()
        }
    }
    val drop = { drag.key = null; vm.favorites.arrange(drag.order.map { it.uuid }) }
    LazyColumn(state = list, contentPadding = PaddingValues(bottom = 12.dp)) {
        if (favs.size > 1) item(key = "hint") { Text(tx("Sıralamak için tutup sürükle"), Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Quiet, fontSize = 14.sp) }
        items(drag.order, key = { it.uuid }) { s ->
            val held = drag.key == s.uuid
            Box(
                (if (held) Modifier.zIndex(1f).graphicsLayer { translationY = drag.shift(s.uuid) } else Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null))
                    .pointerInput(s.uuid) {
                        detectDragGesturesAfterLongPress(onDragStart = { drag.start(s.uuid) }, onDragEnd = drop, onDragCancel = drop) { c, d -> c.consume(); drag.by(d.y) }
                    }
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(tx("Yukarı al")) { vm.favorites.move(s.uuid, -1); true },
                            CustomAccessibilityAction(tx("Aşağı al")) { vm.favorites.move(s.uuid, 1); true },
                        )
                    },
            ) {
                if (held) Box(
                    Modifier.matchParentSize().padding(horizontal = 6.dp).shadow(10.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                StationRow(vm, s, queue = favs, onClick = { if (drag.key == null) vm.play(s, favs) }) {
                    if (favs.size > 1) Box(
                        Modifier.size(width = 40.dp, height = 48.dp).pointerInput(s.uuid) {
                            detectDragGestures(onDragStart = { drag.start(s.uuid) }, onDragEnd = drop, onDragCancel = drop) { c, d -> c.consume(); drag.by(d.y) }
                        },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.DragHandle, null, tint = Quiet) }
                }
            }
        }
    }
}

@Composable
private fun SortableTiles(vm: MainViewModel, favs: List<RadioStation>) {
    val grid = rememberLazyGridState()
    val slop = LocalViewConfiguration.current.touchSlop
    val drag = remember(grid) { TileDragging(grid, slop).apply { order = favs } }
    LaunchedEffect(favs) { if (drag.key == null) drag.order = favs }
    val step = with(LocalDensity.current) { 7.dp.toPx() }
    LaunchedEffect(drag.key) {
        while (drag.key != null) {
            withFrameNanos { }
            val d = drag.edge(step)
            if (d != 0f && grid.scrollBy(d) != 0f) drag.swap()
        }
    }
    val haptic = LocalHapticFeedback.current
    val drop = { drag.key = null; vm.favorites.arrange(drag.order.map { it.uuid }) }
    LazyVerticalGrid(GridCells.Adaptive(104.dp), state = grid, contentPadding = PaddingValues(8.dp)) {
        if (favs.size > 1) item(key = "hint", span = { GridItemSpan(maxLineSpan) }) {
            Text(tx("Sıralamak için tutup sürükle, menü için basılı tutup bırak"), Modifier.padding(horizontal = 8.dp, vertical = 6.dp), color = Quiet, fontSize = 14.sp)
        }
        gridItems(drag.order, key = { it.uuid }) { s ->
            val held = drag.key == s.uuid
            val menu = remember { mutableStateOf(false) }
            Box(
                (if (held) Modifier.zIndex(1f).graphicsLayer { drag.shift(s.uuid).let { translationX = it.x; translationY = it.y } } else Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null))
                    .pointerInput(s.uuid) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); drag.start(s.uuid) },
                            onDragEnd = { if (drag.moved) drop() else { drag.key = null; menu.value = true } },
                            onDragCancel = drop,
                        ) { c, d -> c.consume(); drag.by(d) }
                    }
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(tx("Menü")) { menu.value = true; true },
                            CustomAccessibilityAction(tx("Öne al")) { vm.favorites.move(s.uuid, -1); true },
                            CustomAccessibilityAction(tx("Arkaya al")) { vm.favorites.move(s.uuid, 1); true },
                        )
                    },
            ) {
                if (held) Box(
                    Modifier.matchParentSize().padding(4.dp).shadow(10.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                StationTile(vm, s, canHide = false, menuOpen = menu) {
                    // Let go without any movement, the tile itself sees it first: as a click.
                    if (drag.key == null) vm.play(s, favs) else if (!drag.moved) menu.value = true
                }
            }
        }
    }
}
